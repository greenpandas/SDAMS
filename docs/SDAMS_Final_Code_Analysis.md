# SDAMS Final Code Analysis

**System:** Self Defence Academy Management System<br>
**Module:** Object Oriented Development with Java<br>
**Repository:** `greenpandas/SDAMS`<br>
**Assessment snapshot:** 2 December 2026<br>
**Verification boundary:** source and text-data inspection, successful `ant clean jar`, and a login-window startup smoke check using a checksum-verified portable JDK 26/Ant 1.10.18. Role-specific workflows were not tested.

> This is a source-based code analysis, not a certification that the complete assignment rubric passes. All runtime-dependent claims are marked partial or not run.

## 1. Cover and executive summary

SDAMS is a Java Swing desktop prototype built as a NetBeans-compatible Ant project. The inspected architecture uses role dashboards, service classes, and comma-separated files beneath `data/`. The source includes account login, role menus, CRUD screens for student and administrator accounts, basic booking and rating services, payment records, attendance, class schedules, equipment, issues, and reports.

The audit found a useful coursework foundation but substantial rubric gaps. Several domain models and `EquipmentService` are empty; class, booking, attendance, payment, rating, equipment, and issue files do not contain enough fields for the requested real-world rules. The role-specific screens have basic workflows but not the requested dropdown-driven class/session paths, schedule conflict checks, issue lifecycle, staff CRUD, inventory stock reporting, rescheduling, or report filters.

The source changes made for this pass add the login success dialog, safer user/password editing, live table filtering, persistent generated IDs for several existing forms, exact single-payment deletion, and persistence-result handling on affected flows. The full project compiles, and the configured JAR opens the login window; modified role workflows remain partial pending role-by-role GUI tests.

## 2. Scope and verification method

Inspected the project tree, `README.md`, `build.xml`, NetBeans project properties/XML, all Java source files, available Swing `.form` metadata, all `data/*.txt` files, and the existing Markdown review documents. The repository has no checked-in Java test source directory in the inspected tree. The Word documentation file and hierarchy PNG exist; the image and Word binary were not used as source-of-truth evidence.

Performed read-only checks of record counts and selected foreign-key references. A checksum-verified portable JDK 26.0.2+101 and Ant 1.10.18 were downloaded to a temporary directory. `ant clean jar` succeeded, compiling 44 source files; launching the JAR opened `SDAMS - Login`. No credentials, role dashboard, form, or write workflow was exercised.

## 3. Build and runtime environment

| Property | Observed value |
|---|---|
| Build | Apache Ant via NetBeans-generated `nbproject/build-impl.xml` |
| Source directory | `src` |
| Test directory property | `test` |
| Configured main class | `gui.LoginForm` |
| Source/target setting | Java 26 (`javac.source`, `javac.target`) |
| Run commands in README | `ant clean jar`, then `ant run` |
| Actual build result | Passed: `ant clean jar` compiled 44 sources and created `dist/SDAMS.jar` |
| Runtime result | Passed: configured JAR opened the `SDAMS - Login` window |
| GUI/screenshot result | Login startup smoke check passed; role workflows and screenshots not run |

The build command was run from the repository root. The temporary portable toolchain was not added to the system PATH.

## 4. Complete project structure

```text
.
|-- data/                       Current demo and relation files
|-- diagrams/UserHierarchy.png  Existing role diagram
|-- docs/                       Existing reviews and this editable report
|-- nbproject/                  NetBeans/Ant project configuration
|-- src/
|   |-- gui/                    Swing windows and dashboards
|   |-- model/                  User roles and domain model classes
|   |-- service/                Business logic and ID generation
|   |-- filehandling/           FileManager persistence
|   |-- FileManager.java        Duplicate default-package stub
|   `-- TestLogin.java          Console login entry point
|-- build.xml                   Ant project entry
|-- manifest.mf
|-- README.md
|-- FINAL_IMPLEMENTATION_STATUS.md
|-- REQUIREMENT_TRACEABILITY.md
|-- TEST_RESULTS.md
|-- SCREENSHOT_CHECKLIST.md
|-- DEMO_CREDENTIALS.md
|-- DATA_SCHEMA.md
|-- CHANGELOG.md
`-- SDAMS_Final_Code_Analysis.pdf
```

