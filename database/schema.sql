CREATE DATABASE IF NOT EXISTS blood_donor_db;
USE blood_donor_db;

CREATE TABLE IF NOT EXISTS hospitals
(
    hospital_id              VARCHAR(20)  PRIMARY KEY,
    hospital_name            VARCHAR(120) NOT NULL,
    city                     VARCHAR(80)  NOT NULL,
    contact_number           VARCHAR(20)  NOT NULL,
    emergency_ward_available BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS patients
(
    patient_id           VARCHAR(20)  PRIMARY KEY,
    name                 VARCHAR(100) NOT NULL,
    age                  INT          NOT NULL,
    gender               VARCHAR(20)  NOT NULL,
    phone_number         VARCHAR(20),
    email                VARCHAR(120),
    city                 VARCHAR(80),
    required_blood_group VARCHAR(5)   NOT NULL,
    medical_reason       VARCHAR(200),
    hospital_id          VARCHAR(20),
    CONSTRAINT chk_patient_age CHECK (age BETWEEN 1 AND 120),
    CONSTRAINT chk_patient_blood_group CHECK (required_blood_group IN ('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-')),
    CONSTRAINT fk_patients_hospital
        FOREIGN KEY (hospital_id) REFERENCES hospitals (hospital_id)
        ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS donors
(
    donor_id           VARCHAR(20)  PRIMARY KEY,
    name               VARCHAR(100) NOT NULL,
    age                INT          NOT NULL,
    gender             VARCHAR(20)  NOT NULL,
    blood_group        VARCHAR(5)   NOT NULL,
    weight_kg          DOUBLE       NOT NULL,
    phone_number       VARCHAR(15)  NOT NULL UNIQUE,
    email              VARCHAR(120),
    emergency_contact  VARCHAR(20),
    street             VARCHAR(150),
    city               VARCHAR(80)  NOT NULL,
    state              VARCHAR(80),
    pincode            VARCHAR(15),
    available          BOOLEAN      NOT NULL DEFAULT TRUE,
    availability_note  VARCHAR(150),
    donation_count     INT          NOT NULL DEFAULT 0,
    last_donation_date VARCHAR(30),
    CONSTRAINT chk_donor_age CHECK (age BETWEEN 18 AND 65),
    CONSTRAINT chk_donor_weight CHECK (weight_kg >= 50.0),
    CONSTRAINT chk_donor_blood_group CHECK (blood_group IN ('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'))
);

CREATE TABLE IF NOT EXISTS blood_requests
(
    request_id           VARCHAR(20) PRIMARY KEY,
    patient_id           VARCHAR(20) NOT NULL,
    hospital_id          VARCHAR(20) NOT NULL,
    required_blood_group VARCHAR(5)  NOT NULL,
    units_required       INT         NOT NULL,
    urgency_level        VARCHAR(20) NOT NULL,
    status               VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    request_date         VARCHAR(30) NOT NULL,
    CONSTRAINT chk_req_units CHECK (units_required BETWEEN 1 AND 10),
    CONSTRAINT chk_req_urgency CHECK (urgency_level IN ('NORMAL', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_req_status CHECK (status IN ('PENDING', 'FULFILLED', 'CANCELLED')),
    CONSTRAINT chk_req_blood_group CHECK (required_blood_group IN ('A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-')),
    CONSTRAINT fk_requests_patient
        FOREIGN KEY (patient_id) REFERENCES patients (patient_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_requests_hospital
        FOREIGN KEY (hospital_id) REFERENCES hospitals (hospital_id)
        ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS donation_records
(
    record_id     VARCHAR(20)  PRIMARY KEY,
    donor_id      VARCHAR(20)  NOT NULL,
    donor_name    VARCHAR(100) NOT NULL,
    blood_group   VARCHAR(5)   NOT NULL,
    units_donated INT          NOT NULL,
    donation_date VARCHAR(30)  NOT NULL,
    hospital_name VARCHAR(120) NOT NULL,
    remarks       VARCHAR(200),
    request_id    VARCHAR(20)  NULL,
    CONSTRAINT chk_donation_units CHECK (units_donated BETWEEN 1 AND 2),
    CONSTRAINT fk_donations_donor
        FOREIGN KEY (donor_id) REFERENCES donors (donor_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_donations_request
        FOREIGN KEY (request_id) REFERENCES blood_requests (request_id)
        ON DELETE SET NULL
);

CREATE INDEX idx_donors_blood_city ON donors (blood_group, city);
CREATE INDEX idx_requests_status_urgency ON blood_requests (status, urgency_level);
CREATE INDEX idx_donations_donor_id ON donation_records (donor_id);
