# SDAMS Codebase Analysis

**Repository:** `greenpandas/SDAMS`<br>
**Snapshot branch:** `greenpandas-resize-officer-buttons`<br>
**Snapshot commit:** `c735758d73bd5ff938b3b8c1e241fb31e58c5cb7`<br>
**Scope:** read-only source, repository metadata, documentation and data-file inspection. No application source or data was changed for this analysis. No GUI workflow was run. Existing test programs were not executed because they overwrite and restore files under `data/`.

This document and its two indexes are based on the source at the snapshot commit. “Source verified” means the source path and code flow were inspected; it does not mean that a Swing interaction was executed. Existing Markdown reports are not treated as authoritative where they conflict with current source.

## 1. Repository snapshot

| Property | Snapshot |
|---|---|
| Project | Self Defence Academy Management System (SDAMS) |
| Git branch / commit | `greenpandas-resize-officer-buttons` / `c735758d73bd5ff938b3c8e1c241fb31e58c5cb7` |
| Working tree at inspection start | Clean |
| Target Java | 26 (`nbproject/project.properties`: `javac.source`, `javac.target`) |
| Build | Apache Ant, NetBeans project (`build.xml` imports `nbproject/build-impl.xml`) |
| Configured main | `gui.LoginForm` |
| Production Java files | 55 |
| Test Java files | 3 |
| Named Java type declarations | 59 including `DropdownService.ClassRecord` and test types; anonymous Swing/listener classes are not separately counted |
| GUI package Java files/types | 22 |
| Service package classes | 16 |
| Model package classes | 14 |
| Persistence / default-package Java files | `filehandling.FileManager`, duplicate `FileManager`, `TestLogin` |
| Data text files | 16: 12 current files plus 4 checked-in pre-migration backups |
| Source directories | `src/gui`, `src/service`, `src/model`, `src/filehandling`; test sources under `test/gui` and `test/service` |
| Data directories | `data`; `data/backups` |
| Documentation directories | `docs`; documentation also exists in repository root |
| `reports/` | Not present in the inspected tree; CSV export creates it when needed |
| Build/runtime verification for this analysis | No build or GUI run. `TEST_RESULTS.md` records an earlier JDK 26 / Ant build and login-window smoke test; those results are historical, not re-executed here. |

## 2. Executive technical summary

SDAMS is a local Java Swing academy-management prototype. It authenticates six role labels from `data/users.txt`, routes to Swing dashboards, and stores accounts, classes, bookings, attendance, payments, ratings, equipment and facility issues in comma-delimited text files. The main structural path is GUI → service → `filehandling.FileManager` or direct `java.nio`/reader calls → files under relative `data/...` paths. Persistence is mixed and not transactionally coordinated.

The six UI roles are Manager, Administrator, Student, Instructor, Attendance Officer and Facilities Officer. The most complete source workflows are administrator/student account CRUD; manager administrator CRUD; administrator payment entry/search/single-row deletion and manager CSV export; future class booking and cancellation; instructor schedule create/manage; class-linked attendance and correction; rating submission/viewing; and facility issue CRUD. These are source paths, not runtime-certified workflows. Equipment is only ID/name add-and-view. Student rescheduling, student payment entry, instructor/facilities staff CRUD, inventory quantity/condition/reorder reports, and manager period/registration reports are absent.

The role subclasses exist but are not used in the active login flow; `User` objects carry role strings. `Booking`, `Equipment` and `Payment` remain empty model placeholders. The configured login constructor runs a data migration and demo seeding before authentication; this can rewrite files on startup and after logout. Credentials are stored in plaintext. Service calls generally do not authenticate the actor or enforce role authorization. Several rewrites are non-atomic, and deleting a student does not cascade to related records.

**Verification boundary:** repository/source inspection only in this task. The source declares Java 26 and Ant. The historical `TEST_RESULTS.md` reports a clean build and login-window launch, but GUI workflows and current build state were not re-executed. See §22.

## 3. Complete project tree

```text
.
├── build.xml                         Ant entry; imports nbproject/build-impl.xml
├── nbproject/
│   ├── project.properties            Java 26 and gui.LoginForm settings
│   ├── project.xml                   NetBeans project metadata
│   └── build-impl.xml                Generated Ant build targets
├── src/
│   ├── FileManager.java              Unused default-package stub
│   ├── TestLogin.java                Console login/menu entry point
│   ├── filehandling/FileManager.java Active text-file persistence helper
│   ├── gui/                          22 Swing/UI Java types; see class index
│   ├── model/                        14 account/domain Java types
│   └── service/                      16 business, lookup and migration classes
├── test/
│   ├── gui/ManagementFormBehaviorTest.java
│   └── service/
│       ├── DropdownAndIdGeneratorTest.java
│       └── WorkflowServicesTest.java
├── data/
│   ├── users.txt, students.txt, staff.txt
│   ├── classes.txt, bookings.txt, attendance.txt
│   ├── payments.txt, ratings.txt, equipment.txt, issues.txt
│   ├── id-sequences.txt, instructor-profiles.txt
│   └── backups/
│       ├── attendance.txt.pre-migration.bak
│       ├── classes.txt.pre-migration.bak
│       ├── issues.txt.pre-migration.bak
│       └── ratings.txt.pre-migration.bak
├── docs/
│   ├── SDAMS_Documentation.docx       Assignment/reference document
│   ├── SDAMS_CODEBASE_ANALYSIS.md     This source-based analysis
│   ├── SDAMS_CLASS_INDEX.md           Full Java type inventory
│   ├── SDAMS_REQUIREMENT_MATRIX.md    Rubric and defect matrix
│   ├── SDAMS_Final_Code_Analysis.md   Older report; contains stale claims
│   ├── SDAMS_FINAL_SUBMISSION_READINESS.md
│   ├── SDAMS_GUI_UX_AND_SUBMISSION_REVIEW.md
│   ├── SDAMS_UNIVERSITY_PROJECT_UPGRADE_PLAN.md
│   └── generate_code_analysis_pdf.ps1  Existing PDF generator; not run
├── README.md
├── DATA_SCHEMA.md                    Older schema; contradicted by current source
├── DATA_MIGRATION_NOTES.md            Older migration summary; contradicted by current source
├── REQUIREMENT_TRACEABILITY.md        Prior source/rubric report; not current authority
├── FINAL_IMPLEMENTATION_STATUS.md
├── TEST_RESULTS.md
├── SCREENSHOT_CHECKLIST.md
├── DEMO_CREDENTIALS.md
├── CHANGELOG.md
└── SDAMS_Final_Code_Analysis.pdf      Pre-existing binary; not regenerated
```

## 4. Complete Java class inventory

The one-row-per-named-type inventory, source paths, method summaries, dependencies and classifications is in [SDAMS_CLASS_INDEX.md](SDAMS_CLASS_INDEX.md). It covers all 55 production Java files, all 3 test files and the nested `DropdownService.ClassRecord`. The class index distinguishes Active, Partial, Empty placeholder, Legacy, Duplicate, Unused and Unclear.

## 5. Detailed class analysis

The class index is the compact per-class reference. Important cross-cutting details:

