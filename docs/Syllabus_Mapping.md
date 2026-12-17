# Complete Syllabus Topic-to-Code Mapping Guide

This guide maps every Java concept across **Unit 1 through Unit 6** (including Phase 3 & Phase 4 upgrades) to the exact classes and methods in the **Blood Donor Management System**.

---

## 1. Object-Oriented Programming (OOP)

| Concept | Exact Classes & Methods | Purpose in Project |
| :--- | :--- | :--- |
| **Abstraction & Abstract Class** | `model.Person` (`abstract String getRole()`) | Defines shared person attributes while forcing `Donor` and `Patient` to provide roles. |
| **Inheritance & `super`** | `Donor extends Person`, `Patient extends Person` | Reuses `id`, `name`, `age`, `gender`, `contact`, `address` via `super(...)` and `super.displayDetails()`. |
| **Encapsulation** | All `model.*` classes | Private fields with validating setters (e.g., `Donor.setWeightKg()` refreshes `DonorEligibility`; `BloodRequest.setStatus()` validates allowed states). |
| **Interfaces** | `Displayable`, `Searchable`, `Validatable`, `Reportable` | Loose contracts implemented by domain entities, `DonorSearchService`, validators, and `ReportService`. |
| **Compile-time Polymorphism (Overloading)** | `Donor.updateAvailability(boolean)` vs `updateAvailability(boolean, String)`; `DonorSearchService.searchDonor(String)` vs `searchDonor(String, String)`; `BloodMatchingService.findMatchingDonors(...)` | Multiple parameter forms for common operations. |
| **Runtime Polymorphism (Overriding)** | `Donor.getRole()`, `Patient.getRole()`, `getDisplaySummary()` exercised in `ReportService.generatePolymorphicPeopleDirectory()` | Dynamic dispatch over `ArrayList<Person>`. |
| **Composition & Association** | `Person` HAS-A `DonorContact`, `DonorAddress`; `Donor` HAS-A `DonorEligibility`, `DonorHistory`; `BloodRequest` links `Patient` & `Hospital` | Modular domain modeling. |
| **`static` & Static Block** | `Person.totalPersonsCreated`, `IDGenerator` counters, `DBConnection` static driver loader | Shared state and one-time class initialization. |

---

## 2. Arrays, Strings, Wrapper Classes & Exceptions

| Concept | Exact Classes & Methods | Purpose in Project |
| :--- | :--- | :--- |
| **1D & 2D Arrays** | `BloodGroupManager.SUPPORTED_BLOOD_GROUPS` (`String[]`), `COMPATIBILITY_TABLE` (`String[][]`), `DonorAvailabilityService.buildBloodGroupAvailabilityMatrix()` (`int[8][3]`) | Blood group lookup, compatibility chart, and availability counts matrix. |
| **String Immutability, Search & Formatting** | `InputValidator.sanitizeText()`, `DonorContact.getMaskedPhoneNumber()`, `DisplayFormatter`, `StringBuilder`, `StringBuffer` (`DonationService.donationAuditLog`) | Input cleaning, phone masking (`98XXXXXX10`), formatted tables, thread-safe audit log. |
| **Wrapper Classes** | `Donor` (`Double weightKg`, `Boolean available`, `Integer donationCount`), `ConsoleInput` (`Integer.parseInt`, `Double.parseDouble`) | Null-safe objects, parsing, and generic collection compatibility. |
| **Checked & Unchecked Exceptions** | Checked: `DonorNotFoundException`, `DuplicateDonorException`, `InvalidBloodGroupException`, `BloodRequestNotFoundException`. Unchecked: `InvalidDonorDetailsException`, `DataAccessException` | Clean error separation between recoverable user/domain errors and validation/SQL faults. |
| **Multi-catch & `finally`** | `DonorMenu`, `BloodRequestMenu`, `MainMenu.start()` (`input.close()` in `finally`) | Safe resource cleanup and concise error presentation. |

---

## 3. Java Collections Framework & Generics

