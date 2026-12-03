# SDAMS Java Class Index

Source inventory at commit `c735758d73bd5ff938b3c8e1c241fb31e58c5cb7`. This index contains 59 named type declarations: 55 production source files, 3 test files and the nested `DropdownService.ClassRecord`. Anonymous Swing models/listeners are implementation details and are summarized after the table. Paths are repository-relative.

**Status meanings:** Active = used by current source workflow; Partial = active but incomplete or constrained; Empty placeholder = no domain implementation; Legacy = retained alternate/older path; Duplicate = redundant class; Unused = no call site found; Unclear = source evidence does not establish practical use.

## Production and test type inventory

| Package / path | Class | Type; extends / implements | Purpose and main methods | Direct users / files | Status |
|---|---|---|---|---|---|
| `src/model/User.java` | `User` | Model class | Mutable account; fields userId, username, password, name, role; constructors and getters/setters | `FileManager`, login, services, student/instructor dashboards; `users.txt` | Active |
| `src/model/Administrator.java` | `Administrator` | `User` subclass | Declares `adminId` only | No instantiation found | Partial |
| `src/model/Manager.java` | `Manager` | `User` subclass | Declares `managerId` only | No instantiation found | Partial |
| `src/model/Student.java` | `Student` | `User` subclass | Declares `studentId`, `beltLevel` only | No instantiation found | Partial |
| `src/model/Instructor.java` | `Instructor` | `User` subclass | Declares `instructorId`, `specialization` only | No instantiation found; instructor profile looked up separately | Partial |
| `src/model/AttendanceOfficer.java` | `AttendanceOfficer` | `User` subclass | Declares `officerId` only | No instantiation found | Partial |
| `src/model/FacilitiesOfficer.java` | `FacilitiesOfficer` | `User` subclass | Declares `officerId` only | No instantiation found | Partial |
| `src/model/Booking.java` | `Booking` | Model class | Empty placeholder | Booking services use strings/arrays | Empty placeholder |
| `src/model/Attendance.java` | `Attendance` | Final immutable model | Fields studentId, classId, date, status; constructor/getters | `AttendanceService`, attendance UIs; `attendance.txt` | Active |
| `src/model/ClassSchedule.java` | `ClassSchedule` | Final immutable model | Class ID/name/date/start/instructor/duration/capacity/location/status; `getEndTime`, `toRecord` | Instructor and dropdown services/dialogs; `classes.txt` | Active |
| `src/model/Payment.java` | `Payment` | Model class | Empty placeholder | Payment workflow uses `String[]` | Empty placeholder |
| `src/model/Rating.java` | `Rating` | Final immutable model | Student/instructor/class/value/ratedAt; getters | `RatingService`, instructor rating dialog; `ratings.txt` | Active |
| `src/model/Equipment.java` | `Equipment` | Model class | Empty placeholder | Equipment workflow uses `ComboItem` and strings | Empty placeholder |
| `src/model/FacilityIssue.java` | `FacilityIssue` | Final immutable model | 13 issue fields, status constants, constructors/getters | `FacilitiesService`, issue dialog; `issues.txt` | Active |
| `src/filehandling/FileManager.java` | `filehandling.FileManager` | Persistence class | `readUsers`, account read/write, append record methods, booking status rewrite, payment CSV write | Login/services/GUI; `data/*.txt`, CSV | Active |
| `src/FileManager.java` | default-package `FileManager` | Persistence stub | Empty `saveUser/updateUser/deleteUser/readUsers` methods | No use found; package imports resolve other `FileManager` | Duplicate |
| `src/TestLogin.java` | `TestLogin` | Console entry | Reads credentials, calls `UserService.login`, prints result, routes with `MenuRouter` | Console smoke path; user file indirectly | Legacy |
| `src/service/UserService.java` | `UserService` | Service | `login(username,password)` | `LoginForm`, `TestLogin`; delegates `FileManager.readUsers` | Active |
| `src/service/BookingService.java` | `BookingService` | Service | `bookClass`, `cancelBooking`; resolves student ID/username and checks active booking | `StudentMenuForm`, `StudentService`; `users.txt`, `classes.txt`, `bookings.txt` | Active |
| `src/service/StudentService.java` | `StudentService` | Service + legacy console methods | `add/update/deleteStudent`, `submitRating`, console student/class/booking/payment flows | Student management/menu, `AdminService`; users/ratings and related files | Active |
| `src/service/AdminService.java` | `AdminService` | Console service/router | `manageStudents`, `manageStaff`, staff view/search, `managePayments` | `MenuRouter`; users/payments | Legacy |
| `src/service/ManagerService.java` | `ManagerService` | Service + console methods | Admin CRUD; admin menu; staff/revenue reports; `manageAdministrators` | `AdminManagementForm`, `MenuRouter`; users/payments | Active |
| `src/service/InstructorService.java` | `InstructorService` | Service | Schedule create/list/search/get/update/reschedule/cancel/complete, availability/conflicts, active booking count, issue report | Instructor dashboard/dialogs, `MenuRouter`; classes/bookings/issues | Active |
| `src/service/AttendanceService.java` | `AttendanceService` | Service | Record/correct/list attendance; eligibility and weekly/monthly percentages | Attendance dashboard/dialog, student history; attendance/classes/bookings/users | Active |
| `src/service/PaymentService.java` | `PaymentService` | Service + console methods | Payment add/read/export/delete; console add/view | Payment form, report form, student payment view; payments/report | Active |
| `src/service/RatingService.java` | `RatingService` | Service | `getRatings`, `average`, `count`, console `printRatings` | Instructor dialog/menu; ratings/users/classes indirectly | Active |
| `src/service/FacilitiesService.java` | `FacilitiesService` | Service + console methods | Equipment add/view; issue add/read/filter/update/status/delete | Facilities menu/dialog and instructor service; equipment/issues/users | Active |
| `src/service/EquipmentService.java` | `EquipmentService` | Service class | Empty class body | No call site/useful methods found | Empty placeholder |
| `src/service/MenuRouter.java` | `MenuRouter` | Console router | `route(User)` and per-role console menus | `TestLogin`; service classes | Legacy |
| `src/service/IdGenerator.java` | `IdGenerator` | Final utility/service | `nextId`, `commitId`; suffix and ledger helpers | Admin/student/schedule/equipment/issue forms and services; IDs/data files | Active |
| `src/service/ClassCatalogue.java` | `ClassCatalogue` | Final utility | `getClassNames`, `getDisciplines`, class names by discipline, discipline extraction | Instructor schedule dialogs/service | Active |
| `src/service/DropdownService.java` | `DropdownService` | Final lookup service | Class/instructor/student/equipment/officer options, reference labels, eligible booking/rating lists, typed class lookup | Student, payment, attendance, issue and schedule UIs | Active |
| `src/service/DropdownService.java` | `DropdownService.ClassRecord` | Private final nested class | Parsed class ID/name/date/instructor/status/duration/capacity/location; creates `ComboItem` | Internal to `DropdownService`; `classes.txt` | Active |
| `src/service/DataMigrationService.java` | `DataMigrationService` | Final migration service | `migrateLegacyFiles`; migration, backup, seed and staging helpers | `LoginForm` constructor; classes/ratings/attendance/issues/bookings/users | Active |
| `src/gui/LoginForm.java` | `LoginForm` | `JFrame` | `authenticateAndOpenDashboard`, `createDashboard`, login/exit handlers | Configured main; `UserService`, migration and six dashboards | Active |
| `src/gui/ManagerMenuForm.java` | `ManagerMenuForm` | `JFrame` | Manager dashboard, KPI reads, navigation/logout | Login; `AdminManagementForm`, `StaffViewForm`, `ReportsForm`; users/payments | Active |
| `src/gui/AdminMenuForm.java` | `AdminMenuForm` | `JFrame` | Administrator dashboard and navigation/logout | Login; student/payment/staff forms; users/payments | Active |
| `src/gui/StudentMenuForm.java` | `StudentMenuForm` | `JFrame` | Student dashboard; class/booking/cancel/payment/rating/attendance history dialogs | Login; student/booking/payment/attendance services; user/classes/bookings/payments | Active |
| `src/gui/InstructorMenuForm.java` | `InstructorMenuForm` | `JFrame` | Instructor dashboard; schedule create/manage, issue, ratings | Login; instructor/rating services and dialogs | Active |
| `src/gui/AttendanceOfficerDashboard.java` | `AttendanceOfficerDashboard` | `JFrame` | Class-first attendance recording and dashboard/recent data | Login; `AttendanceService`, `DropdownService`, table dialog | Active |
| `src/gui/FacilitiesMenuForm.java` | `FacilitiesMenuForm` | `JFrame` | Equipment add/view, issue overview/navigation | Login; `FacilitiesService`, `DropdownService`, issue dialog | Active |
| `src/gui/AttendanceMenuForm.java` | `AttendanceMenuForm` | `JFrame` | Older attendance overview and records dialog | Has its own `main`; `MenuRouter` console does not launch it; login uses newer dashboard | Legacy |
| `src/gui/AdminManagementForm.java` | `AdminManagementForm` | `JFrame` | Admin ADD/EDIT CRUD, search, proposed ID cycle, selection | Manager menu; `ManagerService`, `FileManager`, `IdGenerator`; users | Active |
| `src/gui/StudentManagementForm.java` | `StudentManagementForm` | `JFrame` | Student ADD/EDIT CRUD, search, proposed ID cycle, selection | Admin menu; `StudentService`, `FileManager`, `IdGenerator`; users | Active |
| `src/gui/PaymentManagementForm.java` | `PaymentManagementForm` | `JFrame` | Student dropdown; payment add/search/delete; table selection | Admin menu; `PaymentService`, `DropdownService`, `FileManager`; users/payments | Active |
| `src/gui/StaffViewForm.java` | `StaffViewForm` | `JFrame` | Staff table, live search, refresh/count | Manager/admin menus; `FileManager`; users | Active |
| `src/gui/ReportsForm.java` | `ReportsForm` | `JFrame` | Revenue/staff summaries and payment CSV export | Manager menu; `PaymentService`, theme/file helpers; users/payments | Active |
| `src/gui/FileTableForm.java` | `FileTableForm` | `JFrame` | Generic readonly CSV-file table and live filter | No constructor call site found; unused `InstructorMenuForm.showRecords` helper could call it | Unused |
| `src/gui/UiTheme.java` | `UiTheme` | Final UI utility | Styling, layouts, buttons, tables, statistic/recent panels, line/revenue readers | Most dashboards/dialogs; direct file reads | Active |
| `src/gui/ComboItem.java` | `ComboItem` | Final UI model | Immutable `id/displayText`; `getId`, `toString` | Dropdowns across GUI | Active |
| `src/gui/FormMode.java` | `FormMode` | Enum | `ADD`, `EDIT`, `VIEW` | Account forms use ADD/EDIT; VIEW not referenced | Partial |
| `src/gui/InstructorScheduleCreateDialog.java` | `InstructorScheduleCreateDialog` | `JDialog` | `createSchedule`, reset, dependent class/time refresh, ID refresh | Instructor menu/service; classes/IDs/users lookup | Active |
| `src/gui/InstructorScheduleDialog.java` | `InstructorScheduleDialog` | `JDialog` | Schedule list/filter/details, update/reschedule editor, cancel and active-booking warning | Instructor menu/service; classes/bookings | Active |
| `src/gui/InstructorRatingDialog.java` | `InstructorRatingDialog` | `JDialog` | Instructor-scoped, searchable rating table and visible average/count | Instructor menu; `RatingService`, `DropdownService`; ratings/users/classes | Active |
| `src/gui/AttendanceTableDialog.java` | `AttendanceTableDialog` | `JDialog` | Officer filters/record/correct/summary and student read-only history mode | Officer/student dashboards; attendance/dropdown services | Active |
| `src/gui/FacilityIssueDialog.java` | `FacilityIssueDialog` | `JDialog` | Issue CRUD, text search, status/category/priority/reporter filters, equipment/assignee selectors | Facilities dashboard; `FacilitiesService`, `DropdownService`, `IdGenerator`; issues | Active |
| `test/gui/ManagementFormBehaviorTest.java` | `ManagementFormBehaviorTest` | Final test class | Standalone assertions for management form selection/mode/layout behavior | Test source; opens Swing forms | Unverified |
| `test/service/DropdownAndIdGeneratorTest.java` | `DropdownAndIdGeneratorTest` | Final test class | Dropdown and generated-ID cases; test code writes data | Test source; `data/*` | Unverified |
| `test/service/WorkflowServicesTest.java` | `WorkflowServicesTest` | Final test class | Schedules, booking dropdowns, ratings, attendance, issues; backs up and overwrites data for test | Test source; `data/*` and backup directory | Unverified |

