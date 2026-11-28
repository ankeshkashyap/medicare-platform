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
