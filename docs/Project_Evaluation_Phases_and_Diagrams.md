# Project Evaluation Phases (CE-1 to CE-4) & Architecture Diagrams

This document traces the progressive evolution of the **Blood Donor Management System** through Phases 1–4 and provides all **13 Mermaid UML, architecture, sequence, ER, and workflow diagrams** aligned strictly with the implemented codebase and the **25-Mark CE-4 Evaluation Rubric**.

---

## 1. Progressive Development Overview (Phases 1 to 4)

| Phase | Core Focus | Implemented Capabilities in Blood Donor Management System |
| :--- | :--- | :--- |
| **Phase 1 (Design & OOP Core)** | Domain Modeling, OOP, Strings, Exceptions | `Person` abstract class, `Donor`, `Patient`, `Hospital`, `BloodRequest`, `DonationRecord`, `DonorEligibility`, `BloodGroupManager` (1D/2D arrays), `Displayable`/`Searchable`/`Validatable`/`Reportable` interfaces, 5 custom exceptions, defensive `ConsoleInput`. |
| **Phase 2 (Collections & Core Workflows)** | Java Collections Framework | `ArrayList`, `HashSet`, `TreeSet` (`DonorListManager`), `HashMap`, `LinkedHashMap`, `TreeMap` (`DonorMapManager`), `LinkedHashSet` (`BloodGroupSetManager`), `LinkedList` (`RequestListManager`), `DonorHistoryManager`. |
| **Phase 3 (Integration & Advanced Java)** | JDBC, Dual Persistence, Concurrency, Streams, File I/O, Generics | `dao.*` (6 classes + MySQL `schema.sql` + atomic `commit`/`rollback`), `PersistenceService` (Online/Offline fallback), `thread.*` (`ConcurrentDonationDemo`, `InterThreadCommunicationDemo`), `ReportService` Stream API pipelines, `BloodDonorFileHandler` (CSV/TXT/DAT/SER), `DataUtils` (Generics & `? extends Person`), `Comparable`/`Comparator`/`PriorityQueue`/`ListIterator`. |
| **Phase 4 (Final Integrated Delivery)** | End-to-End Menu, Consistency, Testing, Docs | Integrated 0–18 `MainMenu`, explicit Hospital/Patient menus, request status lifecycle enforcement, 16 JUnit 5 tests (`test/`), complete docs & GitHub readiness. |

---

## 2. Diagram 1: Use Case Diagram

```mermaid
flowchart TD
    Staff["Blood Bank Staff / Coordinator"]
    DonorActor["Blood Donor"]
    HospitalActor["Hospital / Patient Coordinator"]
    Watchdog["Daemon Watchdog Thread"]

    subgraph BDMS["Blood Donor Management System"]
        UC1(["Register / Update / Delete Donor"])
        UC2(["Search Donor (ID / Name / Group / City)"])
        UC3(["Check Eligibility & Toggle Availability"])
        UC4(["Register Patient & Hospital"])
        UC5(["Create & Prioritize Blood Request"])
        UC6(["Find Medically Compatible Donors"])
        UC7(["Record Donation & Fulfill Request Atomically"])
        UC8(["View Donation History (Forward & Reverse)"])
        UC9(["Run Stream API Analytics & Reports"])
        UC10(["Export CSV / TXT / DAT / SER & Restore Backup"])
        UC11(["Run Concurrency & wait/notifyAll Demos"])
    end

    Staff --> UC1 & UC2 & UC3 & UC6 & UC7 & UC8 & UC9 & UC10 & UC11
    DonorActor --> UC1 & UC3 & UC8
    HospitalActor --> UC4 & UC5 & UC6
    Watchdog --> UC11
```

---

## 3. Diagram 2: Overall System Architecture