| Concept | Exact Classes & Methods | Purpose in Project |
| :--- | :--- | :--- |
| **`ArrayList`** | `DonorListManager`, `DonorHistory`, `DonorHistoryManager`, `HospitalPatientManager` | Ordered donor, history, hospital, and patient lists. |
| **`LinkedList` & `Deque`** | `RequestListManager` (`addFirst` urgent, `addLast` normal, `getRequestDeque()`) | Urgency-prioritized blood request queue. |
| **`PriorityQueue`** | `RequestListManager.getPrioritizedQueue()` with `BloodRequestPriorityComparator` | Strict `CRITICAL > HIGH > NORMAL` request polling. |
| **`HashSet` & `LinkedHashSet`** | `DonorListManager` (`uniqueDonorIds`, `uniquePhoneNumbers`), `BloodGroupSetManager` | O(1) duplicate prevention and ordered active blood groups. |
| **`TreeSet` & `TreeMap`** | `DonorListManager.sortedDonorIds`, `AdvancedFeaturesMenu` (`TreeSet<Donor>`), `DonorMapManager.bloodGroupCountMap` | Automatically sorted IDs, donors, and blood-group counts. |
| **`HashMap` & `LinkedHashMap`** | `DonorMapManager`, `DonorHistoryManager`, `HospitalPatientManager` | O(1) ID lookup and insertion-order preservation. |
| **`Comparable` & `Comparator`** | `Donor implements Comparable<Donor>`, `DonorDonationCountComparator`, `BloodRequestPriorityComparator` | Natural ID sorting, top-donor sorting, and request priority sorting. |
| **`Iterator` & `ListIterator`** | `RequestListManager.getPrioritizedQueue()` (`Iterator`), `DonationService.getDonationsForDonorReverse()` (`ListIterator.hasPrevious()` / `previous()`) | Forward queue iteration and newest-first reverse donation history. |
| **Generics & Bounded Wildcards** | `utility.DataUtils`: `<T> printCollection`, `<T extends Person> filterPersonsByCity`, `calculateAverageAge(List<? extends Person>)`, `countPersonsInCity(List<? extends Person>, String)` | Type-safe reusable utilities across `Donor` and `Patient` lists. |

---

## 4. Multithreading & Concurrency

| Concept | Exact Classes & Methods | Purpose in Project |
| :--- | :--- | :--- |
| **`Thread`, `Runnable`, `start()`, `run()`, `sleep()`, `join()`** | `thread.ConcurrentDonationDemo` (`DonationProcessingTask implements Runnable`) | Simulates two hospitals racing for one donor session. |
| **`synchronized` Critical Sections** | `ConcurrentDonationDemo.DonationCoordinator.tryProcessDonation()`, `Donor.recordDonation()`, `Donor.updateAvailability()`, `DonationService.recordDonation()`, `IDGenerator.next*Id()` | Prevents double-donation race conditions and corrupt counters. |
| **`wait()`, `notifyAll()`, Guarded `while` Loop, Daemon Thread** | `thread.InterThreadCommunicationDemo` (`BloodDispatchMonitor.waitAndFulfillRequest()`, `supplyCompatibleDonation()`, `Daemon-BloodBank-Watchdog`) | Emergency request thread waits until compatible donor units arrive and notify all waiters. |

---

## 5. JDBC, Dual Persistence, Streams, Lambdas & File I/O

| Concept | Exact Classes & Methods | Purpose in Project |
| :--- | :--- | :--- |
| **JDBC Architecture & Offline Fallback** | `dao.DBConnection` (`Class.forName`, `DriverManager.getConnection`, `isDatabaseAvailable`), `service.PersistenceService` | Connects to MySQL when configured & reachable; otherwise runs cleanly in Offline Mode. |
| **`PreparedStatement`, `ResultSet`, CRUD** | `DonorDAO`, `PatientDAO`, `HospitalDAO`, `BloodRequestDAO`, `DonationDAO` | SQL-injection-safe parameterized queries and typed getter object mapping. |
| **Atomic Transactions (`commit`/`rollback`)** | `DonationDAO.recordDonationTransaction()` (`setAutoCommit(false)`, `commit()`, `rollback()`) | Guarantees donation insert, donor count update, and request fulfillment succeed or fail together. |
| **Lambda Expressions & Method References** | `ReportService`, `DataUtils`, `ReportMenu` (`DonationRecord::getUnitsDonated`, `Person::getAge`, `Donor::getBloodGroup`, lambdas) | Declarative filtering, grouping, and sorting. |
| **Stream API Pipelines** | `ReportService`: `filter()`, `map()`, `mapToInt()`, `sorted()`, `distinct()`, `limit()`, `skip()`, `count()`, `sum()`, `collect(Collectors.groupingBy(...))` | Eligible donors, top donors, total units donated, distinct cities, hospital-wise stats, critical requests. |
| **Character Streams (CSV & TXT)** | `utility.BloodDonorFileHandler`: `BufferedWriter`/`FileWriter`, `BufferedReader`/`FileReader` | CSV exports/imports and privacy-safe text donation reports (masked phones). |
| **Byte Streams (`DataOutputStream` / `DataInputStream`)** | `BloodDonorFileHandler.exportDonorsBinary()`, `importDonorsBinary()` | Compact binary `.dat` donor backup and restoration. |
| **Object Serialization (`Serializable`, `ObjectOutputStream`, `ObjectInputStream`)** | `Person`, `Donor`, `Patient`, `Hospital`, `BloodRequest`, `DonationRecord`, `BloodDonorFileHandler.BackupSnapshot` | Full object-graph `.ser` backup and restore. |
