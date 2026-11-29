# Commerce Server

동시 주문이 집중되는 환경에서 재고 오버셀 없이 주문을 처리하는 커머스 백엔드 서버.  
낙관적 락·비관적 락·Redisson 분산락을 직접 구현하고 k6 부하 테스트로 성능을 비교했다.

---

## 기술 스택

| 분류 | 기술 | 용도 |
|------|------|------|
| Language | Java 21 | |
| Framework | Spring Boot | REST API |
| ORM | Spring Data JPA | |
| DB | MySQL 8.0 | 데이터 저장 |
| Lock | Redis (Redisson) | 분산락 전용 |
| Auth | JWT (jjwt) | Access/Refresh Token |
| API Docs | Springdoc OpenAPI | Swagger UI |
| Infra | Docker Compose | 로컬 개발 환경 |

---

## 시스템 아키텍처

```mermaid
flowchart LR
    Client([Client])
    Filter["JwtAuthenticationFilter<br/>(JWT 검증)"]
    Controller["Controller"]
    Facade["StockConcurrencyFacade<br/>(락 전략 선택)"]
    Service["Service<br/>(@Transactional)"]
    Repo["Repository"]
    MySQL[("MySQL")]
    Redis[("Redis")]

    Client -->|"JWT Bearer"| Filter
    Filter --> Controller
    Controller --> Facade
    Facade -->|"tryLock<br/>(Redisson만)"| Redis
    Facade --> Service
    Service --> Repo
    Repo --> MySQL
```

> `Facade`에 `@Transactional`을 붙이지 않는 이유: Redisson 락과 트랜잭션 순서를 `락 획득 → 트랜잭션 시작 → 커밋 → 락 해제`로 보장하기 위해.  
> 반대 순서(트랜잭션 → 락)이면 락 해제와 커밋 사이의 짧은 gap에 다른 요청이 커밋 전 데이터를 읽는다.

---

## ERD

```mermaid
erDiagram
    member {
        bigint id PK
        varchar email UK
        varchar password
        varchar name
    }
    refresh_token {
        bigint id PK
        bigint memberId UK
        varchar token
        datetime expiresAt
    }
    product {
        bigint id PK
        varchar name
        int price
        text description
    }
    stock {
        bigint id PK
        bigint product_id FK
        int quantity
        int version
    }
    orders {
        bigint id PK
        bigint memberId FK
        int totalPrice
        varchar status
    }
    order_item {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        int quantity
        int price
    }

    member ||--o| refresh_token : "재발급마다 rotate"
    product ||--|| stock : ""
    member ||--o{ orders : ""
    orders ||--|{ order_item : ""
    product ||--o{ order_item : ""
```

**설계 포인트:**
- `Stock`을 `Product`와 분리: 상품 정보와 재고는 변경 주기와 동시성 요구가 다르다. 재고 차감 시 `product` 로우에 불필요한 락이 걸리지 않는다.
- `Stock.@Version`: DB의 `version` 컬럼으로 충돌을 감지한다. JVM이 아닌 DB 레벨 비교라서 여러 서버 인스턴스에서도 동작한다.
- `OrderItem.price`: 주문 시점의 가격을 스냅샷으로 저장한다. 이후 상품 가격이 변경돼도 주문 금액이 보존된다.

---

## 재고 동시성 처리

### 갱신 손실과 정합성 문제의 구분

두 케이스는 문제의 성격이 다르다.

**갱신 손실 (true-no-lock) — 정합성 문제**  
`@Version` 체크 없이 `UPDATE stock SET quantity = :value`로 절대값을 덮어쓴다.

```
T1: READ quantity=100 → WRITE quantity=99
T2: READ quantity=100 → WRITE quantity=99  ← T1의 차감이 사라짐
```

100건 모두 HTTP 200이지만 실제로는 2~3건만 반영되고 97~98건의 차감이 사라졌다.

**@Version만, 재시도 없음 (no-lock) — 가용성 문제**  
`@Version`이 충돌을 감지해 대부분 HTTP 500으로 실패한다. 성공한 2건은 정확히 차감됐고 최종 재고(98)는 성공 건수와 일치한다. 데이터 정합성은 지켜지지만 대부분의 요청이 실패해 가용성이 없다.

### 전략별 성능 비교

> **측정 환경**: HikariCP `maximum-pool-size: 100`, `show-sql: false`, k6 VU 100 / shared-iterations 100 / 초기 재고 100 / 감소 1개씩, 로컬 macOS · Docker MySQL 8.0 · Redis 7.2 · 각 전략 3회 측정  
> **관찰**: 풀 10에서는 커넥션 대기로 일부 요청이 직렬화되어 no-lock 성공률 17%, 풀 100에서는 대부분이 동시에 같은 version을 읽어 성공률 2%.