```mermaid
flowchart TD
    UI["Presentation Layer (main & menu): BloodDonorApplication, MainMenu, DonorMenu, BloodRequestMenu, ReportMenu, AdvancedFeaturesMenu"]
    SVC["Service Layer (service): PersistenceService, Donor*, BloodGroupService, HospitalPatientService, BloodRequestService, BloodMatchingService, DonationService, ReportService"]
    THR["Concurrency Layer (thread): ConcurrentDonationDemo, InterThreadCommunicationDemo"]
    COL["Collections Layer (collection): DonorListManager, DonorMapManager, BloodGroupSetManager, RequestListManager, DonorHistoryManager, HospitalPatientManager"]
    DAO["JDBC DAO Layer (dao): DBConnection, DonorDAO, PatientDAO, HospitalDAO, BloodRequestDAO, DonationDAO"]
    FILE["File Utility Layer (utility): BloodDonorFileHandler, DataUtils, Validators, IDGenerator"]
    DB[("MySQL Database: blood_donor_db (Online Mode)")]
    FS[("Local Backup Files: exports/*.csv, *.txt, *.dat, *.ser (Offline Mode)")]

    UI --> SVC
    UI --> THR
    SVC --> COL
    SVC --> DAO
    SVC --> FILE
    DAO --> DB
    FILE --> FS
```

---

## 4. Diagram 3: Domain Model Class Diagram

```mermaid
classDiagram
    class Displayable {
        <<interface>>
        +getDisplaySummary() String
        +displayDetails() void
    }
    class Serializable {
        <<interface>>
    }
    class Comparable~Donor~ {
        <<interface>>
        +compareTo(Donor other) int
    }

    class Person {
        <<abstract>>
        -String id
        -String name
        -int age
        -String gender
        -DonorContact contact
        -DonorAddress address
        +getRole()* String
    }

    class Donor {
        -String bloodGroup
        -Double weightKg
        -Boolean available
        -Integer donationCount
        -DonorEligibility eligibility
        -DonorHistory history
        +updateAvailability(boolean status) void
        +recordDonation(DonationRecord record) void
        +compareTo(Donor other) int
    }

    class Patient {
        -String requiredBloodGroup
        -String medicalReason
        -Hospital hospital
        +getRole() String
    }

    class Hospital {
        -String hospitalId
        -String hospitalName
        -String city
        -String contactNumber
        -boolean emergencyWardAvailable
    }

    class BloodRequest {
        -String requestId
        -Patient patient
        -Hospital hospital
        -String requiredBloodGroup
        -Integer unitsRequired
        -String urgencyLevel
        -String status
    }

    class DonationRecord {
        -String recordId
        -String donorId
        -String bloodGroup
        -Integer unitsDonated
        -String donationDate
        -String hospitalName
        -String requestId
    }

    Displayable <|.. Person
    Serializable <|.. Person
    Person <|-- Donor
    Person <|-- Patient
    Comparable~Donor~ <|.. Donor
    Displayable <|.. Hospital
    Displayable <|.. BloodRequest
    Displayable <|.. DonationRecord
    Patient --> Hospital
    BloodRequest --> Patient
    BloodRequest --> Hospital
    Donor *-- DonationRecord : via DonorHistory
```

---

## 5. Diagram 4: Sequence Diagram — Donor Registration

```mermaid
sequenceDiagram
    autonumber
    actor Staff as Coordinator
    participant Menu as DonorMenu
    participant Reg as DonorRegistrationService
    participant Val as Validators & IDGenerator
    participant List as DonorListManager
    participant Map as DonorMapManager
    participant DAO as DonorDAO

    Staff->>Menu: Enter donor details (name, age, weight, phone, bloodGroup, city)
    Menu->>Reg: registerDonor(...)
    Reg->>Val: validate name, age (18-65), weight (>=50), phone (10 digits), bloodGroup
    Reg->>List: containsPhoneNumber(phone)
    alt Phone already exists
        List-->>Reg: true
        Reg-->>Menu: throws DuplicateDonorException
    else Unique donor
        Reg->>Val: nextDonorId() -> DNR-1009
        alt Online Mode
            Reg->>DAO: saveDonor(donor)
            DAO-->>Reg: true (1 row inserted)
        end
        Reg->>List: addDonor(donor)
        Reg->>Map: putDonor(donor)
        Reg-->>Menu: returns Donor
        Menu-->>Staff: Displays DonorProfile card
    end
```

---

## 6. Diagram 5: Sequence Diagram — Atomic Blood Donation

