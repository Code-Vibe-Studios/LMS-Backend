# LMS Platform Backend - Phase 1

Enterprise-grade Spring Boot backend for Phase 1 of a multi-institute LMS platform.

This release covers:
- JWT authentication and authorization
- Super Admin platform access
- Institute Admin institute-scoped access
- Institute management
- Institute admin management
- Super Admin dashboard summary
- Institute Admin dashboard and profile management

This release does not include:
- teacher management
- student management
- courses
- batches
- assessments
- assignments
- live classes
- class recordings

## Tech Stack

- Java 17
- Spring Boot 3.5.11
- Spring Web
- Spring Security
- Spring Data JPA
- MySQL
- Flyway
- Bean Validation
- JWT
- Lombok
- OpenAPI / Swagger UI
- Maven

## Architecture Highlights

- DTO-driven API contracts
- Stateless JWT authentication
- Role-based authorization with Spring Security
- Consistent success and error response envelopes
- JPA auditing for `createdAt` and `updatedAt`
- Flyway migrations for schema and seed data
- Clean modular package layout ready for future `TEACHER` and `STUDENT` expansion
- Frontend-friendly JSON responses and validation errors

## Package Structure

```text
com.example.lms
├── auth
├── common
├── config
├── dashboard
├── institute
├── security
└── user
```

## Prerequisites

- Java 17
- Maven 3.9+
- MySQL 8+ or Aiven MySQL

## MySQL Setup

The app is now configured for MySQL and the default datasource points to the provided Aiven MySQL instance.

If you want to use a different MySQL database, override:
- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

## Environment Configuration

The application reads configuration from environment variables with safe local defaults.

Core variables:
- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `JWT_ACCESS_TOKEN_EXPIRATION_MINUTES`
- `SERVER_PORT`
- `SPRING_PROFILES_ACTIVE`

Example local export:

```bash
export DB_URL=jdbc:mysql://localhost:3306/lms?sslMode=REQUIRED
export DB_USERNAME=root
export DB_PASSWORD=your_password
export JWT_SECRET=Y29kZXgtbG1zLXBsYXRmb3JtLWp3dC1zZWNyZXQtY2hhbmdlLW1lLWJlZm9yZS1wcm9kdWN0aW9u
export JWT_ACCESS_TOKEN_EXPIRATION_MINUTES=120
export SPRING_PROFILES_ACTIVE=dev
```

Configuration files:
- [`application.yml`](/Users/mounishpv/Desktop/LMS-Backend/src/main/resources/application.yml)
- [`application-dev.yml`](/Users/mounishpv/Desktop/LMS-Backend/src/main/resources/application-dev.yml)

## Flyway Notes

Flyway runs automatically on startup.

Migration files:
- [`V1__create_phase_1_schema.sql`](/Users/mounishpv/Desktop/LMS-Backend/src/main/resources/db/migration/V1__create_phase_1_schema.sql)
- [`V2__seed_default_super_admin.sql`](/Users/mounishpv/Desktop/LMS-Backend/src/main/resources/db/migration/V2__seed_default_super_admin.sql)

The default Super Admin is seeded through Flyway with a BCrypt password hash.

## Run Locally

```bash
mvn clean spring-boot:run
```

## Default Super Admin Credentials

- Email: `codevibestudios@gmail.com`
- Password: `password`

## Swagger / OpenAPI

After the application starts:
- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- Static API contract: [phase-1-api-contract.yaml](/Users/mounishpv/Desktop/LMS-Backend/docs/phase-1-api-contract.yaml)

## API Response Standard

Success:

```json
{
  "success": true,
  "message": "Institute created successfully",
  "data": {}
}
```

Error:

```json
{
  "success": false,
  "message": "Validation failed",
  "errors": {
    "email": "Email already exists"
  },
  "timestamp": "2026-04-02T12:00:00Z"
}
```

## Example API Usage

### Login

```bash
curl --request POST 'http://localhost:8080/api/v1/auth/login' \
  --header 'Content-Type: application/json' \
  --data-raw '{
    "email": "codevibestudios@gmail.com",
    "password": "password"
  }'
```

### Create Institute

```bash
curl --request POST 'http://localhost:8080/api/v1/super-admin/institutes' \
  --header 'Authorization: Bearer <TOKEN>' \
  --header 'Content-Type: application/json' \
  --data-raw '{
    "name": "ABC Institute",
    "code": "ABC001",
    "email": "contact@abc.com",
    "phone": "9876543210",
    "address": "Hyderabad",
    "status": "ACTIVE"
  }'
```

### Create Institute Admin

```bash
curl --request POST 'http://localhost:8080/api/v1/super-admin/institute-admins' \
  --header 'Authorization: Bearer <TOKEN>' \
  --header 'Content-Type: application/json' \
  --data-raw '{
    "firstName": "John",
    "lastName": "Doe",
    "email": "john@abc.com",
    "phone": "9999999999",
    "password": "Admin@123",
    "instituteId": 1,
    "status": "ACTIVE"
  }'
```

### Update Institute Admin Profile

```bash
curl --request PUT 'http://localhost:8080/api/v1/institute-admin/profile' \
  --header 'Authorization: Bearer <TOKEN>' \
  --header 'Content-Type: application/json' \
  --data-raw '{
    "firstName": "John",
    "lastName": "Doe",
    "phone": "9999999999"
  }'
```

## Frontend Integration Notes

- CORS is enabled for `http://localhost:3000`
- All endpoints return predictable JSON response envelopes
- Validation errors are returned in a field-wise `errors` map
- HTTP status codes align with frontend needs:
  - `200` for successful reads/updates
  - `201` for resource creation
  - `400` for validation/business errors
  - `401` for unauthenticated access
  - `403` for forbidden or inactive-access scenarios
  - `404` for missing resources
  - `409` for duplicates/conflicts

## Testing

Included tests cover:
- institute service duplicate validation
- auth login success
- auth login rejection for inactive institute access
- super admin institute creation
- forbidden access for institute admin on super admin APIs
- institute admin profile fetch/update

Run tests with:

```bash
mvn test
```

## Notes

- Emails are normalized to lowercase before persistence.
- Institute codes are normalized to uppercase.
- Passwords are never returned in API responses.
- `SUPER_ADMIN` and `INSTITUTE_ADMIN` are active Phase 1 roles.
- `TEACHER` and `STUDENT` are included at enum and schema level for future expansion only.
