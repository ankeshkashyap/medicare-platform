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