```mermaid
sequenceDiagram
    autonumber
    actor Staff as Coordinator
    participant Menu as BloodRequestMenu
    participant DS as DonationService
    participant ReqSvc as BloodRequestService
    participant DAO as DonationDAO
    participant DB as MySQL Database

    Staff->>Menu: Record Donation (donorId, units, date, hospital, optionalRequestId)
    Menu->>DS: synchronized recordDonation(...)
    DS->>DS: Validate donor exists, units (1-2), eligibility
    opt optionalRequestId provided
        DS->>ReqSvc: getRequestById(requestId)
        DS->>DS: Verify status == PENDING & BloodGroupManager.canDonateTo(...)
    end
    alt Online Mode
        DS->>DAO: recordDonationTransaction(record, count, date, requestId)
        DAO->>DB: setAutoCommit(false)
        DAO->>DB: INSERT INTO donation_records (...)
        DAO->>DB: UPDATE donors SET donation_count, last_donation_date
        opt requestId present
            DAO->>DB: UPDATE blood_requests SET status = 'FULFILLED' WHERE status = 'PENDING'
        end
        alt All SQL succeed
            DAO->>DB: commit()
            DAO-->>DS: true
        else SQL failure
            DAO->>DB: rollback()
            DAO-->>DS: throws DataAccessException
        end
    end
    DS->>DS: Update DonorHistory, Request status, StringBuffer audit log
    DS-->>Menu: returns DonationRecord
    Menu-->>Staff: Displays confirmation
```

---

## 7. Diagram 6: Database ER Diagram

```mermaid
erDiagram
    HOSPITALS ||--o{ PATIENTS : admits
    HOSPITALS ||--o{ BLOOD_REQUESTS : creates
    PATIENTS ||--o{ BLOOD_REQUESTS : needs
    DONORS ||--o{ DONATION_RECORDS : completes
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
        varchar required_blood_group
        varchar hospital_id FK
    }
    DONORS {
        varchar donor_id PK
        varchar name
        int age
        varchar blood_group
        double weight_kg
        varchar phone_number UK
        boolean available
        int donation_count
    }
    BLOOD_REQUESTS {
        varchar request_id PK
        varchar patient_id FK
        varchar hospital_id FK
        varchar required_blood_group
        int units_required
        varchar urgency_level
        varchar status
    }
    DONATION_RECORDS {
        varchar record_id PK
        varchar donor_id FK
        varchar blood_group
        int units_donated
        varchar donation_date
        varchar request_id FK
    }
```

---

## 8. Diagram 7: Collections Framework Diagram

```mermaid
flowchart TD
    subgraph Collections["Java Collections Used Across collection/ Package"]
        AL["ArrayList~Donor~ (DonorListManager): Ordered donor storage"]
        HS["HashSet~String~ (DonorListManager): O(1) unique IDs & phones"]
        TS["TreeSet~String~ / TreeSet~Donor~: Auto-sorted IDs & donors"]
        HM["HashMap~String, Donor~ (DonorMapManager): O(1) lookup by ID"]
        LHM["LinkedHashMap~String, Donor~ (DonorMapManager): Registration order"]
        TM["TreeMap~String, Integer~ (DonorMapManager): Sorted blood-group counts"]
        LHS["LinkedHashSet~String~ (BloodGroupSetManager): 8 blood groups in fixed order"]
        LL["LinkedList~BloodRequest~ (RequestListManager): Urgent front / Normal back"]
        PQ["PriorityQueue~BloodRequest~ (RequestListManager): CRITICAL > HIGH > NORMAL"]
        DQ["ArrayDeque~BloodRequest~ (RequestListManager): Double-ended inspection"]
    end
```

---

## 9. Diagram 8: Exception Handling Hierarchy

```mermaid
flowchart TD
    T["java.lang.Throwable"]
    E["java.lang.Exception (Checked)"]
    RE["java.lang.RuntimeException (Unchecked)"]

    DNF["DonorNotFoundException"]
    DD["DuplicateDonorException"]
    IBG["InvalidBloodGroupException"]
    BRNF["BloodRequestNotFoundException"]
    IDD["InvalidDonorDetailsException"]
    DAE["DataAccessException"]

    T --> E & RE
    E --> DNF & DD & IBG & BRNF
    RE --> IDD & DAE
```

---

## 10. Diagram 9: Dual Persistence Architecture

```mermaid
flowchart LR
    App["BloodDonorApplication"] --> PS["PersistenceService.initialize()"]
    PS --> Probe{"DBConnection.isDatabaseAvailable()"}
    Probe -- "Yes (MySQL reachable)" --> Online["Online Mode: Load via DAOs -> Hydrate Collections"]
    Probe -- "No (MySQL absent/offline)" --> Offline["Offline Mode: Seed Sample Data -> In-Memory Collections"]

    Online --> DAOs["DonorDAO / PatientDAO / HospitalDAO / BloodRequestDAO / DonationDAO"]
    DAOs --> MySQL[("MySQL: blood_donor_db")]

    Offline --> Mem["In-Memory Collections"]
    Mem --> FH["BloodDonorFileHandler"]
    FH --> Exports["exports/*.csv, *.txt, *.dat, *.ser"]
```

