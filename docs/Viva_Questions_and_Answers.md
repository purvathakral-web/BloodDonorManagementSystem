# Viva Voce Questions and Model Answers

Prepared specifically from the actual **Blood Donor Management System (CE-4)** codebase for faculty evaluation and technical walkthroughs.

---

## 1. Architecture & Dual Persistence

### Q1: Why did you keep your existing Blood Donor domain services instead of merging everything into one giant class?
**Answer:** Maintaining separate single-responsibility services (`DonorRegistrationService`, `DonorSearchService`, `BloodMatchingService`, `DonationService`, `ReportService`, `PersistenceService`) follows clean layered architecture. Presentation menus handle console I/O, services enforce business rules, `collection/` manages in-memory data structures, and `dao/` isolates SQL queries.

### Q2: How does your Dual Persistence Architecture work if MySQL is not installed on the evaluator's laptop?
**Answer:** On startup, `PersistenceService.initialize()` calls `DBConnection.isDatabaseAvailable()`. `DBConnection` checks whether the MySQL driver is loaded, whether `config/database.properties` (or `BDMS_DB_*` env vars) is configured, and whether a live JDBC connection succeeds. If not, it cleanly switches to **Offline Mode**, loading sample data into in-memory collections and supporting CSV/TXT/DAT/SER file exports and backups without crashing.

### Q3: Does Offline Mode automatically sync with MySQL later?
**Answer:** No, we explicitly avoid making false synchronization claims. Offline file backups (`exports/bdms_backup.ser`, `donors_export.csv`, `donors_backup.dat`) remain local files until the user runs **Option 16 -> Restore** while connected in **Online Mode**, which merges missing records into MySQL.

---

## 2. OOP & Domain Rules

### Q4: How are Inheritance, Abstraction, and Runtime Polymorphism demonstrated?
**Answer:** `Person` is an abstract base class with `abstract String getRole()`. Both `Donor` and `Patient` extend `Person`, pass shared fields via `super(...)`, and override `getRole()` and `getDisplaySummary()`. In `ReportService.generatePolymorphicPeopleDirectory()`, both `Donor` and `Patient` objects are stored in `ArrayList<Person>`, and calling `person.getDisplaySummary()` dynamically invokes the subclass implementation at runtime.

### Q5: How do you enforce blood donation eligibility and compatibility rules?
**Answer:**
- `DonorEligibility.evaluate(...)` enforces age between 18 and 65, weight >= 50.0 kg, and `available == true`.
- `BloodGroupManager.COMPATIBILITY_TABLE` (a 2D `String[][]` array) encodes ABO/Rh donor-to-recipient compatibility (`canDonateTo(donorGroup, recipientGroup)`), where `O-` is the universal donor and `AB+` is the universal recipient.
- `DonationService.recordDonation(...)` re-evaluates eligibility, verifies `PENDING` status on any linked `BloodRequest`, and checks `canDonateTo(...)` before recording.

---

## 3. Collections, Generics & Comparators

### Q6: Why do you use so many different Collection types in the `collection` package?
**Answer:** Each collection solves a specific algorithmic problem:
- `ArrayList<Donor>` (`DonorListManager`): ordered indexed storage for display and iteration.
- `HashSet<String>` (`DonorListManager`): O(1) duplicate Donor ID and duplicate phone number prevention.
- `TreeSet<String>` / `TreeSet<Donor>`: automatic sorted IDs/donors using natural ordering (`Comparable<Donor>`).
- `HashMap<String, Donor>` (`DonorMapManager`): O(1) donor lookup by ID.
- `LinkedHashMap<String, Donor>`: preserves exact registration order.
- `TreeMap<String, Integer>`: stores blood-group donor counts sorted alphabetically (`A+` to `O-`).
- `LinkedHashSet<String>` (`BloodGroupSetManager`): preserves unique supported blood groups in insertion order.
- `LinkedList<BloodRequest>` & `PriorityQueue<BloodRequest>` (`RequestListManager`): fast `addFirst`/`addLast` urgent queueing and strict `CRITICAL > HIGH > NORMAL` priority polling via `BloodRequestPriorityComparator`.

### Q7: Explain `Comparable` vs `Comparator` in your project.
**Answer:** `Donor implements Comparable<Donor>` defines the single natural sort order by Donor ID (`compareTo`). External `Comparator` classes provide alternative orderings without changing `Donor`: `DonorDonationCountComparator` sorts top donors by donation count descending, and `BloodRequestPriorityComparator` ranks blood requests by clinical urgency (`CRITICAL > HIGH > NORMAL`).

