# api-gateway (port 8080)

Single entry point for the React app. Routes (load balanced through Eureka):

| Path | Service |
|------|---------|
| /auth/**         | auth-service |
| /doctors/**      | doctor-service |
| /appointments/** | appointment-service |
| /billing/**      | billing-service |

- /auth/** is public. Every other call needs `Authorization: Bearer <token>`.
- Modifying doctors, completing appointments and creating invoices need the ADMIN or DOCTOR role.
- CORS is enabled for http://localhost:3000 and http://localhost:5173 (edit application.yml for other origins).
- jwt.secret must be identical to auth-service.

Run:  mvn spring-boot:run     Tests: mvn test