| Class | Purpose, fields/data and direct path | Validation/error behavior and limitations |
|---|---|---|
| `gui.LoginForm` | Username/password controls, login guard, dashboard routing; constructor calls `DataMigrationService.migrateLegacyFiles()`, then `UserService.login()` and opens one of six dashboards. Reads users indirectly. | Requires non-empty fields; generic invalid message and clears password. It does not catch migration or user-file exceptions escaping the service boundary. The login constructor has data-write side effects before authentication. |
| `service.UserService` | `login(username,password)` reads `users.txt` through `FileManager.readUsers()` and returns the first matching `User`. | Compares trimmed plaintext values. `readUsers()` catches broadly and returns a possibly partial/empty list, so an I/O failure can look like invalid credentials. No lockout, hash, session, or service authorization. |
| `service.DataMigrationService` | `migrateLegacyFiles()` reads `classes`, `ratings`, `attendance`, `issues`, `users`, `bookings`; migrates four schemas, backs up changed files, seeds relative schedules and class-linked demo records. | UTF-8, staged replacement and atomic move fallback. It catches `IOException` and throws `IllegalStateException`; caller is the login constructor. It also creates backups and can modify multiple files before login. No cross-file transaction/rollback. |
| `service.IdGenerator` | `nextId(prefix)`, `commitId(prefix,id)`; reads `users`, `classes`, `equipment`, `issues`, `id-sequences`; atomically rewrites sequence ledger. | Validates 1–6 ASCII letters and numeric suffix, checks existing IDs before commit; malformed ledger rows are skipped. `nextId` is a preview, not a reservation. `synchronized` only coordinates threads in one JVM, not multiple processes. |
| `service.DropdownService` | Reads users/classes/bookings/ratings/equipment/instructor profiles and maps records into `ComboItem` IDs plus display labels and typed `ClassSchedule`. | Uses UTF-8, `split(",",-1)`, required-field and date/duration/capacity checks; lookup failures generally throw `IllegalStateException`/`IllegalArgumentException`. Several legacy rows are deliberately tolerated. Active booking is treated as rating eligibility even if the session is future. |
| `service.InstructorService` | Logged-in instructor ID; create/list/search/update/reschedule/cancel/complete schedules; conflict checks; counts active bookings; issue report. Reads/writes classes and bookings, delegates issues. | Catalogue, date window, 30-minute slots, duration, capacity, location and overlap rules. Malformed schedule rows are silently excluded by `readSchedules`; issue reporting exposes only a basic form. |
| `service.AttendanceService` | Record/correct/list attendance; percentages; eligibility. Uses `DropdownService`, `FileManager`, and `attendance.txt`. | Status in Present/Absent/Late; date/class equality, active booking and duplicate checks for add. Legacy rows may lack class ID; malformed dates skipped in views. Corrections use staged atomic replacement. |
| `service.FacilitiesService` | Equipment add/list and issue add/read/filter/update/delete; parses 2/10/13-column legacy/current issue forms; writes current 13-column issue records. | Validates categories, priority/status, delimiter, date, assigned officer/equipment, resolution notes/date. Issue rewrite uses temporary file and atomic move fallback. No equipment quantities or equipment CRUD beyond add. |
| `service.BookingService` | Resolves student ID/username using user records; books future scheduled classes and changes active booking status to Cancelled. | Checks active duplicate and date/status; no capacity check, transaction, or booking ID. Booking read exceptions are caught and returned as `false`, hiding the underlying cause. |
| `service.PaymentService` | Add/read/export/delete `studentId,amount,date`; CSV export through `FileManager`. | GUI service add validates student, positive `BigDecimal` (at most two meaningful fractional places) and ISO date. `readPayments()` returns empty on any exception. Delete atomically removes the first matching student/amount/date triple; identical duplicate rows cannot be distinguished. |
| `service.StudentService` | Student account CRUD in `users.txt`; class-linked rating save; legacy console operations. | GUI/service methods check required values, duplicates, commas/newlines, role and rating eligibility. Console overloads do not consistently reuse those checks and include direct writes with success text independent of write result. Delete does not cascade. |
| `gui.FacilityIssueDialog` | Search/filter issue table, editor, create/update/delete, equipment/assignee selectors. Issue ID, reporter ID/name and reported date are read-only; `convertRowIndexToModel()` maps filtered selection. | User messages follow service result. Resolved status requires notes/date and confirmation; values update only on success. Current reporter identity for a facilities-created issue is a generic text value, not bound to logged-in identity. |
| `gui.InstructorScheduleCreateDialog` / `gui.InstructorScheduleDialog` | Separate create and manage dialogs. Create assigns the service's current instructor and uses generated preview ID; manage has search/status/discipline/date filters, details, update/reschedule and cancel. | Forms validate slots/capacity/location and show active-booking warning. Create and manage are not duplicate GUIs. Cancelled schedules remain persisted but disappear from future booking options. |
| `gui.AttendanceOfficerDashboard` / `gui.AttendanceTableDialog` | Dashboard class-first recording, recent table; table dialog adds filters, correction, and summaries. | Class selector drives active-booked student selector; save repeats eligibility/duplicate validation in service. The dashboard's `countStatus` helper silently ignores read errors; `AttendanceTableDialog` reports invalid specific date. |

### Error behavior that materially affects all classes

- `filehandling.FileManager.readUsers()` uses `split(",")`, indexes five fields without checking row length, catches `Exception`, prints an error/stack trace, and returns records parsed before failure.
- `FileManager.overwriteUsers()` and `updateBookingStatus()` truncate/rewrite directly, not through a temporary replacement. A process or disk failure can leave a partial file.
- Other code mixes default-charset `FileReader`/`FileWriter` with explicit UTF-8 NIO.
- Some readers skip malformed rows (`InstructorService.readSchedules`, `AttendanceService.getAttendance`, `RatingService.getRatings`); others throw, and some GUI stat helpers swallow errors and display zero.
- GUI/service write methods often return booleans. A few old console flows ignore those results and still print success.

## 6. Inheritance and OOP inventory

| Concept | Classes / methods | Actual implementation | Limitation |
|---|---|---|---|
| Inheritance | `Administrator`, `Manager`, `Student`, `Instructor`, `AttendanceOfficer`, `FacilitiesOfficer` extend `User` | Six role subclasses declare additional role fields. | Active authentication constructs `User`, not the subclasses; fields are not integrated with file loading or persistence. |
| GUI inheritance | Swing forms extend `JFrame` or `JDialog` | Standard window hierarchy. | Not domain-role polymorphism. |
| Abstract class / interface | No project-defined abstract class or interface found | Anonymous Swing models/listeners implement or override library contracts. | No shared role interface. |
| Overrides | Anonymous `DefaultTableModel.isCellEditable`; renderers/listeners in GUI | Read-only tables and custom cell rendering/focus behavior. | Repeated per form, not a domain abstraction. |
| Overloads | `InstructorService.createSchedule`, `FacilitiesService.addIssue/getIssues`, `ClassSchedule` and `FacilityIssue` constructors | Supports legacy/shorter call paths and expanded records. | Compatibility overloads can retain older validation and semantics. |
| Encapsulation | `User` private mutable account fields; immutable `ClassSchedule`, `Attendance`, `Rating`, `FacilityIssue` fields | Access through getters/setters or getters. | Role subclasses have private fields without accessors/behavior; many persisted records still use `String[]`/CSV strings. |
| Service abstraction | `UserService`, `BookingService`, etc. | Some workflows centralize validation and file operations. | GUI and services also read files directly; no repository/transaction boundary. |
| Associations | `User` IDs appear in booking, attendance, payment, rating, issue and schedule records; `ClassSchedule` stores instructor ID | References are encoded as strings and resolved by `DropdownService`. | No object graph, referential integrity enforcement across all writers, or cascading delete. |
| Composition / aggregation | Swing forms hold service instances; `InstructorMenuForm` holds `User` and `InstructorService` | UI ownership/association exists. | No meaningful domain composition or aggregation implementation found. |
| Placeholders / string records | `Booking`, `Equipment`, `Payment` are empty; legacy CSV record manipulation remains common | `ClassSchedule`, `Attendance`, `Rating`, `FacilityIssue` are typed in newer services. | Most records are still comma strings; active equipment/payment/booking paths do not use full domain objects. |

## 7. Application entry points and navigation

**Configured entry:** `gui.LoginForm.main()`. Alternative entry points include each dashboard's `main()` and default-package `TestLogin.main()`. `MenuRouter.route(User)` is the legacy console router and is not the configured Swing entry.

```text
LoginForm constructor
  → DataMigrationService.migrateLegacyFiles()
LoginForm.authenticateAndOpenDashboard()
  → UserService.login(username, password)
  → FileManager.readUsers() → data/users.txt
  → User role string
  → createDashboard(User) → role JFrame
  → show success dialog → show dashboard → dispose login window
```