| 전략 | 성공 건수 | avg (3회) | p95 (3회) | p95 범위 | 최종 재고 |
|------|----------|----------|----------|---------|---------|
| 갱신 손실 (`true-no-lock`) | 100 / 100 | 59ms | 78ms | 45–104ms | **97–98** (오버셀) |
| `@Version`만, 재시도 없음 (`no-lock`) | **2 / 100** | 103ms | 130ms | 103–180ms | **98** (성공 2건과 일치, 98건 실패) |
| 낙관적 락 (`@Version` + 재시도) | 100 / 100 | 391ms | 751ms | 598–962ms | 0 |
| 비관적 락 (`SELECT FOR UPDATE`) | 100 / 100 | 72ms | 120ms | 119–121ms | 0 |
| Redisson 분산락 | 100 / 100 | 145ms | 255ms | 247–265ms | 0 |

**version 증가로 정합성 검증**

| 전략 | version 증가 | 해석 |
|------|-------------|------|
| `true-no-lock` | +1 (reset만) | native SQL은 version을 올리지 않으므로 version으로 검증 불가. 최종 재고(97~98)로 갱신 손실 확인 |
| `no-lock` | +3 (reset 1 + 감소 2) | 100건 중 2건만 커밋 성공 |
| optimistic / pessimistic / Redisson | +101 (reset 1 + 감소 100) | 100건 전부 커밋 완료 |

**결과 해석:**
- **낙관적 락 p95 범위 598–962ms**: 충돌이 많아지면 재시도가 겹쳐 응답 시간이 불안정해진다. 일반적으로 충돌이 적은 환경에서는 유리하지만(이번 측정 범위 밖) hot spot에는 부적합하다.
- **비관적 락 p95 범위 119–121ms**: 3회 편차 2ms. DB 직렬화로 재시도 없이 일정하다.
- **Redisson p95 범위 247–265ms**: 18ms 편차로 안정적이지만 락 대기와 해제 알림(pub/sub) 과정에서 직렬화 비용이 추가된다(추정).

**초기 측정 vs 재측정**

| 전략 | 초기 측정 avg / p95 | 재측정 avg / p95 |
|------|---------------------|----------------|
| 낙관적 락 | 329ms / 666ms | 391ms / 751ms |
| 비관적 락 | 101ms / 178ms | 72ms / 120ms |
| Redisson | 201ms / 344ms | 145ms / 255ms |

> 전략 간 순서(비관적 < Redisson < 낙관적)는 동일. 절대 수치 차이는 `show-sql: true → false` 전환에 의한 로깅 오버헤드 제거로 추정. 초기 측정 시 풀 크기 불명으로 직접 비교 불가.

### 상황별 선택 기준

| 상황 | 추천 | 이유 |
|------|------|------|
| 충돌 빈도 낮음 (일반 주문) | 낙관적 락 | 락 없이 높은 처리량, 충돌 시에만 재시도 비용 |
| 충돌 빈도 높음 (라이브 한정 상품) | 비관적 락 | 재시도 없이 안정적 직렬화 |
| DB 커넥션 부담 최소화 또는 DB 외 자원도 함께 잠가야 할 때 | Redisson | 대기 중 DB 커넥션을 점유하지 않음, JVM 외부 락 |

---

## 핵심 설계 결정

### 1. 낙관적 락 재시도를 Facade에서 처리

**문제:** `@Transactional` 안에서 재시도하면 이미 롤백 마킹된 트랜잭션에서 다시 SELECT를 해도 최신 데이터를 가져오지 못한다.  
**결정:** 재시도 루프는 `@Transactional` 없는 Facade에 두고, 각 시도마다 Service의 새 트랜잭션을 열어 최신 `version`을 조회한다.

```java
// StockConcurrencyFacade — @Transactional 없음
for (int attempt = 0; attempt < OPTIMISTIC_MAX_RETRY; attempt++) {
    try {
        stockService.decrease(productId, quantity); // ← 새 @Transactional
        return;
    } catch (OptimisticLockingFailureException e) {
        Thread.sleep(OPTIMISTIC_RETRY_DELAY_MS);    // 50ms 대기 후 재시도
    }
}
throw new CustomException(STOCK_CONFLICT);
```

### 2. Redisson 락 → 트랜잭션 → 커밋 → 락 해제

```mermaid
sequenceDiagram
    participant Client
    participant Facade
    participant Redis
    participant Service
    participant MySQL

    Client->>Facade: POST /decrease/redisson
    Facade->>Redis: tryLock(wait=5s, lease=3s)
    Redis-->>Facade: 락 획득

    Facade->>Service: decrease() — @Transactional 시작
    Service->>MySQL: SELECT stock WHERE product_id = ?
    Service->>MySQL: UPDATE stock SET quantity = ?
    MySQL-->>Service: 커밋 완료
    Service-->>Facade: 메서드 반환

    Facade->>Redis: unlock() — finally 블록
    Redis-->>Facade: 락 해제
    Facade-->>Client: 200 OK
```

**leaseTime(3s)**: 프로세스가 비정상 종료돼도 Redis 락이 자동 만료되어 데드락을 방지한다. 단, leaseTime이 트랜잭션 처리 시간보다 짧으면 커밋 전에 락이 해제되어 다른 요청이 진입할 수 있으므로 여유 있게 설정해야 한다.

