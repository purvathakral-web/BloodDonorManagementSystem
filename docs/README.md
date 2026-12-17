# Blood Donor Management System — Documentation Hub

Welcome to the documentation folder for the **Blood Donor Management System (CE-4 Edition)**.

## 1. Overview
This project upgrades the original Unit 1 & Unit 2 OOP + Collections Blood Donor Management System to meet every requirement of the **25-Mark CE-4 Java Project Rubric**, incorporating Phase 3 & Phase 4 software engineering standards:

- **Dual Persistence**: Online MySQL JDBC (`dao.*`, `database/schema.sql`, `config/database.properties.example`) with automatic Offline fallback to In-Memory Collections and File Storage (`BloodDonorFileHandler`).
- **Concurrency & Thread Safety**: `ConcurrentDonationDemo` (race condition prevention) and `InterThreadCommunicationDemo` (`wait()`/`notifyAll()` + daemon watchdog), plus `synchronized` service/model operations.
- **Stream API, Lambdas & Method References**: Integrated into `ReportService`, `BloodRequestService`, and `DataUtils`.
- **Generics & Advanced Collections**: `Comparable<Donor>`, `DonorDonationCountComparator`, `BloodRequestPriorityComparator`, `PriorityQueue`, `Deque`, `Iterator`, `ListIterator`, generic `<T>` and bounded wildcard `? extends Person` utilities.
- **Testing & Quality**: 16 automated JUnit 5 tests in `test/` plus manual end-to-end integration test matrix.

## 2. Documents in This Folder

1. [README.md](../README.md) — Main project setup, compilation, MySQL configuration, and execution guide.
2. [Project_Architecture.md](Project_Architecture.md) — 6-layer architecture, package responsibilities, and module integration rules.
3. [Project_Evaluation_Phases_and_Diagrams.md](Project_Evaluation_Phases_and_Diagrams.md) — Phase 1–4 progression, **13 Mermaid UML/architecture diagrams**, and CE-4 25-mark rubric alignment.
4. [Syllabus_Mapping.md](Syllabus_Mapping.md) — Complete concept-to-class-and-method mapping (OOP, Collections, Exceptions, Concurrency, JDBC, Streams, Generics, File I/O).
5. [Viva_Questions_and_Answers.md](Viva_Questions_and_Answers.md) — Project-specific viva questions and answers based on the actual codebase.
6. [Testing_Report.md](Testing_Report.md) — Automated JUnit 5 and manual integration test execution matrix with known limitations.
7. [Class_Responsibilities.md](Class_Responsibilities.md) — Detailed responsibility of every class and interface across all 10 packages.
8. [Database_Schema.md](Database_Schema.md) — MySQL schema description, ER diagram, foreign keys, and atomic JDBC transaction boundaries.