| Behavior | Source-verified result |
|---|---|
| Successful login | `LoginForm.authenticateAndOpenDashboard()` shows `Login successful. Welcome, <name> - <role>.` before making dashboard visible. |
| Invalid credentials | Shows generic `Invalid username or password.`, retains login form and clears password. |
| Empty fields | Shows `Please enter username and password.`; does not call service. |
| Unknown role | `createDashboard` returns `null`, error shown, password cleared. |
| Role routes | Manager → `ManagerMenuForm`; Administrator → `AdminMenuForm`; Student → `StudentMenuForm(user)`; Instructor → `InstructorMenuForm(user)`; Attendance Officer → `AttendanceOfficerDashboard`; Facilities Officer → `FacilitiesMenuForm`. Both compact and spaced officer role strings are accepted. |
| Login re-entry | Each dashboard logout prompts, constructs a new `LoginForm`, then disposes itself. This reruns migration/seeding. |
| Window disposal | Dashboard constructors use `EXIT_ON_CLOSE`; dialogs and management subforms generally use `DISPOSE_ON_CLOSE`. |
| Multiple dashboards | A single login click is guarded with `loginInProgress` and disabled button, then login disposes. Separate manually launched login windows remain possible; this was not runtime-tested. |
| Alternate attendance UI | `AttendanceMenuForm` exists and has a `main()`, but normal login routes to the newer `AttendanceOfficerDashboard`. |
| Console routing | `TestLogin` authenticates then calls `MenuRouter.route`; console operations are not a protected alternative authorization mechanism. |

## 8. GUI inventory

Full class paths and classifications are in the class index. The current forms and source-visible controls:

| GUI class | Role / purpose | Main controls and table | Search / selection / IDs |
|---|---|---|---|
| `gui.LoginForm` | Shared authentication | Username, password, Login, Exit | No table/dropdowns; role routes in §7 |
| `gui.ManagerMenuForm` | Manager overview | Manage Administrators, View Staff, Reports; KPI cards and recent payments | No search; reads users/payments directly |
| `gui.AdminManagementForm` | Manager administrator CRUD | ID, name, username, password; Add/Update/Delete/Clear/View All/Back; table ID/name/username | Live literal case-insensitive search; selects first filtered result; generated ID read-only; password field blank on selection |
| `gui.ReportsForm` | Manager revenue/staff summaries | Revenue Report, Staff Report, Export Payments CSV, Back; report/value table | No period/date filters |
| `gui.StaffViewForm` | Manager/admin staff listing | Search, Refresh, Back; ID/name/username/role table | Live all-visible-column search; first result selected; no role filter |
| `gui.AdminMenuForm` | Administrator overview | Manage Students, Payments, View Staff; KPIs/recent payments | No search |
| `gui.StudentManagementForm` | Admin student CRUD | ID/name/username/password; Add/Update/Delete/Clear/View All/Back; ID/name/username table | Live search, first result, view/model conversion; ID read-only; new ID preview cycle |
| `gui.PaymentManagementForm` | Admin payment create/delete | Student dropdown, amount, ISO date; Add/Delete/Clear/View All/Back; student ID/name/amount/date table | Live table search; selection fills form; dropdown loads on construction/window activation/View All; no payment ID |
| `gui.StudentMenuForm` | Student operations | Available Classes, Book, My Bookings, Cancel Booking, Payments, Submit Rating, Attendance History, Logout | Dropdowns as in §10; no student payment-entry or reschedule screen |
| `gui.InstructorMenuForm` | Instructor overview/navigation | Create Schedule, View Schedule, Report Issue, View Ratings, Logout; upcoming schedule table | Uses logged-in user ID; schedule/rating dialogs below |
| `gui.InstructorScheduleCreateDialog` | Create schedule | Discipline/class/date/time/duration/capacity/location, generated class ID, readonly instructor identity; Create/Clear/Cancel | Dependent discipline→class, date/duration→available time; ID preview and post-save refresh |
| `gui.InstructorScheduleDialog` | View/manage schedules | Table ID/name/discipline/instructor/date/start/end/capacity/location/status; details; Update/Reschedule, Cancel, Clear, Back | Live all-column search, status/discipline/date filters, first row selection; model/view conversion; class ID read-only |
| `gui.InstructorRatingDialog` | Instructor ratings | Student/class/discipline/date/time/score/submitted table; filter, Close | Live literal case-insensitive filter; count/average of visible results |
| `gui.AttendanceOfficerDashboard` | Attendance officer overview/create | Class dropdown drives booked-student dropdown; status; Save/Cancel; recent attendance | Dashboard counts and latest records; no dashboard search |
| `gui.AttendanceTableDialog` | Officer attendance review/correction; student read-only history variant | Search, student/class/date/status filters; Record/Correct/Close (officer only) | Search across visible values; date range filter; first rows not auto-selected by search; `convertRowIndexToModel()` used for correction |
| `gui.AttendanceMenuForm` | Legacy attendance dashboard | Attendance Records, Logout; count card | Not the login-routed dashboard; no record button |
| `gui.FacilitiesMenuForm` | Facilities overview | Equipment, Add Equipment, Facility Issues, Logout; equipment and open-issue cards/recent table | Equipment is name/ID view; new equipment ID readonly |
| `gui.FacilityIssueDialog` | Facilities issue CRUD | New Issue, Create/Update, Delete, Clear, Close; issue table/editor | Live search/status/category/priority/reporter filters; hidden issue ID key; row selection uses model conversion; fields and resolution validation in §15 |
| `gui.FileTableForm` | Generic file table | Read-only table, Search | Live search; class and legacy attendance field mapping. No call site found; `InstructorMenuForm.showRecords()` helper that would create it is itself unused. |
| `gui.UiTheme` | Shared visual and file-backed dashboard helpers | Button sizing, colors, layout cards, table style, count/revenue helpers | `createLargeNavigationButton` measures label; `setActionButtonSize` measures button text |
| `gui.ComboItem` | Dropdown item | Immutable `id`, display text; `toString()` returns display string | UI selection stores ID separately from label |
| `gui.FormMode` | CRUD mode enum | `ADD`, `EDIT`, `VIEW` | `VIEW` is declared but management forms use ADD/EDIT |

### GUI behavior checks required by the request

| Check | Source finding |
|---|---|
| Search buttons removed where live search exists | Student, admin, payment, staff, issue, schedule, rating and attendance screens use document listeners. No obsolete Search button was found in those forms. |
| Immediate filtering | `DocumentListener` callbacks update `TableRowSorter` or service-backed rows. |
| First result selected | Account forms, staff, payments (non-empty query), issue, schedule, `FileTableForm` select/scroll first result. Attendance and instructor ratings filter without selecting first result. |
| Model/view conversion | Used where selected rows are mapped in account CRUD, payment deletion/population, issue editor, schedule editor, attendance correction. |
| Clear and generated IDs | Account Clear generates a new preview only when leaving EDIT; repeated Clear while ADD reuses current preview. Schedule Create clear resets form but retains preview. Issue Clear clears ID; only New Issue asks generator. |
| Read-only IDs | Student/admin, issue, schedule IDs are set non-editable. Equipment add ID readonly. Payment/booking/attendance/rating have no own generated ID. |
| Dropdown stores key vs label | `ComboItem` carries `id` and `displayText`; service/UI flows persist `getId()`, not rendered `toString()`, for classes/students/equipment/officers. |
| Create vs manage schedules | Distinct `InstructorScheduleCreateDialog` and `InstructorScheduleDialog`; create does not open the management workflow. |
| Empty states and read errors | Most dialogs show placeholders/messages; some dashboard helper counts swallow exceptions and display zero. See §18. |

## 9. Dropdown inventory

See the detailed loader/schema/refresh/empty-state analysis below. Each `ComboItem` has a display string and a separate persisted ID.