### Q8: Where did you use Generics and Bounded Wildcards?
**Answer:** In `utility.DataUtils`:
- Generic method `<T> void printCollection(Collection<T> collection, String header)` prints any collection type safely.
- Bounded type parameter `<T extends Person> List<T> filterPersonsByCity(List<T> people, String city)` filters donors or patients while preserving the concrete return type.
- Upper-bounded wildcard `double calculateAverageAge(List<? extends Person> people)` accepts `List<Donor>`, `List<Patient>`, or `List<Person>` polymorphically.

---

## 4. JDBC & Transactions

### Q9: Why do you use `PreparedStatement` instead of concatenating SQL strings?
**Answer:** `PreparedStatement` uses `?` placeholders with typed setters (`setString`, `setInt`, `setDouble`, `setBoolean`), preventing SQL injection, avoiding quoting bugs, and enabling precompiled query execution.

### Q10: Walk through how `DonationDAO.recordDonationTransaction()` guarantees atomicity.
**Answer:** Recording a donation updates three things in MySQL: inserting into `donation_records`, updating `donors.donation_count` & `last_donation_date`, and updating `blood_requests.status = 'FULFILLED'` if a request is linked. We call `con.setAutoCommit(false)`. If any `executeUpdate() != 1` or a `SQLException` occurs, the `catch` block calls `con.rollback()` so zero partial updates survive. Only when all steps succeed do we call `con.commit()`. Also in `DonationService.recordDonation()`, we execute the DB transaction **before** mutating in-memory objects so memory and DB never drift apart on failure.

---

## 5. Multithreading & Concurrency

### Q11: How does `ConcurrentDonationDemo` prevent race conditions?
**Answer:** Two hospital threads (`City-Care-Hospital` and `Apollo-Blood-Bank`) simultaneously call `DonationCoordinator.tryProcessDonation(...)` for the same eligible donor (`DNR-9001`). Because `tryProcessDonation` is `synchronized`, only one thread acquires the monitor lock at a time. The first thread records the donation and marks the donor unavailable (`Post-donation rest period`); when the second thread enters, it re-checks `sharedDonor.getEligibility().isEligible()`, sees `false`, and rejects the duplicate attempt safely.

### Q12: Why does `InterThreadCommunicationDemo` check the condition in a `while` loop instead of an `if` statement?
**Answer:** In `BloodDispatchMonitor.waitAndFulfillRequest()`, `while (availableUnits < neededUnits || !BloodGroupManager.canDonateTo(...))` protects against spurious wakeups and ensures that even if multiple waiting threads wake up from `notifyAll()`, each thread re-verifies that compatible blood units are still available before consuming them.

---

## 6. Stream API, File I/O & Debugging

### Q13: Where are Stream API operations and Method References actually used?
**Answer:** In `ReportService`, streams drive real reports:
- `filter()` + lambda in `getEligibleDonors()`, `getAvailableDonorsByBloodGroup()`, and `getCriticalBloodRequests()`.
- `sorted()` + `limit()` in `getTopDonorsByDonationCount()`.
- `sorted()` + `skip()` in `getDonorsSkippingFirst()`.
- `map()` + `distinct()` in `getDistinctDonorCities()`.
- `mapToInt(DonationRecord::getUnitsDonated).sum()` in `getTotalBloodUnitsDonated()`.
- `collect(Collectors.groupingBy(...))` in `getHospitalWiseDonationUnits()` and `getBloodGroupStreamCounts()`.

### Q14: How do you protect sensitive personal data in exported reports?
**Answer:** `BloodDonorFileHandler.exportDonorsToCSV()` and `exportTextReport()` use `DonorContact.getMaskedPhoneNumber()` (e.g., `98XXXXXX10`) and omit raw emails, street addresses, and emergency contact numbers from exported reports.

### Q15: Describe a real bug or edge case you caught and fixed during development.
**Answer:** Three concrete issues prevented during upgrade:
1. **Duplicate ID collision after loading DB/backup records**: Added `IDGenerator.syncDonorCounter(...)` (and patient/hospital/request/donation equivalents) so restored IDs advance the static counters past the highest existing ID.
2. **Duplicate `DonationRecord` entries on backup restore**: Added `recordId` deduplication inside `DonorHistory.addRecord()` so replaying serialized `BackupSnapshot` records never duplicates history entries.
3. **Repeated fulfillment of already-fulfilled blood requests**: Added explicit status checks in both `DonationService.recordDonation()` and `DonationDAO.recordDonationTransaction()` (`WHERE request_id = ? AND status = 'PENDING'`) so a `FULFILLED` or `CANCELLED` request cannot be fulfilled twice.
