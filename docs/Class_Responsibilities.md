# Class Responsibilities Reference Guide

This document describes every class and interface in the upgraded **Blood Donor Management System** (65 files in `src/`, 6 files in `test/`).

---

## 1. `interfaces` Package (4 Interfaces)

| Interface | Responsibility |
| :--- | :--- |
| `Displayable` | Contract (`getDisplaySummary()`, `displayDetails()`) for domain entities (`Person`, `Hospital`, `BloodRequest`, `DonationRecord`). |
| `Searchable` | Search contract (`searchById`, `searchByName`, `searchByBloodGroup`, `searchByCity`) implemented by `DonorSearchService`. |
| `Validatable` | Validation contract (`validate`, `getValidationRule`) implemented by all 4 validator classes. |
| `Reportable` | Reporting contract (`generateSummaryReport`, `generateBloodGroupReport`, `generateAvailabilityMatrixReport`) implemented by `ReportService`. |

---

## 2. `model` Package (14 Classes: 1 Abstract + 13 Concrete)

| Class | Responsibility |
| :--- | :--- |
| `Person` (abstract) | Serializable base class for `Donor` and `Patient` holding common fields, static `totalPersonsCreated`, static block, and abstract `getRole()`. |
| `Donor` | Serializable, `Comparable<Donor>` blood donor entity with `bloodGroup`, `weightKg`, `available`, `donationCount`, `DonorEligibility`, `DonorHistory`, and `synchronized` mutation methods. |
| `Patient` | Serializable `Person` subclass representing a hospital patient with `requiredBloodGroup`, `medicalReason`, and `Hospital` association. |
| `Hospital` | Serializable medical center entity implementing `Displayable`. |
| `DonorAddress` | Serializable postal address value object (`street`, `city`, `state`, `pincode`) using `StringBuilder`. |
| `DonorContact` | Serializable contact value object with `getMaskedPhoneNumber()` for privacy-safe reports. |
| `DonorEligibility` | Evaluates age (18-65), weight (>= 50.0 kg), and availability using Wrapper Classes. |
| `DonorHistory` | Composed inside `Donor`; maintains deduplicated `ArrayList<DonationRecord>` and last donation date. |
| `DonationRecord` | Serializable record of a blood donation, including optional `requestId`. |
| `BloodRequest` | Serializable hospital blood request with validated status transitions (`PENDING`, `FULFILLED`, `CANCELLED`). |
| `BloodGroupManager` | Holds 1D `SUPPORTED_BLOOD_GROUPS` and 2D `COMPATIBILITY_TABLE` for normalization and medical compatibility checks. |
| `DonorProfile` | Formats a bordered console donor card aggregating `Donor`, `DonorEligibility`, and `DonorHistory`. |
| `DonorDonationCountComparator` | `Comparator<Donor>` sorting top donors by `donationCount` descending, then ID ascending. |
| `BloodRequestPriorityComparator` | `Comparator<BloodRequest>` sorting requests by `CRITICAL > HIGH > NORMAL`, `PENDING` first, then ID. |

---

## 3. `exception` Package (6 Custom Exceptions)

| Exception | Type | Responsibility |
| :--- | :--- | :--- |
| `DonorNotFoundException` | Checked | Thrown when a Donor ID is not found. |
| `DuplicateDonorException` | Checked | Thrown on duplicate Donor ID or duplicate 10-digit phone number. |
| `InvalidBloodGroupException` | Checked | Thrown when a blood group is outside the 8 supported types. |
| `BloodRequestNotFoundException` | Checked | Thrown when a BloodRequest ID is not found. |
| `InvalidDonorDetailsException` | Unchecked | Thrown on domain/input rule violations (age, weight, phone, invalid units, repeated request fulfillment). |
| `DataAccessException` | Unchecked | Wraps `SQLException` failures in JDBC DAOs without swallowing database errors. |

---

## 4. `collection` Package (6 Collection Managers)

| Class | Collections Used | Responsibility |
| :--- | :--- | :--- |
| `DonorListManager` | `ArrayList`, `HashSet`, `TreeSet` | Sequential donor list, O(1) duplicate ID/phone detection, sorted Donor IDs. |
| `DonorMapManager` | `HashMap`, `LinkedHashMap`, `TreeMap` | O(1) ID lookup, registration order tracking, sorted blood-group counts. |
| `BloodGroupSetManager` | `LinkedHashSet` | Maintains 8 supported blood groups and currently active groups. |
| `RequestListManager` | `LinkedList`, `PriorityQueue`, `ArrayDeque` | Urgent-front/normal-back request list, urgency `PriorityQueue`, and `Deque` ends view. |
| `DonorHistoryManager` | `ArrayList`, `HashMap` | System-wide donation records and per-donor record index. |
| `HospitalPatientManager` | `ArrayList`, `HashMap`, `LinkedHashMap` | Stores registered `Hospital` and `Patient` entities. |

---

## 5. `dao` Package (6 JDBC Classes)