| Form / dropdown | Display and stored value | Loader/filter/refresh | Empty/error behavior |
|---|---|---|---|
| Student → Book class | class name, formatted date/time, optionally instructor; stores class ID | `getFutureClassOptions()`: `classes.txt`, future datetime and `Scheduled`, sorted by datetime; loaded when dialog opens | Placeholder; disabled when none; error dialog on lookup failure |
| Student → Cancel booking | class details; class ID | `getActiveBookingOptions(studentId)`: latest active-booking relation, deduplicated by class and sorted | Placeholder and disabled when empty; active booking can remain for past/cancelled schedule |
| Student → Rating | instructor name, class, formatted datetime; stores class ID; service resolves instructor ID | `getEligibleRatingOptions(studentId)`: active `Booked` rows, linked instructor, not cancelled/already rated; sorted | Placeholder, explanatory labels and disabled submit if empty; load errors shown |
| Administrator → payment student | student name; stores user ID | `getStudentOptions()`, `users.txt` Student role, deduplicated and sorted; load at construction, window activation, View All | Placeholder, disabled if empty; caught lookup exception shown in label |
| Attendance officer → class | class display; class ID | `getScheduledClassOptions()`: excludes Cancelled only, includes Completed; loaded when recording dialog opens | Placeholder/disabled if no non-cancelled classes |
| Attendance officer → booked student | student name; student ID | `getBookedStudentOptions(classId)`, only latest booking status Booked; refreshes on class change | Placeholder; disabled if no active booking; message shown |
| Attendance status | Present/Absent/Late | Static list | First item defaults Present |
| Attendance table → student/class/status/date | Student name+ID; class text+ID; statuses; All dates/week/month/specific date | `getStudentOptions`, `getAttendanceClassOptions` (all classes), static status/period; constructor; reload on filters | “All…” options; student dropdown omitted for student view; specific date disabled unless selected |
| Facility issue → equipment / assignee | equipment name; stores equipment ID. officer name; stores officer ID | `getEquipmentOptions` from 2-column equipment; `getFacilitiesOfficerOptions` from users role; populated once dialog builds | “No related equipment”/“Unassigned”; stale options if data changes while dialog remains open |
| Facility issue → category/priority/status | static category `Equipment,Safety,Cleaning,Electrical,Plumbing,Structural,Other`; priority `Low,Medium,High,Critical`; status `Open,In Progress,Resolved` | Static; filters also include All options and reporter names collected from issues on reload | Defaults Other/Medium/Open for new issue; “All…” defaults filters |
| Instructor create → discipline/class | one of 7 catalogue disciplines; class-name records matching selected discipline | `ClassCatalogue`; class options rebuilt on discipline change | Defaults first discipline; catalogue guarantees choices |
| Instructor create → date/time/duration | today through +7 days; time slots 30-minute starts; duration 30/60/90/120 | `InstructorService.getAvailableSlots`, refreshed by date/class/duration | Availability label; no slot means create unavailable |
| Instructor manage → filters/editor | status, discipline, dates; editor class/date/time/duration | Status and catalogue static; date filter from current instructor schedules; editor time options recomputed | “All…” defaults; no matching rows message |
| Staff role selection | Not found | No staff-account CRUD or role selector | No dropdown to load |

`DropdownService.readRecords()` expects UTF-8, comma-delimited, no header, minimum fields per file and non-empty required fields (with a narrow allowance for unresolved rating class IDs). It throws an explicit `IllegalStateException` for read/shape/date failures; it does not quietly return an empty list. Equipment and classes are sorted case-insensitively by rendered label or chronologically as applicable. Student, rating and booking lists deduplicate by IDs where the service uses maps; bookings use latest row semantics only in `getBookedStudentOptions` and active selection. All dropdowns are loaded on form/dialog open or by their listed event; no shared periodic refresh exists.

## 10. Automatic ID generation

`service.IdGenerator.nextId(prefix)` previews the next high-water ID by scanning `data/id-sequences.txt` and first fields in `users.txt`, `classes.txt`, `equipment.txt`, `issues.txt`. `commitId(prefix,id)` validates prefix/suffix, rechecks existence and writes the ledger by staged UTF-8 replacement. Current normal prefixes: `ADM`, `S`, `CLS`, `E`, `I`. A legacy `InstructorService.createSchedule(String classId, String className, String date, String time)` can commit prefix `C` when the service has no instructor ID.

| Entity/form | Prefix | Generated when | Editable | Commit / risk |
|---|---|---|---|---|
| Administrator `AdminManagementForm` | `ADM` | Form enters ADD cycle; after add/delete; Clear from EDIT | No | `ManagerService.addAdministrator()` calls `commitId` immediately before append. Preview is not reserved; concurrent forms/processes can preview same ID. |
| Student `StudentManagementForm` | `S` | Form enters ADD cycle; after add/delete; Clear from EDIT | No | `StudentService.addStudent()` commits before append. |
| Schedule `InstructorScheduleCreateDialog` | `CLS` | Constructor; after successful create | No | `InstructorService.createSchedule` commits before append; Clear retains preview. |
| Equipment `FacilitiesMenuForm` | `E` | Add Equipment dialog opens | No | Facilities service commits before append. |
| Facility issue `FacilityIssueDialog` / instructor report | `I` | New Issue action / report form opens | No | Facility service commits before append; Clear in issue editor does not generate another. |
| Console/legacy class | `CLS` or `C` | Console service path | N/A | `C` only when instructor service has no ID; nonstandard path. |

Suffixes parse as integer digits; malformed suffixes return zero and are ignored. Sequence-file malformed lines are skipped. Deleting a record does not lower the high-water mark, so deleted IDs are not reused under normal ledger operation. `nextId` itself does not reserve; Save performs existence/sequence recheck. An ID can be consumed before a failed record append, leaving a gap. `commitId` is synchronized within one JVM only; recheck and record write are not a single cross-process transaction.

## 11. Live search and table filtering

| Form | Implementation / fields | Auto-select / form mapping | Known limit |
|---|---|---|---|
| `AdminManagementForm` | TableRowSorter; case-insensitive literal regex over ID/name/username | First match selected/scrolled; table listener converts view→model and fills edit form | Empty search resets form to ADD and preview ID |
| `StudentManagementForm` | Same across ID/name/username | Same | No name/username exact-match operation beyond filtering |
| `PaymentManagementForm` | Same across student ID/name/amount/date | First result selected for non-empty query; selection converts view→model and fills fields | Deletion key has no payment ID; indistinguishable duplicate triples |
| `StaffViewForm` | Same across ID/name/username/role | First result selected/scrolled | No role/name filter control |
| `FacilityIssueDialog` | Case-insensitive literal regex over all model columns, plus status/category/priority/reporter exact filters | First visible result selected/scrolled; converts view→model | Selection changes can repopulate the editor; filter reloads reporter list |
| `InstructorScheduleDialog` | All displayed columns plus exact status/discipline/date | First visible result; converts view→model | Own schedules only; past/out-of-window rows are viewable but not editable |
| `InstructorRatingDialog` | Service instructor scope; literal case-insensitive filter over displayed table | No auto-selection | Filtered average/count uses current visible rows |
| `AttendanceTableDialog` | Literal regex across seven visible columns; status/date/student/class filters | No auto-selection; correction converts view→model | Search changes filter and summary only |
| `FileTableForm` | TableRowSorter, literal case-insensitive regex on loaded rows | First visible row selected/scrolled | No call site found; generic mapping is lossy when supplied columns do not match schema |

There are no Search buttons in these live-search forms. Search is substring-based, case-insensitive and `Pattern.quote` protects regex metacharacters. No exact-match-only search behavior was found. Rows are read into a table at form initialization/reload; search does not live-read the backing file on every keystroke.

## 12. Role-by-role workflow analysis

### Manager

**Available operations:** administrator CRUD; staff listing/search; aggregate revenue/staff report; payment CSV export; dashboard counts/recent payments.