---

## 11. Diagram 10: Inter-Thread Communication (`wait` / `notifyAll`)

```mermaid
sequenceDiagram
    autonumber
    participant ReqThread as Emergency-Request-Thread
    participant Monitor as BloodDispatchMonitor Lock
    participant DonorThread as Voluntary-Donor-Supply-Thread

    ReqThread->>Monitor: waitAndFulfillRequest("O-", 2)
    Note over ReqThread,Monitor: Guarded while-loop: availableUnits (0) < 2
    ReqThread->>Monitor: wait() (Releases lock, enters WAITING)
    DonorThread->>DonorThread: sleep(500ms) [Donor arrives]
    DonorThread->>Monitor: supplyCompatibleDonation("O-", 2)
    DonorThread->>Monitor: notifyAll() (Wakes waiting threads)
    ReqThread->>Monitor: Re-acquires lock & re-checks while-loop
    Note over ReqThread,Monitor: 2 >= 2 and O- can donate to O- -> Proceeds!
    ReqThread-->>ReqThread: Request FULFILLED (remaining units = 0)
```

---

## 12. Diagram 11: Stream API Pipeline (`ReportService`)

```mermaid
flowchart TD
    D["listManager.getAllDonors().stream()"] --> F1["filter(eligible & available)"]
    D --> S1["sorted(DonorDonationCountComparator) -> limit(3)"]
    D --> M1["map(city) -> distinct() -> sorted()"]
    D --> G1["collect(groupingBy(Donor::getBloodGroup, TreeMap::new, counting()))"]

    R["historyManager.getAllDonationRecords().stream()"] --> M2["mapToInt(DonationRecord::getUnitsDonated) -> sum()"]
    R --> G2["collect(groupingBy(DonationRecord::getHospitalName, summingInt(...)))"]
```

---

## 13. Diagram 12: Complete End-to-End Workflow

```mermaid
flowchart TD
    Start(["Start BloodDonorApplication"]) --> Init["PersistenceService.initialize()"]
    Init --> Menu["MainMenu (Options 0-18) + Active Mode Banner"]
    Menu --> DFlow["1-6: Donor CRUD, Search, Eligibility & Availability"]
    Menu --> HFlow["7-8: Patient & Hospital Registry"]
    Menu --> RFlow["9-14: Blood Request, PriorityQueue, Matching, Atomic Donation, History, Status"]
    Menu --> RepFlow["15: Summary, Matrices, Stream Analytics, Polymorphism"]
    Menu --> FileFlow["16-17: CSV/TXT/DAT/SER Export & Restore, Persistence Status"]
    Menu --> DemoFlow["18: ConcurrentDonationDemo, InterThreadCommunicationDemo, Generics"]
    DFlow & HFlow & RFlow & RepFlow & FileFlow & DemoFlow --> Menu
    Menu -- "0" --> Exit(["Close ConsoleInput & Exit"])
```

---

## 14. Diagram 13: Blood Request & Donation Status State Machine

```mermaid
stateDiagram-v2
    [*] --> PENDING : BloodRequest created (NORMAL/HIGH/CRITICAL)
    PENDING --> FULFILLED : Compatible eligible donation recorded OR status updated
    PENDING --> CANCELLED : Coordinator cancels request
    CANCELLED --> PENDING : Reopened by coordinator
    FULFILLED --> [*] : Terminal state (repeated fulfillment blocked)
```

---

## 15. CE-4 Evaluation Rubric (25 Marks)

- **Part A: Final Project Implementation (15 Marks)**
  1. Functional Completeness & Integration — **7 Marks**
  2. Reliability, Testing & Code Quality — **4 Marks**
  3. GitHub Repository, Documentation & Technical Readiness — **4 Marks**
- **Part B: Project Demonstration / Viva (10 Marks)**
  1. Project Demonstration & Explanation — **4 Marks**
  2. Technical Understanding & Design Decisions — **4 Marks**
  3. Communication & Individual Understanding — **2 Marks**
