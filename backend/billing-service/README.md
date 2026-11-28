# billing-service (port 8084)

Calculates and stores consultation invoices.
total = (consultationFee + billing.service-charge) + billing.tax-percent % of that amount
(configurable in application.yml, defaults: charge 50, tax 5 %).

Run:  mvn spring-boot:run

| Method | Path | Notes |
|--------|------|-------|
| POST | /billing/invoices | {"appointmentId","patientName","doctorId","doctorName","consultationFee"} - called by appointment-service; one invoice per appointment |
| GET | /billing/invoices?patientName= | |
| GET | /billing/invoices/{id} | |
| GET | /billing/invoices/appointment/{appointmentId} | |
| PUT | /billing/invoices/{id}/pay | PENDING -> PAID |

Tests: mvn test

Database: MySQL - set username/password in application.yml (DB_USERNAME / DB_PASSWORD), schema script in db/schema.sql.