| Workflow | GUI → event → service → persistence | Validation/result/refresh |
|---|---|---|
| Administrator add/update/delete | `AdminManagementForm.addAdministrator/updateAdministrator/deleteAdministrator` → `ManagerService.addAdministrator/updateAdministrator/deleteAdministrator` → `FileManager.saveUser/overwriteUsers` → `users.txt` | Add requires readonly proposed ID, name, username, password; duplicate ID/username rejected; update blank password retains prior; delete confirms. GUI shows success only on true result and reloads table. |
| Staff search/list | `ManagerMenuForm` → `StaffViewForm.loadStaff/filterStaff` → `FileManager.readUsers()` → `users.txt` | Search across visible columns; includes all non-student role records; view-only. |
| Reports/export | `ReportsForm.showRevenueReport/showStaffReport/exportPaymentsCsv` → `UiTheme` helpers / `PaymentService.exportPaymentsCsv` → `payments.txt` → `reports/payments_report.csv` | All-time revenue and mean only; staff totals; no date period or registration counts. CSV success only after boolean write. |

**Access control:** login routes Manager to dashboard, but manager service methods do not check actor identity/role. Console `MenuRouter` also routes by user role string.

**Partial/missing:** no staff filtering widgets, revenue periods, class registration totals, password security, or protected manager-only service API.

### Administrator

**Available operations:** student CRUD; payment add, list/search, delete one selected transaction; view staff; dashboard totals/recent payments.

| Workflow | GUI → event → service → persistence | Validation/result/refresh |
|---|---|---|
| Student CRUD | `StudentManagementForm` → `StudentService.addStudent/updateStudent/deleteStudent` → `FileManager` → `users.txt` | Add validates required fields, unique ID/username and comma/newline exclusion; update keeps blank password; deletion confirmation; table reloads after success. No cascade to related files or sync to `students.txt`. |
| Payment create/delete | `PaymentManagementForm.addPayment/deletePayment` → `PaymentService.addPayment/deletePayment` → `FileManager` or atomic NIO rewrite → `payments.txt` | Dropdown resolves student ID; amount positive `BigDecimal`, max 2 meaningful decimals, date parses ISO; delete confirmation and removes first exact student/amount/date match; table reload. |
| Staff view | `AdminMenuForm` → `StaffViewForm` → `FileManager.readUsers()` | Search only; no staff CRUD. |

**Access control:** role dashboard only; no service authorization.

**Partial/missing:** no instructor or facilities-officer CRUD, payment ID, monthly/yearly payment filters, or student self-payment entry.

### Student

**Available operations:** future class list, booking, booking history, cancellation, personal payment history, rating submission, attendance history.

| Workflow | GUI → event → service → persistence | Validation/result/refresh |
|---|---|---|
| Booking | `StudentMenuForm.showBookingDialog` → `BookingService.bookClass` → `FileManager.saveBooking` → `bookings.txt` | Future scheduled classes displayed as `ComboItem`; service checks student account, class scheduled/future, duplicate active booking. No capacity check. Success refreshes dashboard. |
| Cancellation | `showCancelBookingDialog` → `BookingService.cancelBooking` → `FileManager.updateBookingStatus` → `bookings.txt` | Active booking dropdown, confirm, update status to Cancelled; history retained; dashboard refreshed. |
| Payment history | `showPayments` → `PaymentService.readPayments` → `payments.txt` | Filters on current user ID; view-only. |
| Rating | `showRatingDialog` → `DropdownService.getEligibleRatingOptions` → `StudentService.submitRating` → `FileManager.saveRating` → `ratings.txt` | Dropdown only shows active booked, assigned, non-cancelled, not-already-rated class. Value 1–5. It does not require class completed/attendance, so future class can qualify. |
| Attendance history | `AttendanceTableDialog(studentId,true)` → `AttendanceService.getAttendance/weeklyPercentage/monthlyPercentage` → `attendance.txt` | Read-only, student constrained by passed ID; runtime role/access not verified. |

**Access control:** current `User` passed into the UI; service methods accept IDs and do not authenticate the caller.

**Partial/missing:** no class reschedule or student payment entry; no rating history screen. No booking capacity enforcement.

### Instructor

**Available operations:** create schedule; view/manage own schedules; report facility issue; view instructor-scoped ratings and mean.

| Workflow | GUI → event → service → persistence | Validation/result/refresh |
|---|---|---|
| Create schedule | `InstructorMenuForm.openScheduleCreator` → `InstructorScheduleCreateDialog.createSchedule` → `InstructorService.createSchedule` → append `classes.txt` | Class catalogue, 7-day window, slot/time/duration/closing, positive capacity, valid location and same-instructor overlap checks; generated class ID; success refreshes upcoming list. |
| Manage schedules | `openScheduleManager` → `InstructorScheduleDialog` → `listSchedules/searchSchedules/updateSchedule/reschedule/cancelSchedule` → atomic replace `classes.txt` | Filters, readonly ID, owner check, scheduled-only mutation, conflict checks; active booking warning and cancel confirmation. Cancel preserves row with `Cancelled` status. |
| Ratings | `InstructorRatingDialog` → `RatingService.getRatings/average` → `ratings.txt` plus user/class lookups | Instructor-scoped, searchable, newest first; average/count applies to visible filtered entries. Legacy unlinked class displayed unresolved. |
| Issue report | `InstructorMenuForm.reportIssue` → `InstructorService.reportIssue` → `FacilitiesService.addIssue` → `issues.txt` | Generated issue ID, description only; default Other/Medium, instructor name, current date, no equipment/location/assignment input. |

**Access control:** service filters owner ID from constructor argument; callers can instantiate with arbitrary ID and this is not authenticated in service.

**Partial/missing:** issue reporter cannot edit their reports from instructor menu; no instructor profile CRUD; no completed-session rating details beyond existing rating table.

### Attendance Officer

**Available operations:** class-first attendance recording; browse/filter/correct attendance; status counts and recent rows.

| Workflow | GUI → event → service → persistence | Validation/result/refresh |
|---|---|---|
| Record | `AttendanceOfficerDashboard.showRecordDialog` / `AttendanceTableDialog.recordAttendance` → `AttendanceService.recordAttendance` → `FileManager.saveAttendance` → `attendance.txt` | Class choice, then active-booked student; session date from class; status Present/Absent/Late; service checks date/class, cancelled status, booking eligibility and duplicate. |
| Review/correct | `AttendanceTableDialog.reload/correctSelected` → `AttendanceService.getAttendance/correctAttendance` → staged file replacement | Filters by student/class/week/month/date/status, text search; correction status selection; legacy unresolved records cannot be corrected. |
| Summary | `AttendanceTableDialog.updateSummary` and dashboard cards | Percentages treat Late as attended; dashboard counts raw records/statuses. |

**Access control:** routing only; services accept any IDs.

**Partial/missing:** no exportable attendance report or officer-specific service authorization. Some dashboard reads silently fail to zero.

### Facilities Officer

**Available operations:** equipment add/view; full issue list/filter/create/update/delete; assignment, status, resolution.

| Workflow | GUI → event → service → persistence | Validation/result/refresh |
|---|---|---|
| Equipment | `FacilitiesMenuForm.showAddEquipmentDialog/showEquipmentRecords` → `FacilitiesService.addEquipment` → `FileManager.saveEquipment` → `equipment.txt` | Generated readonly E ID, unique ID and delimiter checks, name required. Success refreshes overview. |
| Issues | `FacilityIssueDialog` actions → `FacilitiesService.addIssue/getIssues/updateIssue/deleteIssue` → `FileManager.saveIssue` or staged issue rewrite → `issues.txt` | Current schema supports category, equipment, location, priority, reporter, status, assignee, resolution notes/date; requires valid enums, date, delimiter-free values, valid references and resolved-state evidence. Table reloads after save/delete. |

**Access control:** dashboard route only; issue service accepts arbitrary reporter strings and no actor parameter.

**Partial/missing:** equipment does not support quantity, condition, location, reorder level, edit/delete, or stock report. Issue updates preserve reporter and reported date as audit fields.

## 13. File persistence analysis

All current files are headerless comma-delimited rows. There is no CSV quoting/escape protocol. Most new NIO paths use UTF-8; `FileManager` and some GUI/legacy services use the platform default charset. Paths are relative to process working directory. Counts below are records observed in checked-in files; no record contents or credentials are reproduced.

