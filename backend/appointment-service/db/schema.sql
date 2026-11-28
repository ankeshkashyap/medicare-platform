-- Database for appointment-service (matches the Appointment entity)
CREATE DATABASE IF NOT EXISTS medicare_appointment;
USE medicare_appointment;

CREATE TABLE IF NOT EXISTS appointment (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    patient_name     VARCHAR(255) NULL,
    booked_by        VARCHAR(255) NULL,       -- username from the JWT
    doctor_id        BIGINT       NULL,
    doctor_name      VARCHAR(255) NULL,
    slot_id          BIGINT       NULL,
    appointment_date DATE         NULL,
    start_time       TIME(6)      NULL,
    end_time         TIME(6)      NULL,
    reason           VARCHAR(255) NULL,
    status           VARCHAR(20)  NULL,       -- BOOKED / COMPLETED / CANCELLED
    invoice_id       BIGINT       NULL,
    created_at       DATETIME(6)  NULL,
    PRIMARY KEY (id),
    KEY idx_appointment_patient (patient_name),
    KEY idx_appointment_doctor (doctor_id)
);
