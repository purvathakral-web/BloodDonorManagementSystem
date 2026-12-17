# Class Relationship & Architecture Diagrams

This document illustrates the package architecture, domain model class relationships, service-to-collection wiring, and custom exception hierarchy of the **Blood Donor Management System** using Mermaid diagrams.

---

## 1. Layered Package Architecture

```mermaid
flowchart TD
    subgraph MainLayer["Entry Point (main)"]
        APP["BloodDonorApplication"]
    end

    subgraph MenuLayer["Presentation Layer (menu)"]
        MM["MainMenu"]
        DM["DonorMenu"]
        BRM["BloodRequestMenu"]
        RM["ReportMenu"]
    end

    subgraph ServiceLayer["Business Logic Layer (service)"]
        DRS["DonorRegistrationService"]
        DSS["DonorSearchService"]
        DUS["DonorUpdateService"]
        DDS["DonorDeletionService"]
        DAS["DonorAvailabilityService"]
        BGS["BloodGroupService"]
        BRS["BloodRequestService"]
        BMS["BloodMatchingService"]
        DS["DonationService"]
        RS["ReportService"]
    end

    subgraph CollectionLayer["In-Memory Data Layer (collection)"]
        DLM["DonorListManager (ArrayList, HashSet, TreeSet)"]
        DMM["DonorMapManager (HashMap, LinkedHashMap, TreeMap)"]
        BGSM["BloodGroupSetManager (LinkedHashSet)"]
        RLM["RequestListManager (LinkedList)"]
        DHM["DonorHistoryManager (ArrayList, HashMap)"]
    end

    subgraph SupportLayer["Core Domain, Interfaces, Utilities & Exceptions"]
        MOD["model (12 Classes)"]
        INT["interfaces (4 Interfaces)"]
        UTL["utility (7 Classes)"]
        EXC["exception (5 Custom Exceptions)"]
    end

    APP --> MM
    MM --> DM
    MM --> BRM
    MM --> RM

    DM --> DRS & DSS & DUS & DDS & DAS
    BRM --> BRS & BMS & DS
    RM --> RS & BGS & DS

    DRS & DDS --> DLM & DMM & BGSM
    DSS & DUS & DAS --> DLM & DMM
    BGS --> BGSM & DMM
    BRS --> RLM
    BMS --> DLM & BRS
    DS --> DMM & DHM & BRS
    RS --> DLM & DMM & BGSM & RLM & DHM & DAS

    ServiceLayer --> MOD
    ServiceLayer --> UTL
    ServiceLayer --> EXC
    ServiceLayer --> INT
```

---

## 2. Domain Model Class Diagram (`model` & `interfaces`)

```mermaid
classDiagram
    class Displayable {
        <<interface>>
        +getDisplaySummary() String
        +displayDetails() void
    }

    class Person {
        <<abstract>>
        -String id
        -String name
        -int age
        -String gender
        -DonorContact contact
        -DonorAddress address
        -static int totalPersonsCreated
        +static String SYSTEM_ORGANIZATION
        +getRole()* String
        +getDisplaySummary() String
        +displayDetails() void
    }

    class Donor {
        -String bloodGroup
        -Double weightKg
        -Boolean available
        -String availabilityNote
        -Integer donationCount
        -DonorEligibility eligibility
        -DonorHistory history
        +getRole() String
        +updateAvailability(boolean status) void
        +updateAvailability(boolean status, String note) void
        +recordDonation(DonationRecord record) void
        +refreshEligibility() void
    }

    class Patient {
        -String requiredBloodGroup
        -String medicalReason
        -Hospital hospital
        +getRole() String
        +getDisplaySummary() String
    }

    class DonorAddress {
        -String street
        -String city
        -String state
        -String pincode
        +getFormattedAddress() String
    }

    class DonorContact {
        -String phoneNumber
        -String email
        -String emergencyContact
        +getMaskedPhoneNumber() String
    }

    class DonorEligibility {
        -Boolean eligible
        -String reason
        +evaluate(Integer age, Double weightKg, Boolean available) boolean
    }

    class DonorHistory {
        -ArrayList~DonationRecord~ records
        -String lastDonationDate
        +addRecord(DonationRecord record) void
        +getTotalUnitsDonated() int
    }

    class DonationRecord {
        -String recordId
        -String donorId
        -String bloodGroup
        -Integer unitsDonated
        -String donationDate
        -String hospitalName
        +getDisplaySummary() String
    }

    class Hospital {
        -String hospitalId
        -String hospitalName
        -String city
        -String contactNumber
        -boolean emergencyWardAvailable
        +getDisplaySummary() String
    }

    class BloodRequest {
        -String requestId
        -Patient patient
        -Hospital hospital
        -String requiredBloodGroup
        -Integer unitsRequired
        -String urgencyLevel
        -String status
        +isUrgent() boolean
    }

    class DonorProfile {
        -Donor donor
        +buildProfileCard() String
    }

    class BloodGroupManager {
        +static String[] SUPPORTED_BLOOD_GROUPS
        -static String[][] COMPATIBILITY_TABLE
        +static isValidBloodGroup(String group) boolean
        +static canDonateTo(String donor, String recipient) boolean
    }

    Displayable <|.. Person
    Displayable <|.. Hospital
    Displayable <|.. BloodRequest
    Displayable <|.. DonationRecord

    Person <|-- Donor
    Person <|-- Patient

    Person *-- DonorAddress : composition
    Person *-- DonorContact : composition
    Donor *-- DonorEligibility : composition
    Donor *-- DonorHistory : composition
    DonorHistory o-- DonationRecord : aggregates
    DonorProfile o-- Donor : formats
    Patient --> Hospital : admitted at
    BloodRequest --> Patient : for
    BloodRequest --> Hospital : requested by
    Donor ..> BloodGroupManager : validated via
```

---

## 3. Service, Validator & Interface Relationships

```mermaid
classDiagram
    class Searchable {
        <<interface>>
        +searchById(String donorId) Donor
        +searchByName(String keyword) ArrayList~Donor~
        +searchByBloodGroup(String group) ArrayList~Donor~
        +searchByCity(String city) ArrayList~Donor~
    }

    class Reportable {
        <<interface>>
        +generateSummaryReport() String
        +generateBloodGroupReport() String
        +generateAvailabilityMatrixReport() String
    }

    class Validatable {
        <<interface>>
        +validate(String input) boolean
        +getValidationRule() String
    }

    class DonorSearchService
    class ReportService
    class InputValidator
    class PhoneValidator
    class AgeValidator
    class BloodGroupValidator

    Searchable <|.. DonorSearchService
    Reportable <|.. ReportService
    Validatable <|.. InputValidator
    Validatable <|.. PhoneValidator
    Validatable <|.. AgeValidator
    Validatable <|.. BloodGroupValidator
```

---

## 4. Custom Exception Hierarchy (`exception`)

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

    T --> E
    T --> RE
    E --> DNF
    E --> DD
    E --> IBG
    E --> BRNF
    RE --> IDD
```
