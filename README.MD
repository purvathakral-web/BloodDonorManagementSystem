# Blood Donor Management System (CE-4 Upgraded Java Console Application)

A modular, dual-persistence, console-based **Blood Donor Management System** built in Core Java and JDBC, adhering strictly to the **CE-4 (25-Mark) Java Project Rubric**. It preserves the complete domain-driven blood bank OOP & Collections foundation while integrating MySQL JDBC persistence, atomic transactions, multithreading, Java 8 Stream API analytics, Generics, File I/O & Object Serialization, and JUnit 5 tests.

---

## Project Introduction, Problem Statement & Objectives

- **Problem Statement**: Hospitals and blood banks need a reliable way to register donors, validate medical eligibility (age 18-65, weight >= 50 kg), match compatible blood groups across all 8 ABO/Rh types, prioritize urgent blood requests, and maintain accurate donation histories without risking duplicate donations, partial database updates, or crashes when a database server is offline.
- **Objectives**:
  1. Model real-world blood donation workflows (`Person`, `Donor`, `Patient`, `Hospital`, `BloodRequest`, `DonationRecord`) using clean OOP and layered architecture.
  2. Support **Dual Persistence**: MySQL JDBC (**Online Mode**) with seamless fallback to In-Memory Java Collections and File Backup (**Offline Mode**).
  3. Guarantee thread safety (`synchronized`, `wait()` / `notifyAll()`), data consistency (atomic JDBC `commit()` / `rollback()`), and privacy-safe report exports.
- **Scope**: Console-based single-branch blood donor & hospital request management covering donor lifecycle, patient/hospital registry, blood request prioritization, compatibility matching, donation recording, Stream API reporting, file export/backup/restore, and concurrency demonstrations.

---

## Key Features & Technology Stack

- **Language & Runtime**: Java (compiled with JDK 26, `pom.xml` targets Java 21 LTS release)
- **Database & Driver**: MySQL 8.x + `mysql-connector-j-9.7.0.jar` (`lib/mysql-connector-j-9.7.0.jar`)
- **Testing**: JUnit 5 (`junit-jupiter 5.11.0`) — 16 automated tests across 5 test classes
- **Packages (10)**: `main`, `menu`, `service`, `dao`, `collection`, `model`, `thread`, `utility`, `exception`, `interfaces`
- **Source Files**: 65 Java source files in `src/` + 6 test/runner files in `test/`

---

## Database Configuration (Optional Online Mode)

1. Ensure MySQL Server is running locally.
2. Execute [database/schema.sql](database/schema.sql) in MySQL to create `blood_donor_db` and its 5 tables (`hospitals`, `patients`, `donors`, `blood_requests`, `donation_records`).
3. Copy `config/database.properties.example` to `config/database.properties`:
   ```properties
   db.url=jdbc:mysql://localhost:3306/blood_donor_db
   db.user=root
   db.password=your_mysql_password
   ```
   *(Alternatively, set environment variables `BDMS_DB_URL`, `BDMS_DB_USER`, and `BDMS_DB_PASSWORD`.)*
4. Never commit `config/database.properties` to GitHub (excluded by `.gitignore`).

### Offline vs Online Execution

- **Online Mode**: When `config/database.properties` (or `BDMS_DB_*` env vars) is configured and MySQL is reachable, `PersistenceService` loads all records from MySQL (seeding sample data if the database is empty) and persists all creates, updates, deletions, and atomic donation transactions to MySQL.
- **Offline Mode**: If MySQL is not installed, stopped, or unconfigured, `DBConnection.isDatabaseAvailable()` returns `false` without crashing. The application runs in **Offline Mode** using In-Memory Collections and `BloodDonorFileHandler` file exports/backups.
- **Synchronization Note**: Offline file exports/backups do **not** automatically sync back to MySQL; use **Option 16 -> Restore Full System Backup** while in Online Mode to merge saved backups into MySQL.

---

## How to Compile, Run, and Test (Windows)

### Option 1: PowerShell (Recommended)

```powershell
cd BloodDonorManagementSystem
.\run.ps1
```

### Option 2: Command Prompt (`cmd`)

```cmd
cd BloodDonorManagementSystem
run.bat
```

### Option 3: Manual `javac` / `java`

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -cp "lib\mysql-connector-j-9.7.0.jar" -d out $sources
java -cp "out;lib\mysql-connector-j-9.7.0.jar" main.BloodDonorApplication
```

### Running JUnit 5 Tests

```powershell
.\run_tests.ps1
```
*(Or `mvn test` if Maven is installed.)*

---

## Sample End-to-End Workflow

1. Launch the app -> Banner shows active mode (`[OFFLINE: In-Memory Collections + File Storage]` or `[ONLINE: MySQL JDBC + Collections]`).
2. Press `2` -> View pre-loaded 8 donors (supports default, `Comparable` ID sort, or `Comparator` donation count sort).
3. Press `1` -> Register a new donor (validates age 18-65, weight >= 50 kg, 10-digit Indian phone, blood group, duplicate phone).
4. Press `9` -> Create a `CRITICAL` blood request; press `10 -> 2` to view `PriorityQueue` ordering (`CRITICAL > HIGH > NORMAL`).
5. Press `11 -> 1` -> Find eligible, available, medically compatible donors for the request.
6. Press `12` -> Record a donation fulfilling the `PENDING` request atomically; press `13 -> 1` to inspect reverse history via `ListIterator`.
7. Press `15 -> 6` -> Run the Stream API & Lambda Analytics report.
8. Press `16` -> Export CSVs, privacy-safe text report (`exports/donation_report.txt`), binary `.dat`, or full serialized `.ser` backup.
9. Press `18` -> Run live Multithreading (`ConcurrentDonationDemo`) and `wait()`/`notifyAll()` (`InterThreadCommunicationDemo`) demos.
10. Press `0` -> Exit cleanly.

---

## Documentation Index

- [Project Architecture](docs/Project_Architecture.md)
- [Evaluation Phases & Diagrams (13 Mermaid Diagrams)](docs/Project_Evaluation_Phases_and_Diagrams.md)
- [Syllabus Mapping](docs/Syllabus_Mapping.md)
- [Database Schema](docs/Database_Schema.md)
- [Class Responsibilities](docs/Class_Responsibilities.md)
- [Testing Report & Matrix](docs/Testing_Report.md)
- [Viva Questions & Answers](docs/Viva_Questions_and_Answers.md)