| File | Current field order / rows | Readers and writers | Validation / integrity |
|---|---|---|---|
| `data/users.txt` (31) | `userId,username,password,name,role` (5) | `FileManager.readUsers/saveUser/overwriteUsers`; login and role lookups | Plaintext passwords; append and direct full rewrite; username uniqueness checked in account CRUD but no global schema migration. |
| `data/students.txt` (20) | `studentId,username,password,name,role` (5) | Duplicate snapshot; current Student/Attendance paths primarily read `users.txt` | No demonstrated synchronization; may go stale after CRUD. |
| `data/staff.txt` (11) | `userId,username,password,name,role` (5) | Duplicate snapshot; current staff GUIs read `users.txt` | No demonstrated synchronization. |
| `data/classes.txt` (35) | `classId,className,date,startTime,instructorId,durationMinutes,status,capacity,location` (9) | Migration, dropdown, instructor service/dialogs, dashboards; append or atomic replace | Four-field checked-in legacy backup; date/time and schedule checks vary by reader. |
| `data/bookings.txt` (50) | `studentId,classId,status` (3) | Booking/dropdown/instructor/migration/student UI; append or direct rewrite on cancellation | No booking ID or timestamp; references may orphan; no capacity enforcement. |
| `data/attendance.txt` (30) | `studentId,classId,date,status,recordedAt` (5) | Attendance service, dropdown/migration/dashboard | Legacy backup has 3 fields; parser also supports 4-column intermediate. Add checks booking and class date; list skips malformed rows. |
| `data/payments.txt` (20) | `studentId,amount,date` (3) | Payment service/forms/reports/student UI; append, atomic deletion, CSV export | No transaction ID/currency; service add validates positive amount and date, legacy console add bypasses service validation. |
| `data/ratings.txt` (25) | `studentId,instructorId,classId,rating,ratedAt` (5) | Rating/dropdown/student/instructor/migration | 3-field backup and parser accepts legacy 3/4/5 forms; no comment or rating ID. |
| `data/equipment.txt` (15) | `equipmentId,name` (2) | Dropdown/facilities service/UI; append | No count, status, condition, location or reorder level. |
| `data/issues.txt` (10) | `issueId,reporterId,reportedBy,category,description,equipmentId,location,priority,reportedDate,status,assignedTo,resolutionNotes,resolvedDate` (13) | FacilitiesService/dialogs, instructor service, migration | 2-column backup; parser supports legacy and 10+; rewrites atomic where supported. |
| `data/id-sequences.txt` (6) | `prefix,highestReservedNumber` (2) | `IdGenerator` | Malformed lines ignored; ledger rewrite staged/atomic; gaps permitted. |
| `data/instructor-profiles.txt` (3) | `instructorId,specialisation` (2) | `DropdownService.getInstructorSpecialisation` | Missing profile/file maps to “Not specified”; no CRUD UI found. |
| `data/backups/attendance.txt.pre-migration.bak` (20) | Legacy `studentId,date,status` (3) | Backup artifact; migration preserves | Checked-in original snapshot. |
| `data/backups/classes.txt.pre-migration.bak` (20) | Legacy `classId,className,date,startTime` (4) | Backup artifact; migration preserves | Checked-in original snapshot. |
| `data/backups/issues.txt.pre-migration.bak` (10) | Legacy `issueId,description` (2) | Backup artifact; migration preserves | Checked-in original snapshot. |
| `data/backups/ratings.txt.pre-migration.bak` (20) | Legacy `studentId,instructorId,rating` (3) | Backup artifact; migration preserves | Checked-in original snapshot. |
| `reports/payments_report.csv` (not present at snapshot) | Header `Student ID,Amount,Date`; then payment rows | Created by `PaymentService.exportPaymentsCsv()` / `FileManager.writePaymentsCsv()` | UTF-8; replaces commas with spaces rather than CSV quoting; created only when export is run. |

`FileManager.readUsers()` uses `split(",")`; most current services use `split(",",-1)` to preserve trailing empty fields. No file has a header. No general escaping for commas, quotes or embedded newlines exists; only selected service methods reject delimiters. Atomic temporary replacement is used by migration, ID ledger, class updates, attendance corrections, issue updates/deletes and payment deletion. `users.txt` and booking status rewrites are direct/truncating writes. Cross-file foreign keys have no universal enforcement or cascade. Concurrent writers can race.

## 14. Facility issue schema and workflow

**Current 13 fields:** `issueId,reporterId,reportedBy,category,description,relatedEquipmentId,location,priority,reportedDate,status,assignedTo,resolutionNotes,resolvedDate`.

**Legacy support:** 2-field (`issueId,description`) checked-in backup; parser supports another legacy form of fewer than 10 columns and an intermediate 10-column form. `DataMigrationService.migrateIssues()` upgrades records to 13 columns, normalizes General/Facility→Other, Cleanliness→Cleaning, Urgent→Critical, unknown categories/priority/status to default values, and preserves issue identity/description. Current 13-column rows are passed through. Backup is made before changed file replacement. `FacilitiesService.parseIssue()` independently supports 13-, 10-, and shorter forms and normalizes legacy values at read time.

| Issue behavior | Evidence |
|---|---|
| Facilities Officer create | `FacilityIssueDialog.prepareNewIssue/saveIssue` → `FacilitiesService.addIssue`; new default Other/Medium/Open, readonly generated I ID, current date, optional equipment/assignee, default location. |
| Instructor create | `InstructorMenuForm.reportIssue` → `InstructorService.reportIssue` → issue add with Other/Medium, instructor name/current date; less expressive than facilities form. |
| Editable | Category, description, related equipment, location, priority, status, assigned facilities officer, resolution notes and resolved date. |
| Audit/read-only | Issue ID, reporter ID/name, reported date are read-only in editor. Update retains original reporter and reported date. |
| Filters/search | Status, category, priority, reporter; text searches all issue table/model columns including hidden ID. |
| Validation | Allowed category/priority/status values; comma/CR/LF prohibited in fields; reported date not future on create; resolved state requires nonblank notes and resolved date not before report date; equipment/assignee must resolve when supplied. |
| Delete/update persistence | `FacilitiesService.updateIssue/deleteIssue` read all rows, retain malformed rows, write a temp file and move with atomic fallback. |
| Refresh | After save/delete, selection restored by issue ID where it remains visible; no matches clears editor if not creating. |
| Potential display/data mismatch | Reporter and issue ID are stored in the model; issue ID and reporter ID columns are hidden/removed from visible table. Related equipment and assigned officer are displayed by resolving IDs to current names; unknown lookups fall back to IDs/“Unknown officer”. |

## 15. Instructor schedule workflow

**Create Schedule:** `InstructorMenuForm.openScheduleCreator()` opens `InstructorScheduleCreateDialog` with `InstructorService(currentInstructor.userId)`. ID is a readonly preview from `IdGenerator.nextId("CLS")`; instructor ID/name are readonly and bound to the logged-in `User`. Inputs: catalogue discipline/class, date today through +7 days, start time, duration (30/60/90/120), capacity, location. `InstructorService.isValid()` requires class catalogue membership, date window, 30-minute start increments from 07:00 through 21:30, at least 30 minutes ahead when today, duration 30–900 and divisible by 30, and end no later than 22:00. Capacity must be positive, location nonblank and delimiter-free, and same-instructor/date scheduled intervals cannot overlap. `createSchedule()` commits the ID and appends the 9-field class row. Success calls callback to refresh upcoming schedules, refreshes ID and resets fields. Existing committed class IDs are not edited.

**View/Manage Schedules:** distinct `InstructorScheduleDialog`. It lists the current instructor's schedules with ID, name, discipline, instructor display, date, start/end, capacity, location and status. Search is literal/case-insensitive; status, discipline and date filters are separate. Row selection maps view→model and fills details. Update/reschedule opens editor with same readonly ID/instructor and constrained dates/times, revalidates conflicts and fields, then `InstructorService.updateSchedule()` atomically rewrites `classes.txt`. Cancel confirms and writes `Cancelled`, retaining history; active bookings prompt before update/cancel. `getActiveBookingCount()` uses the latest status per student for the class. Completed/cancelled records cannot be edited by the service. Student future-class lookup requires Scheduled, so cancelled classes disappear from booking choices; bookings themselves remain. The two instructor buttons open separate create and manage dialogs; they do not share identical behavior.

