# SS15 Milk Tea Shop API

REST API for a milk tea shop built with Spring Boot. The project is implemented lesson by lesson with JWT authentication, role based authorization, products, orders, users, reviews, and revenue reports.

## Technology

- Java 17
- Spring Boot 3
- Gradle Groovy
- Spring Web, Spring Security, Spring Data JPA, Validation
- JJWT
- H2 for local/test defaults, MySQL driver for runtime configuration

## Roles

- `CUSTOMER` maps to `ROLE_CUSTOMER`
- `STAFF` maps to `ROLE_STAFF`
- `ADMIN` maps to `ROLE_ADMIN`

New registrations always receive `CUSTOMER`.

## Configuration

Environment variables:

- `DB_URL`, default `jdbc:h2:mem:ss15;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE`
- `DB_USERNAME`, default `sa`
- `DB_PASSWORD`, default empty
- `JWT_SECRET`, default local development secret only
- `JWT_ACCESS_EXPIRATION`, default `3600000`
- `JWT_REFRESH_EXPIRATION`, default `604800000`

Do not use committed defaults for production secrets.

## Run

```bash
./gradlew bootRun
```

## Test

```bash
./gradlew clean test
```

## Authentication Endpoints

Public:

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/refresh`

Register:

```json
{
  "phone": "0987654321",
  "email": "customer@example.com",
  "password": "12345678"
}
```

Login:

```json
{
  "email": "customer@example.com",
  "password": "12345678"
}
```

Use the returned access token as:

```http
Authorization: Bearer <access-token>
```

Refresh:

```json
{
  "refreshToken": "<refresh-token>"
}
```

Never use sample data in production.

## Product Endpoints

Public:

- `GET /api/products`
- `GET /api/products/{id}`

Bearer access token required:

- `POST /api/products` for `ADMIN` or `STAFF`
- `PUT /api/products/{id}` for `ADMIN` or `STAFF`
- `DELETE /api/products/{id}` for `ADMIN` or `STAFF`

## Order Endpoints

Bearer access token required:

- `POST /api/orders` for `CUSTOMER`
- `GET /api/orders/my` for `CUSTOMER`
- `GET /api/orders` for `ADMIN` or `STAFF`
- `PUT /api/orders/{id}/status` for `ADMIN` or `STAFF`

Create order:

```json
{
  "items": [
    {
      "productId": 1,
      "quantity": 2
    }
  ]
}
```

## User Endpoints

Bearer access token required:

- `GET /api/users/me` for any authenticated user
- `PUT /api/users/{id}/role` for `ADMIN`

Update role:

```json
{
  "role": "STAFF"
}
```

## Review And Report Endpoints

Public:

- `GET /api/products/{id}/reviews`

Bearer access token required:

- `POST /api/reviews` for `CUSTOMER` with a completed purchase of the product
- `GET /api/reports/revenue?type=month` for `ADMIN`

Create review:

```json
{
  "productId": 1,
  "rating": 5,
  "comment": "Great milk tea"
}
```

Revenue response:

```json
{
  "type": "month",
  "totalRevenue": 1500000
}
```
