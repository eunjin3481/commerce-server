# Commerce Server

커머스 백엔드 서버

## 기술 스택

| 분류 | 기술 |
|------|------|
| Language | Java 21 |
| Framework | Spring Boot 4.1.1 |
| ORM | Spring Data JPA |
| DB | MySQL 8.0 |
| Cache / Lock | Redis (Redisson) |
| Auth | JWT (jjwt) |
| Docs | Springdoc OpenAPI (Swagger) |
| Infra | Docker Compose |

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

**4. API 테스트 UI**

`http://localhost:8080/index.html`

---

## 프로젝트 구조

```
src/main/java/com/commerce/server/
│
├── ServerApplication.java
│
├── domain/
│   ├── member/
│   │   ├── controller/
│   │   │   └── MemberController.java        # 회원가입, 로그인, 토큰 재발급, 로그아웃 엔드포인트
│   │   ├── dto/
│   │   │   ├── request/
│   │   │   │   ├── LoginRequest.java         # 로그인 요청 (이메일, 비밀번호)
│   │   │   │   ├── ReissueRequest.java       # 토큰 재발급 요청 (refreshToken)
│   │   │   │   └── SignUpRequest.java        # 회원가입 요청 (이름, 이메일, 비밀번호)
│   │   │   └── response/
│   │   │       └── LoginResponse.java        # 로그인 응답 (accessToken, refreshToken)
│   │   ├── entity/
│   │   │   ├── Member.java                   # 회원 엔티티
│   │   │   └── RefreshToken.java             # Refresh Token 엔티티 (회원당 1개, rotate 방식)
│   │   ├── repository/
│   │   │   ├── MemberRepository.java         # 회원 레포지토리
│   │   │   └── RefreshTokenRepository.java   # Refresh Token 레포지토리
│   │   └── service/
│   │       └── MemberService.java            # 회원가입, 로그인, 재발급, 로그아웃 비즈니스 로직
│   │
│   ├── product/
│   │   ├── controller/
│   │   │   └── ProductController.java        # 상품 등록, 목록 조회, 상세 조회 엔드포인트
│   │   ├── dto/
│   │   │   ├── request/
│   │   │   │   └── ProductCreateRequest.java # 상품 등록 요청 (이름, 가격, 설명, 초기 재고)
│   │   │   └── response/
│   │   │       ├── ProductDetailResponse.java # 상품 상세 응답 (설명·재고 포함)
│   │   │       └── ProductListResponse.java   # 상품 목록 응답 (설명 제외, 재고 포함)
│   │   ├── entity/
│   │   │   ├── Product.java                   # 상품 엔티티
│   │   │   └── Stock.java                     # 재고 엔티티 (@Version 낙관적 락)
│   │   ├── repository/
│   │   │   ├── ProductRepository.java         # 상품 레포지토리 (Stock JOIN FETCH 쿼리)
│   │   │   └── StockRepository.java           # 재고 레포지토리
│   │   └── service/
│   │       └── ProductService.java            # 상품 등록, 목록·상세 조회 비즈니스 로직
│   │
│   └── order/
│       ├── controller/
│       │   └── OrderController.java          # 주문 생성, 목록·상세 조회, 취소 엔드포인트
│       ├── dto/
│       │   ├── request/
│       │   │   ├── OrderCreateRequest.java   # 주문 생성 요청 (상품 ID + 수량 목록)
│       │   │   └── OrderItemRequest.java     # 주문 상품 요청 단건
│       │   └── response/
│       │       ├── OrderResponse.java        # 주문 상세 응답 (상품 목록 포함)
│       │       ├── OrderItemResponse.java    # 주문 상품 응답 단건
│       │       └── OrderListResponse.java    # 주문 목록 응답 (상품 목록 제외)
│       ├── entity/
│       │   ├── Order.java                    # 주문 엔티티 (@Table(name="orders"))
│       │   ├── OrderItem.java                # 주문 상품 엔티티 (가격 스냅샷 저장)
│       │   └── OrderStatus.java              # 주문 상태 enum (PENDING, PAID, CANCELLED)
│       ├── repository/
│       │   └── OrderRepository.java          # 주문 레포지토리 (OrderItem JOIN FETCH 쿼리)
│       └── service/
│           └── OrderService.java             # 주문 생성·조회·취소, 재고 차감·복원 비즈니스 로직
│
└── global/
    ├── common/
    │   ├── ApiResponse.java                 # 공통 응답 래퍼 (success, data, message)
    │   ├── BaseEntity.java                  # 공통 엔티티 베이스 (createdAt, updatedAt)
    │   └── ErrorCode.java                   # 비즈니스 예외 코드 enum
    ├── config/
    │   ├── JpaConfig.java                   # JPA Auditing 활성화
    │   ├── SecurityConfig.java              # Spring Security 설정 (JWT 필터, 경로 인가)
    │   └── SwaggerConfig.java               # Swagger 설정 (JWT 인증 헤더 전역 등록)
    ├── exception/
    │   ├── CustomException.java             # 비즈니스 예외 (ErrorCode 포함)
    │   └── GlobalExceptionHandler.java      # 전역 예외 처리 (@RestControllerAdvice)
    ├── security/
    │   └── JwtAuthenticationFilter.java     # JWT 검증 필터 (SecurityContext에 memberId 저장)
    └── util/
        └── JwtUtil.java                     # JWT 생성, 검증, 파싱 유틸
```