### 3. 복합 주문 데드락 방지

여러 상품을 한 번에 주문할 때 각 트랜잭션이 다른 순서로 재고 락을 획득하면 교착 상태가 발생한다.

```java
// productId 오름차순 정렬 — 모든 트랜잭션이 항상 같은 순서로 락 획득
List<Long> productIds = request.getItems().stream()
    .map(OrderItemRequest::getProductId)
    .sorted()
    .toList();
```

주문 취소 시 재고 복원에도 동일한 정렬을 적용해 생성·취소 간 데드락도 방지했다.

### 4. JWT Refresh Token Rotation

- **Access Token(1시간)**: 짧은 만료로 탈취 피해를 최소화.
- **Refresh Token(7일) + Rotation**: 재발급 시 토큰을 새 값으로 교체. `refresh_token.memberId`에 `UNIQUE` 제약을 걸어 동시에 유효한 Refresh Token이 2개 존재하지 않도록 한다.

---

## 한계와 개선 방향

| 항목 | 현재 | 개선 방향 |
|------|------|-----------|
| Redis 가용성 | 단일 노드 | Sentinel 또는 Cluster로 HA 구성 |
| 다중 서버 실측 | 단일 로컬 서버 | 다중 인스턴스 환경에서 전략별 재측정 |
| 쿠폰 선착순 | 미구현 | Redis `INCR` + `EXPIRE` 또는 Redisson 분산락 |
| 결제 멱등성 | 미구현 | 멱등키(idempotency key) 기반 중복 결제 방지 |

---

## 로컬 실행 방법

**1. 인프라 실행**

```bash
docker compose up -d
```

**2. 서버 실행**

```bash
./gradlew bootRun
```

**3. API 문서 확인**

`http://localhost:8080/swagger-ui/index.html`

**4. 부하 테스트 실행**

```bash
# 개별 실행
k6 run -e PRODUCT_ID=1 -e STRATEGY=optimistic  k6/stock-benchmark.js
k6 run -e PRODUCT_ID=1 -e STRATEGY=pessimistic k6/stock-benchmark.js
k6 run -e PRODUCT_ID=1 -e STRATEGY=redisson    k6/stock-benchmark.js

# 5가지 전략 일괄 실행
PRODUCT_ID=1 ./k6/run-benchmark.sh
```

---

## 프로젝트 구조

<details>
<summary>전체 구조 보기</summary>

```
src/main/java/com/commerce/server/
│
├── ServerApplication.java
│
├── domain/
│   ├── member/
│   │   ├── controller/
│   │   │   └── MemberController.java        # 회원가입, 로그인, 토큰 재발급, 로그아웃
│   │   ├── entity/
│   │   │   ├── Member.java
│   │   │   └── RefreshToken.java            # rotate() 메서드로 토큰 교체
│   │   ├── repository/
│   │   │   ├── MemberRepository.java
│   │   │   └── RefreshTokenRepository.java
│   │   └── service/
│   │       └── MemberService.java
│   │
│   ├── product/
│   │   ├── controller/
│   │   │   ├── ProductController.java
│   │   │   └── StockConcurrencyController.java  # 동시성 전략 테스트 엔드포인트
│   │   ├── entity/
│   │   │   ├── Product.java
│   │   │   └── Stock.java                   # @Version 낙관적 락
│   │   ├── repository/
│   │   │   ├── ProductRepository.java
│   │   │   └── StockRepository.java         # 비관적 락 쿼리 포함
│   │   └── service/
│   │       ├── ProductService.java
│   │       ├── StockService.java            # @Transactional 단위
│   │       └── StockConcurrencyFacade.java  # 락 전략 오케스트레이션
│   │
│   └── order/
│       ├── controller/
│       │   └── OrderController.java
│       ├── entity/
│       │   ├── Order.java
│       │   ├── OrderItem.java               # 가격 스냅샷 저장
│       │   └── OrderStatus.java
│       ├── repository/
│       │   └── OrderRepository.java
│       └── service/
│           └── OrderService.java            # productId 정렬 데드락 방지
│
└── global/
    ├── common/
    │   ├── ApiResponse.java
    │   ├── BaseEntity.java
    │   └── ErrorCode.java
    ├── config/
    │   ├── JpaConfig.java
    │   ├── RedissonConfig.java
    │   ├── SecurityConfig.java
    │   └── SwaggerConfig.java
    ├── exception/
    │   ├── CustomException.java
    │   └── GlobalExceptionHandler.java
    ├── security/
    │   └── JwtAuthenticationFilter.java
    └── util/
        └── JwtUtil.java
```

```
k6/
├── stock-benchmark.js        # 동시성 전략별 부하 테스트 (STRATEGY 환경변수로 선택)
├── run-benchmark.sh          # 5가지 전략 순차 실행
└── results/                  # 전략별 k6 측정 결과 JSON (3회 측정 중 마지막 실행)
    ├── true-no-lock.json
    ├── no-lock.json
    ├── optimistic.json
    ├── pessimistic.json
    └── redisson.json
```

</details>