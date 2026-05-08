# VNPAY Token Demo

Demo Spring Boot cho luong:

- Tao token the
- Thanh toan va luu token (pay-and-create)
- Thanh toan bang token
- Xoa token
- Nhan callback Return/IPN tu VNPAY va doi soat trang thai giao dich

## 1) Cong nghe va yeu cau

- Java 17
- Maven 3.8+
- Spring Boot 3.0.6
- H2 (file mode) + Spring Data JPA
- Thymeleaf cho giao dien demo

## 2) Cau truc chinh

- `src/main/java/com/vnpay/springboot/token/controller/VNPayTokenController.java`
  - Endpoint giao dien va callback (`/return`, `/ipn`)
- `src/main/java/com/vnpay/springboot/token/service/VNPayTokenService.java`
  - Build URL ky so
  - Xu ly Return/IPN
  - Cap nhat trang thai giao dich
- `src/main/java/com/vnpay/springboot/token/entity/TokenTransaction.java`
  - Bang luu giao dich token
- `src/main/java/com/vnpay/springboot/Config/VNPayIpnSecurityConfig.java`
  - Cau hinh whitelist IP cho IPN
- `src/main/resources/templates/`
  - Giao dien demo token

## 3) Cau hinh

Sua file `src/main/resources/application.properties` truoc khi chay.

### 3.1 Thong so server/database mac dinh

```properties
server.port=9999
server.address=0.0.0.0

spring.datasource.url=jdbc:h2:file:./data/vnpay-demo-db;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE
spring.datasource.username=sa
spring.datasource.password=
spring.datasource.driver-class-name=org.h2.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect

spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

H2 Console: [http://localhost:9999/h2-console](http://localhost:9999/h2-console)

### 3.2 Thong so VNPAY Token

```properties
vnpay.token.tmn-code=...
vnpay.token.secret-key=...
vnpay.token.create-token-url=https://sandbox.vnpayment.vn/token_ui/create-token.html
vnpay.token.pay-create-token-url=https://sandbox.vnpayment.vn/token_ui/pay-create-token.html
vnpay.token.payment-token-url=https://sandbox.vnpayment.vn/token_ui/payment-token.html
vnpay.token.remove-token-url=https://sandbox.vnpayment.vn/token_ui/remove-token.html
vnpay.token.return-url=http://localhost:9999/vnpay/token/return
vnpay.token.cancel-url=http://localhost:9999/vnpay/token/return
vnpay.token.version=2.1.0
```

Luu y:

- `vnpay.token.secret-key` phai dung voi `tmn-code`.
- `return-url` phai public neu test callback tu he thong ben ngoai.
- `cancel-url` dang tro ve cung trang Return trong demo.

### 3.3 Cau hinh bao mat IPN

```properties
vnpay.ipn.enforce-whitelist=true
vnpay.ipn.whitelist=113.160.92.202,203.205.17.226,...
```

- Khi `enforce-whitelist=true`, request IPN co IP khong nam trong whitelist se bi tu choi voi `RspCode=99`.
- Logic check nam o controller: `VNPayTokenController.isIpAllowed(...)`.

## 4) Chay ung dung

Tai thu muc project:

```bash
mvn spring-boot:run
```

Khi start xong, truy cap:

- Tao token: [http://localhost:9999/vnpay/token/create](http://localhost:9999/vnpay/token/create)
- Thanh toan va luu token: [http://localhost:9999/vnpay/token/pay-create](http://localhost:9999/vnpay/token/pay-create)
- Thanh toan bang token: [http://localhost:9999/vnpay/token/pay](http://localhost:9999/vnpay/token/pay)
- Xoa token: [http://localhost:9999/vnpay/token/remove](http://localhost:9999/vnpay/token/remove)

## 5) Callback Return va IPN

### Return URL

- Endpoint: `GET /vnpay/token/return`
- Muc dich:
  - Xac minh chu ky callback
  - Hien thi ket qua cho nguoi dung
  - Cap nhat thong tin giao dich (raw return, status)

### IPN URL

- Endpoint: `GET|POST /vnpay/token/ipn`
- Muc dich:
  - Xac minh checksum
  - Tim giao dich theo `vnp_txn_ref`
  - Doi soat amount
  - Dam bao idempotent (chi xu ly khi status `PENDING`)
  - Tra phan hoi JSON dung chuan VNPAY

### Ma phan hoi IPN dang su dung

- `00`: Confirm Success
- `01`: Order not Found
- `02`: Order already confirmed
- `04`: Invalid Amount
- `97`: Invalid Checksum
- `99`: Unknown error / Invalid IP (tai tang controller)

## 6) Kiem thu

Chay test:

```bash
mvn test
```

Test da cover cac nhanh chinh cua IPN:

- Sai checksum (`97`)
- Thieu/khong ton tai `txn_ref` (`01`)
- Sai amount (`04`)
- Don hang da confirm (`02`)
- Success/fail cap nhat trang thai giao dich

## 7) Logging va audit

- Callback inbound/outbound duoc ghi qua `VNPayAuditLogService`.
- Filter `VNPayCallbackLoggingFilter` log ngay khi co request vao callback URL.
- URL Return/IPN duoc log luc startup boi `VNPayUrlStartupLogger`.

## 8) Luu y khi demo va trien khai

- Khong commit secret key that.
- Trong moi truong production:
  - Dat whitelist IP theo tai lieu VNPAY moi nhat
  - Dat app sau reverse proxy tin cay va cau hinh forwarded headers dung cach
  - Bat HTTPS cho callback URL
  - Theo doi retry IPN va co co che canh bao

## 9) Thao tac nhanh

- Chay app: `mvn spring-boot:run`
- Chay test: `mvn test`
- H2 console: `http://localhost:9999/h2-console`

---

Neu can bo tai lieu nay theo quy trinh noi bo (CI/CD, docker, env profile, release checklist), co the them section "Deployment Guide" rieng cho moi moi truong.