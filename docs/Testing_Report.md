# Testing & Quality Assurance Report

This report documents the automated **JUnit 5** test suite and **manual end-to-end integration tests** actually executed on the upgraded **Blood Donor Management System**.

---

## 1. Automated JUnit 5 Test Suite (`test/`)

Executed via `.\run_tests.ps1` (`runner.JUnit5ConsoleRunner` with JUnit 5.11.0 API):

| Test Class | Test Method | Scenario Verified | Actual Result | Status |
| :--- | :--- | :--- | :--- | :---: |
| `BloodGroupAndEligibilityTest` | `validatesAndNormalizesAllSupportedBloodGroups` | Normalizes `" o- "` -> `"O-"`, `"ab+"` -> `"AB+"`, rejects `"XYZ"` | Throws `InvalidBloodGroupException` as expected | **PASSED** |
| `BloodGroupAndEligibilityTest` | `checksMedicalBloodCompatibilityMatrix` | Checks `O-` universal donor & rejects `AB+` -> `O-` | Matrix matches medical rules | **PASSED** |
| `BloodGroupAndEligibilityTest` | `evaluatesDonorEligibilityBoundaries` | Age 17/18/65/66, weight 49.5/50.0 kg, unavailable flag | Boundary checks pass accurately | **PASSED** |
| `DonorServicesTest` | `registersAndSearchesDonorSuccessfully` | Registers donor, searches by ID (`HashMap`), city, and name | Found matching donor in all queries | **PASSED** |
| `DonorServicesTest` | `rejectsDuplicatePhoneRegistration` | Registers two donors with identical phone `"9811112222"` | Throws `DuplicateDonorException` | **PASSED** |
| `DonorServicesTest` | `rejectsInvalidDonorDetailsAndBloodGroup` | Age 16, weight 45 kg, phone `"12345"`, blood group `"C+"` | Throws `InvalidDonorDetailsException` / `InvalidBloodGroupException` | **PASSED** |
| `DonorServicesTest` | `updatesAndDeletesDonorCleanlyAcrossCollections` | Updates phone/availability, deletes donor, checks count = 0 | Removed from all backing collections; throws `DonorNotFoundException` on lookup | **PASSED** |
| `RequestAndDonationServiceTest` | `prioritizesCriticalBloodRequestsInLinkedListAndPriorityQueue` | Registers `NORMAL`, `HIGH`, `CRITICAL` requests | `LinkedList` puts urgent at front; `PriorityQueue` polls `CRITICAL -> HIGH -> NORMAL` | **PASSED** |
| `RequestAndDonationServiceTest` | `recordsDonationUpdatesHistoryAndPreventsRepeatedFulfillment` | Records `O-` donation for `A+` request, then retries fulfillment | First fulfills `REQ` & increments count; second throws `InvalidDonorDetailsException` | **PASSED** |
| `RequestAndDonationServiceTest` | `rejectsInvalidUnitsIneligibleAndIncompatibleDonations` | Units `0` and `3`, `AB+` -> `O-` mismatch, unavailable donor, missing IDs | Throws expected exceptions in all cases | **PASSED** |
| `RequestAndDonationServiceTest` | `returnsReverseDonationHistoryViaListIterator` | Records 2 donations (`DON-1`, `DON-2`), reads reverse list | Returns `[DON-2, DON-1]` via `ListIterator.previous()` | **PASSED** |
| `FileHandlerAndPersistenceTest` | `exportsAndImportsCsvBinaryAndSerializedBackupsSafely` | Exports CSV, DAT, SER, TXT; checks phone masking & email omission; restores all 8 donors | Restored 8 donors; CSV/TXT mask phone (`98XXXXXX10`) & omit email | **PASSED** |
| `FileHandlerAndPersistenceTest` | `calculatesGenericsAndBoundedWildcardsAccurately` | Generic `filterPersonsByCity` and `? extends Person` average/count | Exact counts (`2` in Pune) and valid average age | **PASSED** |
| `FileHandlerAndPersistenceTest` | `detectsOfflineFallbackCleanlyWhenMysqlUnavailable` | Probes `DBConnection.isDriverLoaded()` and status report | Driver loaded = `true`, offline fallback cleanly reported | **PASSED** |
| `ConcurrencyIntegrationTest` | `preventsDoubleDonationRaceConditionAcrossConcurrentThreads` | Two threads race to process donation for `DNR-9001` | `Accepted: 1`, `Rejected: 1`, final count = `1`, donor marked unavailable | **PASSED** |
| `ConcurrencyIntegrationTest` | `coordinatesEmergencyRequestWithWaitAndNotifyAll` | Emergency `O-` thread calls `wait()` until supply thread calls `notifyAll()` | Request fulfilled = `true`, daemon watchdog active | **PASSED** |