## 16. Validation and business rules

| Feature | Rule / location | User-visible outcome / bypass |
|---|---|---|
| Login | Non-empty fields in `LoginForm.authenticateAndOpenDashboard`; plaintext equality in `UserService.login` | Empty/invalid messages; console `TestLogin` uses same service but does not invoke migration. |
| Accounts | `StudentService` / `ManagerService`: nonempty required fields, IDs/usernames unique, no CSV delimiters, role-specific user record | GUI messages reflect boolean result. Legacy console CRUD often omits validation and ignores rewrite result. |
| Schedule | `InstructorService.isValid`, overlap checks, ownership and status on update | Dialog shows invalid/conflict; public service methods have no role token. |
| Booking | `BookingService.bookClass`: student exists; class exists, future and Scheduled; active duplicate rejection | `false` merges different failures into one GUI message; capacity not enforced. |
| Cancellation | `updateBookingStatus` only changes active row to Cancelled | Confirmation in student UI; no transaction and direct rewrite. |
| Attendance | `AttendanceService.recordAttendance`: exact class date, not cancelled, student has current booked status, status allowlist, duplicate by student/class/date | GUI reports generic ineligible/duplicate; service catches some lookup errors as false. |
| Rating | `StudentService.submitRating`: known student/instructor, 1–5 integer, active eligible class/instructor match, duplicate per class or legacy instructor | Student UI displays failure; legacy console rating writer directly appends 3 columns without those checks. |
| Payment | `PaymentService.addPayment`: student exists, amount >0, at most 2 decimal places, `LocalDate` parse | GUI normalizes amount to 2 decimals; console `addPayment()` appends raw input directly. |
| Equipment | `FacilitiesService.addEquipment`: ID/name required, delimiters rejected, ID duplicate scan | GUI uses preview ID and reports result. No quantity validation exists. |
| Facility issue | `FacilitiesService` enums, required strings, no separators/newlines, valid date/references, resolved date/notes | Facility dialog returns warning/error; instructor form validates description only and uses default issue fields. |
| IDs | `IdGenerator` prefix and numeric suffix, high water, ID existence recheck | GUI IDs readonly; preview is not reserved; gap after append failure. |
| Search/dropdowns | `Pattern.quote` literal text; lookup services validate file row shape and references | Lookup exceptions sometimes displayed, sometimes swallowed by older helpers. |

## 17. Error handling and data safety

| Severity | File / method | Defect and impact | Recommended correction (not applied) |
|---|---|---|---|
| Critical | `LoginForm()` / `DataMigrationService.migrateLegacyFiles()` | Migration, backup and demo seeding run before authentication and on logout; failed startup can partially update multiple files. | Separate explicit migration from login; stage/validate whole migration set and surface a recoverable result. |
| Critical | `FileManager.readUsers()` | Broad catch around row parsing returns partial list, potentially making login/CRUD see false absence or misleading invalid credentials. | Validate rows independently and return structured read errors, not partial success. |
| High | `FileManager.overwriteUsers`, `updateBookingStatus` | Direct truncating rewrites risk partial data loss on interruption. | Write to a sibling temp file, flush/close, then atomic replace. |
| High | `StudentService.deleteStudent` | Removes only user row; leaves bookings, payments, attendance, ratings and issue references orphaned. | Define and enforce referential/cascade policy before deletion. |
| High | `BookingService.bookClass` | Does not count active bookings against `ClassSchedule.capacity`; parallel booking can overfill class. | Enforce capacity within a coordinated write transaction. |
| High | `UserService`, services generally | No service-level role/actor authorization; methods trust supplied identifiers. | Pass authenticated actor/role into service boundary and authorize there. |
| High | `users.txt` | Passwords stored and compared in plaintext; file contains credentials. | Password hashing and secret migration; never publish file values. |
| Medium | `StudentService` legacy console `submitRating/addStudent`; `PaymentService.addPayment()` | Console writers bypass GUI/service validation and may claim success without checking save result. | Route all entry paths through validated boolean-returning methods. |
| Medium | `InstructorService.readSchedules`, `AttendanceService.getAttendance`, `RatingService.getRatings` | Malformed rows are silently skipped, so UI totals omit persisted records. | Report malformed row count and provide explicit diagnostics. |
| Medium | `PaymentService.readPayments`, `UiTheme.countLines`, dashboard `countStatus` | Read errors collapse to empty/zero and can look like valid empty data. | Distinguish missing/empty/error states. |
| Medium | `IdGenerator` + writers | Preview/commit and record write are separate; synchronization is JVM-local. Concurrent processes can race. | Single lock/atomic reservation plus record write coordination. |
| Medium | CSV formats | No quoting protocol; some code replaces commas while other writers reject them or do not check. | Centralize validated CSV serialization/escaping or define strict field restrictions. |
| Low | Relative `data/...` paths | Launching from another working directory reads/writes the wrong path or appears empty. | Resolve data root from configured application location. |

No evidence of rollback across multi-file writes. Migration keeps one baseline backup and creates timestamped backups if source diverges, but there is no rollback transaction restoring all files if a later migration/seed write fails. Concurrent file modification is not coordinated outside the ID generator's in-process synchronized methods. Missing-file behavior differs: `FileManager.readUsers` prints and returns empty; `DataMigrationService.read` treats missing as empty and can create migration outputs; many NIO reads throw.

## 18. Security analysis

| Concern | Current source behavior |
|---|---|
| Password storage/display | `users.txt` stores plaintext. Password columns are excluded from account tables, and management selection does not populate password fields; passwords are not documented here. |
| Login | `UserService.login()` compares trimmed strings. No hashing, rate limit, lockout, MFA or account status. |
| Role routing | `LoginForm.createDashboard()` maps the role field to dashboard. This is UI navigation, not service authorization. |
| Service authorization | No actor/session parameter is consistently checked by services. A caller can pass student/instructor IDs. |
| Session/logout | `User` object is held by student/instructor screens; no central session object/token. Logout creates a login window and disposes dashboard. |
| Audit | Issue rows contain reporter/status/resolution fields; no general audit trail for account, booking, payment or attendance changes. |
| Input sanitization | Comma/newline checks are inconsistent. There is no general escaping; search safely quotes regex input. |
| File access | Relative `data/...` paths and local filesystem access; permissions/locking not managed. |
| Reports | Payment CSV includes student IDs and amounts; output path is relative under `reports/`. No access control at export service. |
| Demo credentials | `DEMO_CREDENTIALS.md` and `users.txt` exist. No password values are repeated in this analysis. |

## 19. Requirement implementation matrix

The detailed matrix has 34 checks and source evidence in [SDAMS_REQUIREMENT_MATRIX.md](SDAMS_REQUIREMENT_MATRIX.md). Status means source-flow assessment, not runtime certification:

| Status | Count |
|---|---:|
| Implemented (full GUI → service → persistence path found) | 17 |
| Partial | 10 |
| Not implemented | 6 |
| Unverified (runtime-only requirement) | 1 |

Existing `REQUIREMENT_TRACEABILITY.md`, `DATA_SCHEMA.md`, `DATA_MIGRATION_NOTES.md`, and older analysis reports describe earlier schemas and workflows; where they conflict, current Java source and checked-in files are authoritative.

## 20. Additional verified features

