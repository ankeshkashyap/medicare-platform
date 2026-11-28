# MediCare Health Alliances - backend

Six Spring Boot 3.3 services (Java 17+, Maven 3.9+, MySQL 8, no Lombok).

| Service | Port | Purpose |
|---------|------|---------|
| eureka-server       | 8761 | service discovery (skip it if you already run your own on 8761) |
| api-gateway         | 8080 | single entry point, JWT check, routing + load balancing |
| auth-service        | 8081 | register / login, issues JWT |
| doctor-service      | 8082 | doctors and their time slots |
| appointment-service | 8083 | booking lifecycle, calls doctor + billing |
| billing-service     | 8084 | invoice calculation |

## Database (MySQL)
Each service has its own database, so the services stay independent:

| Service | Database | Tables |
|---------|----------|--------|
| auth-service        | medicare_auth        | users |
| doctor-service      | medicare_doctor      | doctor, doctor_slot |
| appointment-service | medicare_appointment | appointment |
| billing-service     | medicare_billing     | invoice |

1. Install MySQL 8 and start it on port 3306.
2. Set your MySQL user and password in the `application.yml` of the four services that use a database
   (auth, doctor, appointment, billing):

       username: ${DB_USERNAME:root}      <- change "root" if you use another user
       password: ${DB_PASSWORD:root}      <- change "root" to your MySQL password

   Instead of editing the file you can set the environment variables DB_USERNAME and DB_PASSWORD
   (STS: Run Configurations -> Environment). If MySQL is not on localhost, set DB_HOST or edit the url.
3. Create the schema. Either run `mysql/schema.sql` from this folder (MySQL Workbench: File -> Open SQL Script -> Run),
   or do nothing: the URL has `createDatabaseIfNotExist=true` and Hibernate (`ddl-auto: update`) creates the
   same tables on first start. Each service folder also has its own `db/schema.sql`.

The column names in the SQL script are exactly what the JPA entities map to (camelCase field -> snake_case column).

## Folder layout
Extract every zip into the same folder so they sit side by side:

    medicare/
      eureka-server/  api-gateway/  auth-service/  doctor-service/
      appointment-service/  billing-service/  medicare-deploy/

## Run locally (one terminal per service)
Start in this order, inside each service folder:

    mvn spring-boot:run

1. eureka-server  2. auth-service, doctor-service, billing-service  3. appointment-service  4. api-gateway

Wait about 30 seconds after the last one starts - Eureka registration and the gateway's
copy of the registry are refreshed every 30 s. Check http://localhost:8761 : all services should be listed.
You can also import each folder as a Maven project in IntelliJ / Eclipse / STS and run the main class.

If Eureka is on another host or port, change `eureka.client.service-url.defaultZone` in each application.yml.
The React app only ever talks to http://localhost:8080 (the gateway).

## Quick test through the gateway (curl, or the same calls in Postman)

    # 1. login as the built-in admin
    curl -s -X POST localhost:8080/auth/login -H "Content-Type: application/json" \
         -d '{"username":"admin","password":"admin123"}'
    # copy the token:   ADMIN=<token>

    # 2. doctors and free slots (sample data is created on first start, slots are for "tomorrow")
    curl -s localhost:8080/doctors -H "Authorization: Bearer $ADMIN"
    curl -s "localhost:8080/doctors/1/slots?availableOnly=true" -H "Authorization: Bearer $ADMIN"

    # 3. register a patient
    curl -s -X POST localhost:8080/auth/register -H "Content-Type: application/json" \
         -d '{"username":"asha","password":"asha123"}'
    # copy the token:   PATIENT=<token>

    # 4. book slot 1 of doctor 1 as the patient
    curl -s -X POST localhost:8080/appointments -H "Authorization: Bearer $PATIENT" \
         -H "Content-Type: application/json" \
         -d '{"patientName":"Asha","doctorId":1,"slotId":1,"reason":"Checkup"}'

    # 5. try to book the same slot again -> 409 Conflict

    # 6. doctor/admin completes the consultation -> invoice is created by billing-service
    curl -s -X PUT localhost:8080/appointments/1/complete -H "Authorization: Bearer $ADMIN"

    # 7. see the invoice, pay it
    curl -s localhost:8080/billing/invoices -H "Authorization: Bearer $PATIENT"
    curl -s -X PUT localhost:8080/billing/invoices/1/pay -H "Authorization: Bearer $PATIENT"

The sample slots are created for the day after the very first start. If you start the project on a
later day, add new slots: POST /doctors/1/slots  {"slotDate":"2026-10-05","startTime":"09:00","endTime":"09:30"}

Roles: PATIENT (default), DOCTOR, ADMIN. Only ADMIN/DOCTOR may change doctors/slots, complete
appointments and create invoices - everything else needs just a valid token.
(Anyone can register as ADMIN in this project to keep it simple - restrict that for real use.)

## Load balancing demo
Start a second doctor-service instance (it uses the same MySQL database):

    mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8092

Eureka now lists two DOCTOR-SERVICE instances. Call this a few times through the gateway and
watch the port alternate:

    curl -s localhost:8080/doctors/whoami -H "Authorization: Bearer $ADMIN"

Appointment-service uses the same mechanism when it calls doctor-service.

## Tests
Run `mvn test` inside a service folder.
- Unit tests (Mockito): business rules such as double booking, slot overlap, invoice calculation, JWT checks
- Integration tests (SpringBootTest + MockMvc + in-memory H2, so no MySQL is needed to run the tests): the REST APIs of each service.
  In appointment-service the calls to doctor/billing are mocked, so no other service has to be running.

## Deploy with Docker
Needs Docker Desktop. This also starts a MySQL 8 container and creates the schema. From this folder:

    docker compose up --build

The first build takes a few minutes (Maven runs inside Docker). Gateway: http://localhost:8080,
Eureka dashboard: http://localhost:8761. Use a different JWT secret with
`JWT_SECRET=your-own-long-secret docker compose up --build` (at least 32 characters).
The MySQL root password defaults to `root` (change it with `MYSQL_ROOT_PASSWORD=... docker compose up --build`).
Database files are kept in the `mysql-data` Docker volume; `docker compose down -v` wipes them.

## Where the requirements are covered
- JWT authentication: auth-service issues tokens, api-gateway `JwtAuthenticationFilter` verifies them
- API Gateway routing: api-gateway `application.yml` (routes)
- Eureka + load balancing: every service registers; gateway and appointment-service call `lb://` / `http://service-name`
- Inter-service communication: appointment -> doctor (book / release slot, fee) -> billing (invoice)
- Booking and schedule APIs: doctor-service (slots) and appointment-service
- Tests: `src/test` in every service