**Summary**: **16 / 16 JUnit 5 tests PASSED**.

---

## 2. Manual End-to-End Integration Testing Matrix (Offline Mode)

Executed by running `java -cp "out;lib\mysql-connector-j-9.7.0.jar" main.BloodDonorApplication` with interactive console sequences:

| Test Case | Input / Scenario | Expected Result | Actual Result | Status |
| :--- | :--- | :--- | :--- | :---: |
| **TC-01: Startup Offline Fallback** | Launch app without `config/database.properties` | Starts cleanly in Offline Mode with 8 donors, 3 requests, 2 donations | Banner showed `[OFFLINE: In-Memory Collections + File Backup]` | **PASSED** |
| **TC-02: Invalid Menu Input** | Enter `"abc"` at main menu prompt | Trapped by `ConsoleInput.readInt`, re-prompts cleanly | Printed `[Error] 'abc' is not a valid whole number` and re-prompted | **PASSED** |
| **TC-03: Register Donor + Profile** | Option `1`, valid details (`Kiran Joshi`, `O+`, `65.5 kg`, `9898989898`) | Creates `DNR-1009` and displays masked `DonorProfile` card | Created `DNR-1009`, card masked phone as `98XXXXXX98` | **PASSED** |
| **TC-04: Hospital & Patient Registry** | Option `8 -> 1` (`Ruby Hall Clinic`) & Option `7 -> 1` (`Meena Deshmukh`) | Registers `HSP-3004` and `PAT-2004` | Both registered and displayed cleanly | **PASSED** |
| **TC-05: Blood Request & PriorityQueue** | Option `9 -> 2` (`CRITICAL`, `O+`, `2` units), Option `10 -> 2` | Creates `REQ-4004`; `PriorityQueue` orders `CRITICAL` before `HIGH` and `NORMAL` | `PriorityQueue` polled `REQ-4002`, `REQ-4004`, `REQ-4001`, `REQ-4003` | **PASSED** |
| **TC-06: Compatible Donor Matching** | Option `11 -> 1` for `REQ-4004` (`O+`) | Returns eligible, available `O-` and `O+` donors | Matched `DNR-1001` (`O-`), `DNR-1005` (`O+`), `DNR-1009` (`O+`) | **PASSED** |
| **TC-07: Donation & Reverse History** | Option `12` (`DNR-1009` -> `REQ-4004`), Option `13 -> 1` (`DNR-1009`) | Records `DON-5003`, marks `REQ-4004` `FULFILLED`, displays reverse history | Recorded `DON-5003`; reverse history showed `DON-5003` | **PASSED** |
| **TC-08: Repeated Fulfillment Guard** | Option `14 -> 1` on already-fulfilled `REQ-4004` | Rejects repeated fulfillment | Printed `[Status Update Error] Blood request REQ-4004 is already FULFILLED.` | **PASSED** |
| **TC-09: Stream API Analytics** | Option `15 -> 6` | Displays filtered eligible count, total units, distinct cities, top 3, grouping stats | Displayed `7` eligible, `3 unit(s)`, `7` cities, top 3, hospital/group breakdown | **PASSED** |
| **TC-10: File Export & Restore** | Option `16 -> 1, 2, 3, 4, 5, 6, 9` | Exports CSVs, TXT, DAT, SER and restores SER snapshot | Restored `9 donor(s), 4 hospital(s), 4 patient(s), 4 request(s), 3 donation(s)` | **PASSED** |
| **TC-11: Persistence Status & Demos** | Option `17` and Option `18 -> 1, 2, 4` | Reports driver/mode status; runs concurrency & `wait()`/`notifyAll()` & collections demos | All completed cleanly; Option `0` exited with code `0` | **PASSED** |

---

## 3. Known Limitations & Unverified Live MySQL Note

1. **Live MySQL Execution Environment**: In the evaluation sandbox where tests were executed, no live MySQL Server instance or network socket is running, so **Online Mode live SQL execution against a running MySQL server** (`DonorDAO`, `PatientDAO`, `HospitalDAO`, `BloodRequestDAO`, `DonationDAO` runtime queries) was **not executed end-to-end against MySQL** here. Compilation of all DAO classes with `mysql-connector-j-9.7.0.jar`, `DBConnection` driver loading, offline fallback detection, and SQL schema syntax (`database/schema.sql`) have been verified.
2. **Offline-to-Online Synchronization**: Offline file exports (`exports/*.csv`, `*.dat`, `*.ser`) do not auto-sync with MySQL; users must run **Option 16 -> 9 (Restore Full System Backup)** while connected in Online Mode to merge offline backups into MySQL.
3. **Single-Session Console UI**: The system is a single-user console application (designed for college evaluation and viva demonstration) rather than a multi-client web or GUI server.