## Detailed active/partial class notes

### GUI and UI classes

| Class | State / methods / dependencies | Files / validation / errors / limitations |
|---|---|---|
| `LoginForm` | Controls username/password/Login/Exit; `authenticateAndOpenDashboard`, `createDashboard`, login guard. Depends on `UserService`, `DataMigrationService`, six dashboards. | Migration called by constructor before login; password compared as string; handles no role via null dashboard; shows success/invalid messages. Does not catch constructor migration error. |
| `ManagerMenuForm` | Admin/staff/reports navigation; reads user counts and exact payment total via helpers. | Reads `users.txt`,`payments.txt`; non-admin/non-student counted as staff; window can open staff/report subwindows. |
| `AdminMenuForm` | Student/payment/staff navigation and counters. | Reads `users.txt`,`payments.txt`; staff total includes all non-students; no service calls at dashboard layer. |
| `StudentMenuForm` | Holds current `User`; methods for upcoming classes, bookings, cancel, payments, rating and attendance. | Reads bookings/payments directly for KPI/total; catches and ignores count/total parse errors; service validates write paths. No student-side payment creation or reschedule. |
| `InstructorMenuForm` | Holds current instructor and `InstructorService`; opens distinct schedule dialogs, rating dialog, basic issue form. | Issue form requires two fields and rejects comma, then service provides defaults; direct `showRecords` helper has no call site. |
| `AttendanceOfficerDashboard` | Record dialog, recent table, status counts, refresh/logout. | Uses class and student lookup; status counter catches all exceptions silently; table uses resolved class/instructor names. |
| `FacilitiesMenuForm` | Equipment list/add and issue dialog; dashboard KPIs. | Equipment is only ID/name; issue count and equipment count from helper may show zero on read errors. |
| `AdminManagementForm` | Fields admin ID/name/username/password; ADD/EDIT button gating; live search; ID proposal. | IDs readonly; password omitted from table/edit; saves via `ManagerService`; messages distinguish failed boolean. |
| `StudentManagementForm` | Similar student CRUD form and live search. | `StudentService` writes only `users.txt`; no related-record cascade nor `students.txt` synchronization. |
| `PaymentManagementForm` | Student dropdown, amount/date, CRUD table, search; row selection uses model index. | Loads students on activation; date and amount validation; delete by triple, not transaction ID. |
| `StaffViewForm` | Readonly user table/search/refresh. | Non-student filter; literal search across all four columns; no role filtering. |
| `ReportsForm` | Revenue, staff report and CSV buttons/table. | All-time figures only; CSV export to relative reports path; no date filters. |
| `InstructorScheduleCreateDialog` | Schedule form, dependent class/time controls, service callback. | Generated ID preview is readonly; actual commit in service; clear retains ID. |
| `InstructorScheduleDialog` | Search/filter/schedule table/details; update editor, cancel confirmation, booking-count warning. | View→model conversion correct; mutations only own scheduled records; cancelled data retained. |
| `InstructorRatingDialog` | Table and search; `loadRows` obtains instructor-scoped ratings, maps name/class, computes mean/count. | Legacy rating class/date may display unresolved/Legacy; filter applies over rendered values. |
| `AttendanceOfficerDashboard` | Class dropdown dynamically loads eligible booked students; saves via `AttendanceService`. | `getScheduledClassOptions` includes Completed class records (despite label “scheduled”), but service rejects only Cancelled and requires schedule date equal requested date; old or completed sessions can be recorded if date matches and booking active. |
| `AttendanceTableDialog` | Search/status/date/class/student filter; officer controls record/correct. | Legacy unlinked rows cannot be corrected; `updateSummary` counts Late as attended. |
| `FacilityIssueDialog` | Full issue editor/table and choice loaders. | Reporter/ID/report date read-only; new issue's reporter name is generic; status resolution date/notes required. Search can select first row after each filter. |
| `FileTableForm` | Generic file loader; class and legacy attendance special cases. | Read exception appears in count label and stderr; currently no call site. Class mapping only renders supplied columns, which may omit current 9-column data. |
| `UiTheme` | Shared components; dynamic label measurement for large navigation/action buttons. | `countLines` and revenue helpers swallow some read/parse errors; repeated dashboard helper I/O. |

