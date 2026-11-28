# doctor-service (port 8082)

Doctor profiles and their time slots. Sample doctors + slots for tomorrow are created on first start.

Run:  mvn spring-boot:run
Second instance (load balancing demo):  mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8092
(both instances use the same MySQL database)

| Method | Path | Notes |
|--------|------|-------|
| POST | /doctors | {"name","specialization","facility","consultationFee","experienceYears"} |
| GET | /doctors?specialization= | list / filter |
| GET | /doctors/{id} | |
| PUT | /doctors/{id} | |
| DELETE | /doctors/{id} | also removes its slots |
| POST | /doctors/{id}/slots | {"slotDate":"2026-10-05","startTime":"09:00","endTime":"09:30"} - overlaps rejected (409) |
| GET | /doctors/{id}/slots?date=&availableOnly=true | |
| PUT | /doctors/{id}/slots/{slotId}/book | used by appointment-service, 409 if already booked |
| PUT | /doctors/{id}/slots/{slotId}/release | used by appointment-service |
| GET | /doctors/whoami | shows which instance/port answered |

Tests: mvn test

Database: MySQL - set username/password in application.yml (DB_USERNAME / DB_PASSWORD), schema script in db/schema.sql.
