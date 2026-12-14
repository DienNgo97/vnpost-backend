# vnpost-backend

Backend cho 4 hệ thống VNPOST Map. Java 17, Spring Boot 3.5.14, Maven multi-module.

| Module | Cổng | Schema | Hệ thống |
| --- | --- | --- | --- |
| `common` | | | JWT (jjwt 0.12.6), CORS, rate limit Bucket4j 8.15, xử lý lỗi chung |
| `map-service` | 8081 | `vnp_map` | HT1: bản đồ, địa điểm, tìm kiếm (Meilisearch, fallback MySQL LIKE) |
| `moderation-service` | 8082 | `vnp_moderation` | HT2: kiểm duyệt |
| `appeal-service` | 8083 | `vnp_appeal` | HT3: appeal |
| `admin-service` | 8084 | `vnp_report` | HT4: dashboard, xuất Excel |

## Chạy trên máy

1. Bật hạ tầng trong repo `vnpost-infra` (`docker compose up -d`).
2. Đặt biến môi trường theo `vnpost-infra/.env.example` (ít nhất `MYSQL_PASSWORD`, `REDIS_PASSWORD`, `APP_JWT_SECRET`).
3. Chạy một service:

```bash
./mvnw -pl map-service -am spring-boot:run -Dspring-boot.run.profiles=local
```

Profile: `local` (IDE, seed dữ liệu, Meilisearch tắt), `dev` (đủ hạ tầng, bật Meilisearch), `tunnel` (mở ra ngoài qua đường hầm), `prod` (`ddl-auto=validate`, tắt Swagger). Thêm `google` để bật đăng nhập Google, ví dụ `local,google`.

Lần đầu chạy với `local` hoặc `dev`, `map-service` nạp 34 tỉnh/thành và 1000 địa điểm mô phỏng (tên, số điện thoại, phường/xã là dữ liệu giả lập).

- Swagger UI: `http://localhost:8081/swagger-ui.html`
- Prometheus: `http://localhost:8081/actuator/prometheus`

## Test

```bash
./mvnw verify   # JUnit 5, Spring Security Test, Testcontainers MySQL (cần Docker)
```

## Secrets

Không commit mật khẩu, khoá JWT, client secret Google, mật khẩu ứng dụng Gmail hay file service account Firebase. Tất cả đọc từ biến môi trường; `.gitignore` chặn các file thường chứa secret và CI chạy gitleaks.