### Service classes

| Class | Main fields/methods and direct dependencies | Files, validation and error behavior |
|---|---|---|
| `UserService` | `login`; `FileManager` | `users.txt`; compares trimmed username/password; no validation/authorization beyond equality. |
| `BookingService` | `bookClass`, `cancelBooking`; `FileManager` and direct readers | `users/classes/bookings`; catches file errors and returns false; scheduled/future/duplicate checks, no capacity. |
| `StudentService` | GUI CRUD/rating methods and console overloads | `users`, `ratings`; GUI methods check record delimiters, role, duplicates and rating eligibility; legacy console writers bypass. |
| `AdminService` | Console menus, staff view/search, payments menu | `users/payments`; `Scanner.nextInt()` paths can throw on nonnumeric input; legacy path, no GUI caller. |
| `ManagerService` | Admin CRUD + console manager/reports | `users/payments`; GUI methods return boolean; older console methods inconsistently validate/check saves; console revenue uses `double`. |
| `InstructorService` | Instructor ID, schedule CRUD/search/availability, issue report | `classes/bookings/issues`; robust date/time/overlap checks; reads malformed schedules by skipping; atomic schedule replace. |
| `AttendanceService` | Record/correct/list, eligibility, percentages | `attendance`, dropdown lookup, `FileManager`; record catches lookup/data errors as false; read skips malformed dates; correction throws on I/O failure. |
| `PaymentService` | Add/read/export/delete and console functions | `payments/users/reports`; GUI service validates; read catches broadly to empty list; delete catches and reports stderr false. |
| `RatingService` | List/filter/average/count/console print | `ratings`; backward parser for 3/5 fields; malformed numeric/date rows skipped. |
| `FacilitiesService` | Issue/equipment CRUD and helpers | `issues/equipment/users`; validates fields/enums/references; throws on most read/write errors; rewrite atomic fallback. |
| `EquipmentService` | No fields/methods beyond empty class | No files/validation/callers; placeholder. |
| `MenuRouter` | `route(User)` and six console menus | Delegates to service console methods; switches on role strings, no permission checking inside called services. |
| `IdGenerator` | Static ledger and record file list; preview/commit | UTF-8; sequence malformed rows skipped; file errors throw; temporary file cleanup error prints stack trace. |
| `ClassCatalogue` | Immutable list of 19 class labels, 7 disciplines and lookup methods | No file I/O; no runtime validation beyond empty/null handling. |
| `DropdownService` | Option lists, labels, typed class parsing and private `ClassRecord` | Reads UTF-8 records; invalid file shapes/references throw; role names accept spelling variants only in officer lookups. |
| `DataMigrationService` | File migration, backup, demo seed, staged writer | Reads/writes classes/ratings/attendance/issues/bookings; users read for seed only; catches IO and rethrows. Side-effectful login dependency. |
| `filehandling.FileManager` | Reads user model list, append helpers, direct rewrites, CSV writer | Mixed charset (`FileReader`/`FileWriter` default and UTF-8 CSV); some methods print stack traces, some catch silently/return false. |

### Model and support types

`User` has private mutable account attributes and accessors. `ClassSchedule`, `Attendance`, `Rating`, and `FacilityIssue` are immutable data holders with getters; `ClassSchedule.toRecord()` serializes 9 fields. Six role classes only extend `User` and declare private ID/role-specific values; no constructors/getters/instantiation found. `ComboItem` is immutable and separates ID from display string. `FormMode.VIEW` is not used by current management forms. `Booking`, `Equipment`, `Payment`, and `EquipmentService` contain no active domain behavior.

## Named type total reconciliation

| Group | Count |
|---|---:|
| Production named top-level types in 55 Java files | 55 |
| Tests | 3 |
| Nested named type (`DropdownService.ClassRecord`) | 1 |
| Total indexed named declarations | 59 |