| Class | Responsibility |
| :--- | :--- |
| `DBConnection` | Loads MySQL driver and external config (`config/database.properties` or `BDMS_DB_*` env vars); probes connectivity for dual-mode fallback. |
| `HospitalDAO` | `PreparedStatement` CRUD operations for `hospitals`. |
| `PatientDAO` | `PreparedStatement` CRUD + `LEFT JOIN hospitals` mapping for `patients`. |
| `DonorDAO` | `PreparedStatement` CRUD and availability updates for `donors`. |
| `BloodRequestDAO` | `PreparedStatement` CRUD + multi-table joins and status updates for `blood_requests`. |
| `DonationDAO` | Donation queries + atomic multi-table `recordDonationTransaction()` using `setAutoCommit(false)`, `commit()`, `rollback()`. |

---

## 6. `thread` Package (2 Concurrency Classes)

| Class | Responsibility |
| :--- | :--- |
| `ConcurrentDonationDemo` | Demonstrates `Thread`, `Runnable`, `sleep()`, `join()`, thread states, and `synchronized` mutual exclusion preventing concurrent double-donation. |
| `InterThreadCommunicationDemo` | Demonstrates guarded `while`-loop `wait()`, `notifyAll()`, thread priorities, and a `Daemon` watchdog thread coordinating emergency request fulfillment. |

---

## 7. `utility` Package (9 Utility Classes)

| Class | Responsibility |
| :--- | :--- |
| `ConsoleInput` | Defensive `Scanner` wrapper preventing crashes on invalid numeric/menu inputs. |
| `InputValidator` | `Validatable` implementation for non-empty text, alphabetic names, email format, and String immutability. |
| `PhoneValidator` | `Validatable` implementation for 10-digit Indian mobile numbers (6-9 start). |
| `AgeValidator` | `Validatable` implementation for age (18-65) and weight (>= 50.0 kg). |
| `BloodGroupValidator` | `Validatable` implementation normalizing and validating the 8 blood groups. |
| `IDGenerator` | Synchronized static ID factory (`DNR-`, `PAT-`, `HSP-`, `REQ-`, `DON-`) with counter syncing on DB/backup load. |
| `DisplayFormatter` | Console banners (`StringBuffer`), subheaders (`StringBuilder`), and tabular donor formatting. |
| `DataUtils` | Generic `<T>` collection printer, `<T extends Person>` city filter, and `? extends Person` wildcard average/count helpers. |
| `BloodDonorFileHandler` | CSV export/import (`BufferedReader`/`BufferedWriter`), privacy-safe text reports, binary `.dat` (`DataOutputStream`/`DataInputStream`), and object serialization `.ser` (`ObjectOutputStream`/`ObjectInputStream`). |

---

## 8. `service` Package (12 Service Classes)

| Class | Responsibility |
| :--- | :--- |
| `PersistenceService` | Dual-persistence boot coordinator (Online MySQL vs Offline Collections+Files) and backup/restore orchestrator. |
| `DonorRegistrationService` | Thread-safe donor validation, duplicate checking, DAO + collection persistence. |
| `DonorSearchService` | `Searchable` implementation + overloaded `searchDonor` methods. |
| `DonorUpdateService` | Validated donor updates synchronized across collections and MySQL. |
| `DonorDeletionService` | Coordinated donor removal across collections and MySQL. |
| `DonorAvailabilityService` | Thread-safe availability updates and 2D `int[8][3]` availability matrix builder. |
| `BloodGroupService` | Blood group counts and 2D compatibility chart formatting. |
| `HospitalPatientService` | Explicit hospital & patient registration, lookup, and persistence. |
| `BloodRequestService` | Blood request creation, validation, `PriorityQueue` prioritization, and status transition enforcement. |
| `BloodMatchingService` | Matches requests/groups to eligible, available, compatible donors. |
| `DonationService` | Synchronized donation recording, compatibility/status checks, atomic DAO transaction, `ListIterator` reverse history, `StringBuffer` audit log. |
| `ReportService` | `Reportable` summaries + Stream API & Lambda analytics (`filter`, `map`, `mapToInt`, `sorted`, `distinct`, `limit`, `skip`, `count`, `sum`, `collect`). |

---

## 9. `menu` & `main` Packages (6 UI/Entry Classes)

| Class | Responsibility |
| :--- | :--- |
| `BloodDonorApplication` | Wires collections, services, dual persistence, and menus (`main`). |
| `MainMenu` | Top-level 0-18 menu loop displaying active persistence mode and closing resources cleanly. |
| `DonorMenu` | Donor registration, sorted views, search, update, delete, eligibility/availability menus. |
| `BloodRequestMenu` | Patient/hospital management, request creation/prioritization/status update, matching, donation recording & history. |
| `ReportMenu` | Summary, TreeMap, 2D matrices, audit log, Stream API analytics, pagination, collection inspection, polymorphic directory. |
| `AdvancedFeaturesMenu` | Backup/restore submenu (CSV/TXT/DAT/SER), persistence status, concurrency demos, generics & advanced collections demos. |
