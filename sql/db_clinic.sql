CREATE DATABASE IF NOT EXISTS db_clinic
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE db_clinic;

CREATE TABLE IF NOT EXISTS doctors (
    id           INT           PRIMARY KEY,
    name         VARCHAR(100)  NOT NULL,
    specialty    VARCHAR(60)   NOT NULL,
    salary       DECIMAL(10,2) NOT NULL DEFAULT 0,
    full_time    BOOLEAN       NOT NULL DEFAULT FALSE,
    telemedicine BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS patients (
    id          INT          AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    phone       VARCHAR(20)  NOT NULL,
    age         INT          NOT NULL,
    gender      VARCHAR(10)  NOT NULL,
    insured     BOOLEAN      NOT NULL DEFAULT FALSE,
    first_visit BOOLEAN      NOT NULL DEFAULT TRUE,
    notes       TEXT
);

CREATE TABLE IF NOT EXISTS appointments (
    id         INT         AUTO_INCREMENT PRIMARY KEY,
    patient_id INT         NOT NULL,
    doctor_id  INT         NOT NULL,
    `date`     DATE        NOT NULL,
    `time`     TIME        NOT NULL,
    status     VARCHAR(10) NOT NULL DEFAULT 'Pending',
    notes      TEXT,
    CONSTRAINT fk_app_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_app_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors (id),
    CONSTRAINT uq_doctor_slot UNIQUE (doctor_id, `date`, `time`)
);

CREATE TABLE IF NOT EXISTS invoices (
    id             INT           AUTO_INCREMENT PRIMARY KEY,
    appointment_id INT           NOT NULL,
    amount         DECIMAL(10,2) NOT NULL,
    payment_method VARCHAR(10)   NOT NULL,
    paid           BOOLEAN       NOT NULL DEFAULT FALSE,
    invoice_date   DATE          NOT NULL,
    notes          TEXT,
    CONSTRAINT fk_inv_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id) ON DELETE CASCADE,
    CONSTRAINT uq_invoice_appointment UNIQUE (appointment_id)
);

CREATE TABLE IF NOT EXISTS admin_accounts (
    singleton TINYINT PRIMARY KEY DEFAULT 1 CHECK (singleton = 1),
    id INT UNIQUE,
    password_hash VARCHAR(150),
    CHECK ((id IS NULL AND password_hash IS NULL)
        OR (id IS NOT NULL AND id > 0 AND password_hash IS NOT NULL))
);

INSERT INTO admin_accounts (singleton) VALUES (1)
ON DUPLICATE KEY UPDATE singleton = 1;