| Feature | Classes | Behavior | Limit |
|---|---|---|---|
| Relative-date demo schedule seeding | `DataMigrationService` | Maintains upcoming schedules for five catalogued disciplines and seeds class-linked demo bookings, attendance and ratings where needed. | Executed at login; modifies persisted data; depends on available instructors/students and time slots. |
| Schedule overlap/time availability | `InstructorService`, create/manage dialogs | Filters available 30-minute starts for selected duration and instructor; considers operating hours and overlapping scheduled sessions. | No cross-process lock; time dependent. |
| Class-linked attendance percentages | `AttendanceService`, `AttendanceTableDialog` | Calculates weekly/monthly percent; Late counts as attended. | Legacy rows can be unresolved; no export/report. |
| Issue lifecycle colors and resolution confirmation | `FacilityIssueDialog` | Status color, resolve confirmation, required notes/date; supports assignment and filters. | No general audit trail. |
| Safe live-search literal filtering | Multiple GUI forms | Uses `Pattern.quote` to treat special regex characters literally. | Not every table has search; filtering works on loaded rows. |
| Persistent ID high-water ledger | `IdGenerator` | Prevents normal ID reuse after record deletion, with atomic ledger replacement. | Preview not reserved; synchronization does not span processes. |
| Payment CSV export | `PaymentService`, `FileManager` | Creates report directory and writes header/data UTF-8. | Payment-only export, no periods, no proper quoted CSV for comma-containing values. |

## 21. Build and test inventory

| Item | Finding |
|---|---|
| Build commands | README documents `ant clean jar` and `ant run`; opening in NetBeans is also documented. |
| Build configuration | Ant imports NetBeans `nbproject/build-impl.xml`; source/test directories are project properties; target/source Java 26. |
| Configured application main | `gui.LoginForm` |
| Existing Java tests | `test/gui/ManagementFormBehaviorTest.java`; `test/service/DropdownAndIdGeneratorTest.java`; `test/service/WorkflowServicesTest.java` |
| Test style | Standalone `main` programs with assertions; not JUnit tests. |
| Test data side effects | `DropdownAndIdGeneratorTest` and `WorkflowServicesTest` save/overwrite/restore `data/*`; they were not run because task prohibited destructive operations. |
| Manual test records | `TEST_RESULTS.md`, `SCREENSHOT_CHECKLIST.md`; historical run results only. |
| Build run in this analysis | No. Existing `TEST_RESULTS.md` records prior `ant clean jar` success compiling 44 sources. |
| GUI run in this analysis | No. Historical report says a prior login-window smoke test succeeded; role forms remain unverified. |
| Remaining unverified | Current checkout build, all six role routes, CRUD interactions, live search/layout, migrations on non-demo data, issue/schedule/attendance/payment runtime flows, CSV output. |

## 22. Current defect and risk register

See full prioritised table in [SDAMS_REQUIREMENT_MATRIX.md](SDAMS_REQUIREMENT_MATRIX.md). Top source-confirmed defects:

1. Login construction triggers multi-file migration and demo seeding before authentication and after logout.
2. Credentials are plaintext; login equality is not password hashing.
3. There is no service-level role authorization.
4. User and booking status rewrites are non-atomic; student deletion leaves cross-file references.
5. Booking does not enforce class capacity despite capacity being stored in schedule records.

## 23. Screenshot evidence map

No screenshots were captured. The following map identifies future runtime evidence targets; expected results are source-derived and require GUI verification.

| Evidence | GUI/code | Action | Expected visible result |
|---|---|---|---|
| Login + six routes | `LoginForm` and each dashboard | Sign in with one account per role | Success message names account/role; correct dashboard |
| Invalid login | `LoginForm` | Submit invalid credential | Generic error, login remains, password cleared |
| Account CRUD + generated IDs | `AdminManagementForm`, `StudentManagementForm` | Add, edit blank password, delete; inspect records without exposing secret | Readonly IDs, search selection, persisted add/update/delete |
| Manager/staff reports | `ReportsForm`, `StaffViewForm` | Search, report, export | Totals, CSV output and staff list |
| Student selection workflow | `StudentMenuForm` | Book/cancel/rate/history | Human labels, IDs persisted, correct empty states |
| Schedule create/manage | Both instructor schedule dialogs | Create valid/overlap; edit, reschedule, cancel | Availability slots and conflict/booking warnings |
| Ratings | `InstructorRatingDialog` | Search a rating set | Student/class/date fields and filtered mean/count |
| Attendance | `AttendanceOfficerDashboard`, `AttendanceTableDialog` | Record duplicate, filter, correct, student history | Eligibility and duplicate errors, class link and summaries |
| Facility issues | `FacilityIssueDialog` | Create/edit/resolve/delete; inspect rows | 13 fields, enum filters, resolution validation |
| Equipment | `FacilitiesMenuForm` | Add/view item | Generated ID and two-field row |
| OOP evidence | `model.User`, subclasses, `ClassSchedule`, `FacilityIssue` | Inspect hierarchy/accessors | Inheritance, private state, immutable domain objects |
| Validation and live search | CRUD/search forms | Test regex punctuation, empty/no-match and invalid fields | Immediate literal filtering and specific validation outcome |
| Text-file output | Relevant `data/*.txt` files | Compare before/after in test copy | Expected comma-delimited records without credentials in screenshots |

## 24. Final summary for future AI use

### Confirmed architecture

Java 26 Swing application, NetBeans-compatible Ant build, six role strings, services mixed with direct file I/O, and relative comma-delimited files. `LoginForm` is the configured entry and invokes migration/seeding in its constructor.

### Most important classes

`gui.LoginForm`, `gui.StudentMenuForm`, `gui.InstructorMenuForm`, `gui.AttendanceOfficerDashboard`, `gui.FacilitiesMenuForm`, `gui.FacilityIssueDialog`, `gui.InstructorScheduleCreateDialog`, `gui.InstructorScheduleDialog`, `service.DataMigrationService`, `service.DropdownService`, `service.IdGenerator`, `service.InstructorService`, `service.AttendanceService`, `service.FacilitiesService`, `filehandling.FileManager`.

### Authoritative data schemas

`users`: 5; `classes`: 9; `bookings`: 3; `attendance`: 5; `payments`: 3; `ratings`: 5; `equipment`: 2; `issues`: 13; `id-sequences`: 2; `instructor-profiles`: 2. `students.txt` and `staff.txt` are duplicate snapshots. Four pre-migration backups preserve legacy class/attendance/rating/issue layouts. See §13.

### Complete workflows

Manager administrator CRUD and report/export; administrator student CRUD and payment add/search/delete; student booking/cancel/history/rating/attendance history; instructor schedule create/manage, ratings and basic issue reporting; attendance class/student recording, correction and filters; facilities issue CRUD and equipment add/view. Source-complete does not imply runtime-tested.

### Partial workflows

Staff filtering/report periods; ratings eligibility; equipment inventory; instructor issue entry; persistent IDs across processes; consistent file/error behavior; authorization/security; student data cascade.

### Missing workflows

Student class reschedule; student payment entry; administrator CRUD for instructors/facilities officers; equipment quantity/condition/reorder CRUD and stock reports; service-level role authorization; full registration/month/year reporting.

### Highest-risk defects

1. Migration/seeding runs before authentication and on logout.
2. Plaintext credential storage and comparison.
3. No service-level authorization.
4. Non-atomic account/booking rewrites and no student-delete cascade.
5. Capacity is not enforced by booking.
6. Console writers bypass modern validation and can show false success.
7. Malformed rows can be silently skipped or treated as empty.

### Recommended next debugging order

1. Isolate migration from login and make startup failures explicit.
2. Define authenticated actor/role checks at the service boundary.
3. Introduce safe, consistent file-write and row-validation helpers before adding more workflow fields.
4. Enforce booking capacity and define how duplicate/latest booking rows behave.
5. Define and test referential cleanup for student deletion.
6. Route console paths through the same validated service methods.
7. Reconcile all published schema/status docs with current record formats.
8. Run non-destructive tests on copied data, then verify every role and capture evidence.

### Questions that require runtime verification

- Does the current Java 26 checkout compile cleanly and launch using configured NetBeans/Ant targets?
- Do all six login roles route correctly, and do logout/migration interactions behave as expected?
- Do current layouts and buttons fit at supported display scaling and screen sizes?
- Does the migration complete safely against missing, malformed, or user-modified data?
- Do CRUD, search, dropdown, schedule conflict, attendance, issue-resolution and CSV paths behave as source indicates?
- Do current data and generated backups remain consistent after repeated application launches?
