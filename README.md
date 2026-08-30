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
