# auth-service (port 8081)

Registers users, checks passwords (BCrypt) and issues JWT tokens.

Run:  mvn spring-boot:run     (Java 17+, Maven 3.9+)

| Method | Path | Body |
|--------|------|------|
| POST | /auth/register | {"username","password","role"}  role = PATIENT (default) / DOCTOR / ADMIN |
| POST | /auth/login | {"username","password"} |

Both return {"token","tokenType","username","role"}.
A default user is created on first start: admin / admin123 (ADMIN).

The jwt.secret in application.yml must be identical to the one in api-gateway.
Tests: mvn test

Database: MySQL - set username/password in application.yml (DB_USERNAME / DB_PASSWORD), schema script in db/schema.sql.
