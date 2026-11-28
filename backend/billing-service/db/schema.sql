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