`reports/` did not exist in the initial tree; the CSV exporter creates it on demand. Ten `.form` metadata files are present for some Swing classes; the runtime Java source constructs layouts directly, so the `.form` metadata should not be assumed to mirror the current UI.

## 5. Java class inventory and responsibilities

### Models (`model`)

| Class | Responsibility and evidence |
|---|---|
| `User` | Base account data; private `userId`, `username`, `password`, `name`, and `role` with getters/setters |
| `Administrator` | Role subclass of `User`; currently only an `adminId` field |
| `Manager` | Role subclass of `User`; currently only a `managerId` field |
| `Student` | Role subclass of `User`; currently `studentId` and `beltLevel` fields |
| `Instructor` | Role subclass of `User`; `instructorId` and `specialization` fields |
| `AttendanceOfficer` | Role subclass of `User`; `officerId` field |
| `FacilitiesOfficer` | Role subclass of `User`; `officerId` field |
| `Booking` | Empty placeholder; no fields or methods |
| `Attendance` | Empty placeholder; no fields or methods |
| `ClassSchedule` | Empty placeholder; no fields or methods |
| `Payment` | Empty placeholder; no fields or methods |
| `Rating` | Empty placeholder; no fields or methods |
| `Equipment` | Empty placeholder; no fields or methods |
| `FacilityIssue` | Empty placeholder; no fields or methods |

The role-specific data subclasses are not used to load records in the inspected business paths; `User` objects with a role string are used instead.

### Services (`service`)

| Class | Main methods / responsibility |
|---|---|
| `UserService` | `login`: reads users and compares trimmed username/password |
| `BookingService` | `bookClass`, `cancelBooking`: resolves a student account, checks class/booking files, writes or updates a booking |
| `StudentService` | `addStudent`, `updateStudent`, `deleteStudent`, rating, class/booking/payment console flows |
| `InstructorService` | `createSchedule`, `reportIssue`, and console views for schedules/ratings |
| `AdminService` | Console student/staff/payment menu |
| `ManagerService` | Administrator CRUD, staff list/counts, revenue totals |
| `AttendanceService` | Console attendance entry/list |
| `PaymentService` | Payment validation/read/export/delete and console views |
| `FacilitiesService` | Equipment add/view and issue view |
| `EquipmentService` | Empty placeholder |
| `MenuRouter` | Console role-to-menu routing |
| `IdGenerator` | New prefix-based ID generator with persisted high-water marks |

### GUI (`gui`)

| Class | Responsibility |
|---|---|
| `LoginForm` | Swing login, role routing, login feedback |
| `ManagerMenuForm` | Manager dashboard and navigation |
| `AdminMenuForm` | Administrator dashboard and navigation |
| `StudentMenuForm` | Student dashboard, booking/cancellation, payment-history, rating dialogs |
| `InstructorMenuForm` | Instructor dashboard, basic schedule/issue creation, record views |
| `AttendanceOfficerDashboard` | Attendance entry and summary dashboard |
| `FacilitiesMenuForm` | Facilities dashboard, equipment add/view, issue view |
| `AdminManagementForm` | Administrator CRUD table/form |
| `StudentManagementForm` | Student CRUD table/form |
| `PaymentManagementForm` | Payment create/search/delete table/form |
| `StaffViewForm` | Staff table and search |
| `ReportsForm` | Revenue/staff summaries and CSV export |
| `FileTableForm` | Reusable text-file table with live filtering |
| `UiTheme` | Shared Swing colors, fonts, cards, buttons, tables, and file-backed dashboard helpers |
| `AttendanceMenuForm` | Legacy form source exists; current login routes to `AttendanceOfficerDashboard` |
| `AdminMenuForm`, `ManagerMenuForm`, etc. | UI layouts are built in Java; `.form` metadata can be stale |

### Default-package and persistence classes

| Class | Responsibility |
|---|---|
| `filehandling.FileManager` | Active append, rewrite, status-update, and CSV persistence methods |
| Default-package `FileManager` | Duplicate stub with empty methods; not the `filehandling.FileManager` imported by services |
| `TestLogin` | Console authentication test/demo and `MenuRouter` entry point |

## 6. Inheritance hierarchy and OOP evidence

