# appointment-service (port 8083)

Booking lifecycle: BOOKED -> COMPLETED or CANCELLED.

Talks to other services by their Eureka name using a load-balanced RestTemplate:
- book:     appointment -> doctor-service (reserves the slot, refuses if already booked)
- cancel:   appointment -> doctor-service (releases the slot)
- complete: appointment -> doctor-service (gets the fee) -> billing-service (creates the invoice)

Run:  mvn spring-boot:run   (doctor-service and billing-service must be running for real calls)

| Method | Path | Notes |
|--------|------|-------|
| POST | /appointments | {"patientName","doctorId","slotId","reason"} |
| GET | /appointments?patientName=&doctorId= | |
| GET | /appointments/my | appointments booked by the logged-in user (X-User-Name from the gateway) |
| GET | /appointments/{id} | |
| PUT | /appointments/{id}/cancel | |
| PUT | /appointments/{id}/complete | creates the invoice (ADMIN / DOCTOR only at the gateway) |

Tests: mvn test  (doctor and billing calls are mocked in the tests)

Database: MySQL - set username/password in application.yml (DB_USERNAME / DB_PASSWORD), schema script in db/schema.sql.
