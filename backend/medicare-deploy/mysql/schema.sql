-- All four MediCare databases in one file. Run it in MySQL Workbench or:  mysql -u root -p < schema.sql

-- Database for auth-service (matches the JPA entity com.medicare.auth.model.User)
CREATE DATABASE IF NOT EXISTS medicare_auth;
USE medicare_auth;

CREATE TABLE IF NOT EXISTS users (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,   -- BCrypt hash
    role     VARCHAR(255) NOT NULL,   -- PATIENT / DOCTOR / ADMIN
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username)
);

-- Database for doctor-service (matches Doctor and DoctorSlot entities)
CREATE DATABASE IF NOT EXISTS medicare_doctor;
USE medicare_doctor;

CREATE TABLE IF NOT EXISTS doctor (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    name             VARCHAR(255)  NOT NULL,
    specialization   VARCHAR(255)  NOT NULL,
    facility         VARCHAR(255)  NOT NULL,
    consultation_fee DECIMAL(38,2) NOT NULL,
    experience_years INT           NULL,
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS doctor_slot (
    id         BIGINT  NOT NULL AUTO_INCREMENT,
    doctor_id  BIGINT  NOT NULL,
    slot_date  DATE    NOT NULL,
    start_time TIME(6) NOT NULL,
    end_time   TIME(6) NOT NULL,
    booked     BIT(1)  NOT NULL DEFAULT b'0',
    version    BIGINT  NULL,              -- optimistic locking: prevents double booking
    PRIMARY KEY (id),
    KEY idx_slot_doctor_date (doctor_id, slot_date)
);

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

-- Database for billing-service (matches the Invoice entity)
CREATE DATABASE IF NOT EXISTS medicare_billing;
USE medicare_billing;

CREATE TABLE IF NOT EXISTS invoice (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    appointment_id   BIGINT        NOT NULL,
    patient_name     VARCHAR(255)  NULL,
    doctor_id        BIGINT        NULL,
    doctor_name      VARCHAR(255)  NULL,
    consultation_fee DECIMAL(38,2) NULL,
    service_charge   DECIMAL(38,2) NULL,
    tax_amount       DECIMAL(38,2) NULL,
    total_amount     DECIMAL(38,2) NULL,
    status           VARCHAR(20)   NULL,      -- PENDING / PAID
    created_at       DATETIME(6)   NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_invoice_appointment (appointment_id)   -- one invoice per appointment
);