```text
User
|-- Administrator
|-- Manager
|-- Student
|-- Instructor
|-- AttendanceOfficer
`-- FacilitiesOfficer
```

- **Encapsulation:** `User` fields are private and accessed through getters/setters (`src/model/User.java`).
- **Inheritance:** six role classes extend `User`; their additional fields are not yet integrated with file persistence.
- **Abstraction:** `BookingService` provides service methods, but it directly reads files as well as calling `FileManager`, so the abstraction boundary is incomplete.
- **Overriding:** Swing `DefaultTableModel` subclasses override `isCellEditable` to make tables read-only.
- **Automatic IDs:** `IdGenerator.nextId` scans existing IDs and updates `data/id-sequences.txt`; only several existing GUI workflows call it.

## 7. GUI-to-service-to-persistence architecture

```text
Swing forms and dashboards
        | some calls
        v
Service classes
        | some calls, plus direct file reads
        v
filehandling.FileManager
        |
        v
data/*.txt
```

Not every GUI calls a service: dashboards and reusable tables read files directly. Several services also use `FileReader` themselves. The duplicate default-package `FileManager` is not used by the package-based architecture. This makes validation and error behavior inconsistent across GUI and console pathways.

## 8. Text-file schemas and migration

The authoritative formats, known omissions, and preservation notes are listed in `DATA_SCHEMA.md`. No existing record format was altered in this pass. A new `data/id-sequences.txt` sidecar stores high-water marks for ID prefixes; current values were seeded from existing ID-bearing files. Existing user, class, equipment, issue, payment, attendance, booking, and rating records were not reseeded.

## 9. Role-by-role analysis

### Manager

Administrator CRUD is implemented in source and CSV export plus revenue/staff report views exist. The administrator ID is now generated. Staff totals were expanded to include attendance and facilities officers; the current UI has no role/name filters, monthly/yearly selector, class-registration count, or runtime verification.

### Administrator

Student account CRUD uses `users.txt`, not a separate write path for `students.txt`. The student ID is generated by the current management form. Payment creation validates a positive decimal amount and ISO date; payment deletion now removes one selected transaction rather than all of a student's payments. Student ID is still typed, no payment ID is stored, and instructor/facilities staff CRUD is absent.

### Student

The dashboard offers class viewing, booking, booking history, cancellation, payment history, and rating. Class and instructor IDs are typed. The current schedule file lacks instructor, discipline, capacity, and status information; schedule conflicts, capacity enforcement, rescheduling, class-based rating eligibility, and rating history are not implemented.

### Instructor

An instructor can create a basic class record and issue record, view schedules and ratings, and now receives generated class/issue IDs. There is no logged-in instructor binding, full schedule CRUD, rating scoping/aggregation, issue lifecycle, or issue CRUD.

### Attendance Officer

The dashboard records Present/Absent/Late and provides aggregate counts. Student existence now comes from `users.txt`; duplicate attendance is checked by student/date. There is no class/session reference, class-first selector, eligible booked-student list, correction UI, or full filter dimensions.

### Facilities Officer

Equipment can be added and viewed, with a generated ID. The current two-column record cannot represent inventory quantities or conditions. Issues are view-only; lifecycle, status, priorities, and resolution notes are absent.

## 10. Workflow, selection, search, and validation analysis

`FileTableForm` already used a `TableRowSorter`, a `DocumentListener`, and `Pattern.quote`. This pass added first-result selection/scrolling and an empty-result label, and surfaced read errors in the count area. Student/administrator CRUD, staff, and payment tables gained live sorting/filtering with literal case-insensitive matching. The project compiles, but these GUI interactions remain untested.

Selection dropdowns are not implemented for booking, cancellation, rating, attendance, or payment foreign keys. Most user choices remain manually entered identifiers.

Observed validation includes:

- login requires username and password and uses a generic invalid message;
- class schedule date/time parsing exists, but future-time validation does not;
- payment service uses `BigDecimal`, positive amount checks, and ISO dates;
- rating service checks values 1-5 and duplicate student/instructor pairs;
- attendance status offers Present, Absent, Late and checks duplicate student/date;
- account fields in the updated add/update services reject comma/newline separators.

Validation consistency between GUI and console remains incomplete.

## 11. Automatic ID generation design

`service.IdGenerator.nextId(prefix)` validates alphabetic prefixes, scans first-column IDs in `users.txt`, `classes.txt`, `equipment.txt`, and `issues.txt`, ignores malformed numeric suffixes, and compares the maximum with a persisted high-water mark. It reserves the next number by writing a temporary sequence file and moving it into place before returning. Synchronization is in-process only; separate application processes are not locked. The generator is wired to `ADM`, `S`, `C`, `E`, and `I` forms. Other entities have no ID field in their current schema.

## 12. Data integrity, error handling, and security

The data relation audit found no broken booking/student/class, attendance/student, payment/student, or rating/student/instructor references. `students.txt` and `staff.txt` remain redundant snapshots. Current classes are dated 23 November–2 December 2026; two are still future at the assessment timestamp. All 20 payment rows are in November.

Modified append operations now return booleans; booking, payment, equipment, account, rating, and attendance paths propagate write results where changed. Payment deletion writes a temp file and uses an atomic move when supported. Legacy console methods and other read paths still silently return empty data or ignore write failures.

Passwords are plaintext in `users.txt`. GUI account tables do not include passwords, and the edited forms no longer load a stored password into a password field. The `TestLogin` console flow reads via `Scanner`, whose default input is echoed by many terminals; do not use real credentials. There is no password hashing, encryption, or lockout.

## 13. Requirement traceability and tests

`REQUIREMENT_TRACEABILITY.md` maps each major rubric area and screenshot evidence requirement to a source status. `TEST_RESULTS.md` records read-only dataset checks, the successful build and startup smoke check, and role workflows that remain not run.

| Test | Result | Actual outcome |
|---|---|---|
| `ant clean jar` | Pass | 44 Java source files compiled and `dist/SDAMS.jar` was created |
| Configured JAR startup | Pass | A visible `SDAMS - Login` window opened |
| ID generator edge cases | Pass | Generated `STU004`, then `STU005` after record deletion; malformed suffix/ledger entries were ignored and invalid prefix rejected |
| Checked data references | Pass | No broken references in bookings, attendance, payments, or ratings |
| Future demo classes | Fail | Only two class sessions were future-dated at the review timestamp; target is six or more |
| Role-specific GUI workflows and screenshots | Not Run | No role credentials were entered and no screenshots were captured |

## 14. Additional source-level improvements

- Login success message includes the user's full name and role.
- Account password fields are no longer populated from plaintext records during table selection/search.
- Student and administrator update may leave password blank to retain the stored password.
- Single transaction payment deletion no longer deletes every row for a student.
- Attendance student validation uses the user account list.
- Revenue labels now use `RM`.

## 15. Screenshot evidence and final status

See `SCREENSHOT_CHECKLIST.md` for the requested 53 capture targets and a recommended order. No image was captured or used as runtime evidence in this report.

| Area | Final status |
|---|---|
| Existing prototype foundation | Partial |
| Improvements from this audit | Partial pending compilation/runtime verification |
| Full university requirement set | Partial / Not implemented |
| Ant build and application run | Blocked |
| Screenshot evidence | Not captured |
| PDF analysis | Generated from this Markdown source |

## 16. Known limitations and future improvements

1. Install/configure the project-compatible JDK and Ant, then run `ant clean jar` and `ant run`.
2. Add focused automated tests for ID generation, booking, file writes, payment deletion, and input validation.
3. Extend domain records only with explicit backup and coordinated migration of every file reader/writer.
4. Replace manual foreign-key typing with labeled selectors backed by current records.
5. Add future schedule validation, instructor/capacity/session data, attendance corrections, and issue lifecycle.
6. Add staff CRUD, monthly/yearly revenue filtering, CSV validation, and stock-level fields/reports.
7. Replace plaintext demo credentials before any non-demo deployment.
8. Resolve redundant snapshots and relative working-directory dependencies.

## Appendix A. Demo accounts and data formats

Demo usernames are listed in `DEMO_CREDENTIALS.md`; passwords are redacted. See `DATA_SCHEMA.md` for every field order. The current data has 31 users, 20 classes, 20 bookings, 20 attendance records, 20 payments, 20 ratings, 15 equipment rows, and 10 issue rows.
