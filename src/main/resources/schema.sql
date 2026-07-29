-- =====================================================================
-- Student Management System - Database Schema
-- MySQL 8.0+
--
-- Note: The default administrator account is NOT seeded here. It is
-- created at application startup with a freshly generated BCrypt hash
-- (see AuthService.ensureDefaultAdmin) so the stored hash is always valid.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS student_mgmt
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE student_mgmt;

-- ---------------------------------------------------------------------
-- 1. Users - authentication & authorization
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id            INT AUTO_INCREMENT PRIMARY KEY,
    username           VARCHAR(60)  NOT NULL UNIQUE,
    password_hash      VARCHAR(100) NOT NULL,
    full_name          VARCHAR(120) NOT NULL,
    role               ENUM('ADMIN', 'STAFF') NOT NULL DEFAULT 'STAFF',
    is_active          BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_attempts    INT          NOT NULL DEFAULT 0,
    locked_until       TIMESTAMP    NULL,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- 2. Students
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS students (
    student_id      INT AUTO_INCREMENT PRIMARY KEY,
    roll_no         VARCHAR(20)  NOT NULL UNIQUE,
    first_name      VARCHAR(60)  NOT NULL,
    last_name       VARCHAR(60)  NOT NULL,
    email           VARCHAR(160) NOT NULL UNIQUE,
    phone           VARCHAR(20)  NOT NULL,
    dob             DATE         NULL,
    gender          ENUM('M', 'F', 'O') NOT NULL,
    enrollment_date DATE         NOT NULL,
    gpa             DECIMAL(3, 2) NULL CHECK (gpa >= 0.00 AND gpa <= 4.00),
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_students_roll (roll_no),
    INDEX idx_students_email (email),
    INDEX idx_students_name (last_name, first_name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- 3. Audit log
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    audit_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(60) NOT NULL,
    action     ENUM('CREATE', 'UPDATE', 'DELETE', 'LOGIN', 'LOGIN_FAILED', 'EXPORT') NOT NULL,
    entity     VARCHAR(40) NOT NULL,
    entity_id  INT         NULL,
    details    TEXT        NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_user (username)
) ENGINE = InnoDB;
