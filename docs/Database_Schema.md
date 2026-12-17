# Database Schema & Persistence Reference

The relational schema for **Online Mode** is defined in [database/schema.sql](../database/schema.sql) for MySQL (`blood_donor_db`).

---

## 1. Tables Summary

| Table Name | Primary Key | Foreign Keys | Key Constraints |
| :--- | :--- | :--- | :--- |
| `hospitals` | `hospital_id` (`VARCHAR(20)`) | None | `NOT NULL` on name, city, contact |
| `patients` | `patient_id` (`VARCHAR(20)`) | `hospital_id` -> `hospitals(hospital_id)` (`ON DELETE SET NULL`) | `age BETWEEN 1 AND 120`, valid 8 blood groups |
| `donors` | `donor_id` (`VARCHAR(20)`) | None | `UNIQUE (phone_number)`, `age BETWEEN 18 AND 65`, `weight_kg >= 50.0`, valid 8 blood groups |
| `blood_requests` | `request_id` (`VARCHAR(20)`) | `patient_id` -> `patients(patient_id)`, `hospital_id` -> `hospitals(hospital_id)` | `units_required BETWEEN 1 AND 10`, urgency (`NORMAL`, `HIGH`, `CRITICAL`), status (`PENDING`, `FULFILLED`, `CANCELLED`) |
| `donation_records` | `record_id` (`VARCHAR(20)`) | `donor_id` -> `donors(donor_id)` (`ON DELETE CASCADE`), `request_id` -> `blood_requests(request_id)` (`ON DELETE SET NULL`) | `units_donated BETWEEN 1 AND 2` |

---

## 2. Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    HOSPITALS ||--o{ PATIENTS : admits
    HOSPITALS ||--o{ BLOOD_REQUESTS : initiates
    PATIENTS ||--o{ BLOOD_REQUESTS : requires
    DONORS ||--o{ DONATION_RECORDS : makes
    BLOOD_REQUESTS ||--o| DONATION_RECORDS : fulfilled_by

    HOSPITALS {
        varchar hospital_id PK
        varchar hospital_name
        varchar city
        varchar contact_number
        boolean emergency_ward_available
    }

    PATIENTS {
        varchar patient_id PK
        varchar name
        int age
        varchar gender
        varchar phone_number
        varchar email
        varchar city
        varchar required_blood_group
        varchar medical_reason
        varchar hospital_id FK
    }

    DONORS {
        varchar donor_id PK
        varchar name
        int age
        varchar gender
        varchar blood_group
        double weight_kg
        varchar phone_number UK
        varchar email
        varchar emergency_contact
        varchar street
        varchar city
        varchar state
        varchar pincode
        boolean available
        varchar availability_note
        int donation_count
        varchar last_donation_date
    }

    BLOOD_REQUESTS {
        varchar request_id PK
        varchar patient_id FK
        varchar hospital_id FK
        varchar required_blood_group
        int units_required
        varchar urgency_level
        varchar status
        varchar request_date
    }

    DONATION_RECORDS {
        varchar record_id PK
        varchar donor_id FK
        varchar donor_name
        varchar blood_group
        int units_donated
        varchar donation_date
        varchar hospital_name
        varchar remarks
        varchar request_id FK
    }
```

---

## 3. Atomic JDBC Transaction Boundary

When `DonationService.recordDonation(...)` is executed in Online Mode, `DonationDAO.recordDonationTransaction(...)` runs inside a single JDBC transaction (`con.setAutoCommit(false)`):
1. `INSERT INTO donation_records (...)`
2. `UPDATE donors SET donation_count = ?, last_donation_date = ? WHERE donor_id = ?`
3. If `optionalRequestId` is provided: `UPDATE blood_requests SET status = 'FULFILLED' WHERE request_id = ? AND status = 'PENDING'`
4. `con.commit()` on full success, or `con.rollback()` if any step fails or returns `executeUpdate() != 1`.
