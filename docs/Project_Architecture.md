# Project Architecture Guide

The **Blood Donor Management System** follows a clean **6-Layer Architecture** separating user interaction, business rules, concurrency coordination, data access, domain models, and storage.

---

## 1. Layered Architecture Overview

```mermaid
flowchart TD
    subgraph Presentation["1. Presentation Layer (main & menu)"]
        APP["BloodDonorApplication"]
        MM["MainMenu (Options 0-18 + Mode Banner)"]
        DM["DonorMenu"]
        BRM["BloodRequestMenu"]
        RM["ReportMenu"]
        AFM["AdvancedFeaturesMenu"]
        APP --> MM
        MM --> DM & BRM & RM & AFM
    end

    subgraph Service["2. Business Logic Layer (service)"]
        PS["PersistenceService (Dual-Mode Coordinator)"]
        DRS["DonorRegistrationService"]
        DSS["DonorSearchService"]
        DUS["DonorUpdateService"]
        DDS["DonorDeletionService"]
        DAS["DonorAvailabilityService"]
        BGS["BloodGroupService"]
        HPS["HospitalPatientService"]
        BRS["BloodRequestService"]
        BMS["BloodMatchingService"]
        DS["DonationService"]
        RS["ReportService (Stream API & Lambdas)"]
    end

    subgraph Concurrency["3. Concurrency Layer (thread)"]
        CDD["ConcurrentDonationDemo"]
        ITCD["InterThreadCommunicationDemo"]
    end

    subgraph DataAccess["4. Persistence & Collection Layer (dao & collection)"]
        COL["Collection Managers (DonorListManager, DonorMapManager, BloodGroupSetManager, RequestListManager, DonorHistoryManager, HospitalPatientManager)"]
        DAO["JDBC DAOs (DBConnection, DonorDAO, PatientDAO, HospitalDAO, BloodRequestDAO, DonationDAO)"]
        FH["BloodDonorFileHandler (CSV, TXT, Binary DAT, Serialized SER)"]
    end

    subgraph Core["5. Domain, Interfaces, Utilities & Exceptions"]
        MOD["model (Person, Donor, Patient, Hospital, BloodRequest, DonationRecord, Comparators, BloodGroupManager)"]
        INT["interfaces (Displayable, Searchable, Validatable, Reportable)"]
        UTL["utility (ConsoleInput, Validators, IDGenerator, DisplayFormatter, DataUtils)"]
        EXC["exception (5 Checked + 2 Unchecked Exceptions)"]
    end

    subgraph Storage["6. Physical Storage Layer"]
        MYSQL[("MySQL: blood_donor_db")]
        FILES[("Local Files: exports/*.csv, *.txt, *.dat, *.ser")]
    end

    DM --> DRS & DSS & DUS & DDS & DAS
    BRM --> HPS & BRS & BMS & DS
    RM --> RS & BGS & DS
    AFM --> PS & DSS & BRS & HPS & CDD & ITCD
    PS --> DRS & DUS & DDS & DAS & HPS & BRS & DS & RS
    PS --> DAO & COL & FH
    Service --> COL & DAO & Core
    DAO --> MYSQL
    FH --> FILES
```

---

## 2. Package Responsibilities (10 Packages)

| Package | Responsibility | Key Classes |
| :--- | :--- | :--- |
| `main` | Application bootstrap & dependency wiring | `BloodDonorApplication` |
| `menu` | Defensive console UI menus & exception presentation | `MainMenu`, `DonorMenu`, `BloodRequestMenu`, `ReportMenu`, `AdvancedFeaturesMenu` |
| `service` | Business rules, validation coordination, Stream analytics, dual persistence | `PersistenceService`, `DonorRegistrationService`, `DonorSearchService`, `DonorUpdateService`, `DonorDeletionService`, `DonorAvailabilityService`, `BloodGroupService`, `HospitalPatientService`, `BloodRequestService`, `BloodMatchingService`, `DonationService`, `ReportService` |
| `dao` | MySQL JDBC connectivity, CRUD `PreparedStatement` queries, atomic transactions | `DBConnection`, `DonorDAO`, `PatientDAO`, `HospitalDAO`, `BloodRequestDAO`, `DonationDAO` |
| `collection` | In-memory Java Collections management (`List`, `Set`, `Map`, `Queue`, `Deque`) | `DonorListManager`, `DonorMapManager`, `BloodGroupSetManager`, `RequestListManager`, `DonorHistoryManager`, `HospitalPatientManager` |
| `model` | Serializable OOP domain entities, eligibility rules, compatibility matrix, comparators | `Person`, `Donor`, `Patient`, `Hospital`, `BloodRequest`, `DonationRecord`, `DonorAddress`, `DonorContact`, `DonorEligibility`, `DonorHistory`, `BloodGroupManager`, `DonorProfile`, `DonorDonationCountComparator`, `BloodRequestPriorityComparator` |
| `thread` | Multithreading race condition prevention and `wait()`/`notifyAll()` coordination | `ConcurrentDonationDemo`, `InterThreadCommunicationDemo` |
| `utility` | Input reading, regex/domain validation, ID generation, Generics, File I/O | `ConsoleInput`, `InputValidator`, `PhoneValidator`, `AgeValidator`, `BloodGroupValidator`, `IDGenerator`, `DisplayFormatter`, `DataUtils`, `BloodDonorFileHandler` |
| `exception` | Custom checked (`Exception`) and unchecked (`RuntimeException`) exceptions | `DonorNotFoundException`, `DuplicateDonorException`, `InvalidBloodGroupException`, `BloodRequestNotFoundException`, `InvalidDonorDetailsException`, `DataAccessException` |
| `interfaces` | Behavioral contracts enabling polymorphism and loose coupling | `Displayable`, `Searchable`, `Validatable`, `Reportable` |

---

## 3. Module Integration Rules

1. **Presentation never runs SQL or mutates collections directly**: All menu handlers delegate to `service` classes and catch domain/persistence exceptions cleanly.
2. **DB-first mutation in Online Mode**: `DonorRegistrationService`, `DonorUpdateService`, `DonorDeletionService`, `DonorAvailabilityService`, `HospitalPatientService`, `BloodRequestService`, and `DonationService` persist to MySQL before (or with rollback on) updating in-memory collections, preventing memory/DB divergence if SQL fails.
3. **Collection synchronization**: `DonorRegistrationService` and `DonorDeletionService` keep `DonorListManager` (`ArrayList`, `HashSet`, `TreeSet`), `DonorMapManager` (`HashMap`, `LinkedHashMap`, `TreeMap`), and `BloodGroupSetManager` (`LinkedHashSet`) synchronized on every insert/update/delete.
4. **Thread safety**: `Donor.recordDonation()`, `Donor.updateAvailability()`, `IDGenerator.next*Id()`, `DonationService.recordDonation()`, and `DonorAvailabilityService.setAvailability()` are `synchronized`.
