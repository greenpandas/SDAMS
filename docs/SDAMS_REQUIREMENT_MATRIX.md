# SDAMS Requirement Matrix and Risk Register

**Source snapshot:** `c735758d73bd5ff938b3c8e1c241fb31e58c5cb7`
**Assessment basis:** supplied role/workflow checklist, repository assignment document heading, existing traceability report, current source and checked-in data. Existing reports are stale where they conflict with current source. Status is static source-flow assessment, not runtime certification.

## Requirement implementation matrix

“Implemented” requires a source-confirmed GUI → service → persistence path where the requirement calls for a write. Runtime behavior remains unverified unless separately recorded in `TEST_RESULTS.md`.

| ID | Role / requirement | Required path and source finding | Status | Evidence still needed |
|---|---|---|---|---|
| SH-01 | Six-role login and dashboard routing | `LoginForm.authenticateAndOpenDashboard` → `UserService.login` → `FileManager.readUsers`; `createDashboard` maps Manager, Administrator, Student, Instructor, Attendance Officer and Facilities Officer. | Implemented | Login with one valid account per role and verify dashboard identity. |
| SH-02 | Logout returns to login | All six role dashboards prompt, create `LoginForm`, dispose current dashboard. | Implemented | Confirm window count and migration side effects on logout. |
| MG-01 | Manager administrator add/update/delete | `AdminManagementForm` → `ManagerService` → append/rewrite `users.txt`; GUI handles validation, confirmation and result. | Implemented | Exercise add/update blank password/delete and inspect file without exposing passwords. |
| MG-02 | Staff filtering and role totals | `StaffViewForm` live-searches ID/name/username/role; staff report computes role counts. No dedicated role/name filter controls; counts are not uniformly used across manager screens. | Partial | Test role totals against test data and requested role filters. |
| MG-03 | Revenue periods, registration totals, report | Revenue totals/average and staff report exist in `ReportsForm`; no month/year filter or class-registration total found. | Partial | Runtime check report values and confirm expected date-range specification. |
| MG-04 | Payment CSV export | `ReportsForm.exportPaymentsCsv` → `PaymentService.exportPaymentsCsv` → `FileManager.writePaymentsCsv` → `reports/payments_report.csv`. | Implemented | Export in a disposable copy and inspect header, encoding and rows. |
| AD-01 | Student CRUD | `StudentManagementForm` → `StudentService` → `users.txt`; generated S ID, add/update/delete, duplicate checks and confirmation. | Implemented | GUI CRUD and check stale `students.txt`/orphan references. |
| AD-02 | Instructor and Facilities Officer CRUD | No corresponding GUI/service CRUD path found. | Not implemented | N/A; implementation is absent. |
| AD-03 | Administrator payment entry with student choice and validation | `PaymentManagementForm` dropdown → `PaymentService.addPayment` → `FileManager.savePayment` → `payments.txt`; positive decimal, student, date checks. | Implemented | GUI test with valid/invalid values and empty student list. |
| AD-04 | Payment live search and deletion of one selected row | `PaymentManagementForm` sorter/selection → `PaymentService.deletePayment` → temp-file replacement. Removes one matching student/amount/date row; exact duplicates have no unique ID. | Implemented | Test duplicates, sorting and deletion after filter. |
| ST-01 | Student class booking, future selection and duplicate prevention | `StudentMenuForm` dropdown from `getFutureClassOptions` → `BookingService.bookClass` → append `bookings.txt`; future/Scheduled and active duplicate checks. Capacity is not enforced and is separately flagged. | Implemented | Test booking availability, duplicate error and stored row. |
| ST-02 | Cancel active booking while preserving history | Student active-booking dropdown → confirmation → `BookingService.cancelBooking` → `FileManager.updateBookingStatus`; row becomes Cancelled. | Implemented | Cancel and verify a single active row changes while history remains. |
| ST-03 | Student rescheduling | No student reschedule GUI/service path found. | Not implemented | N/A; implementation is absent. |
| ST-04 | Student payment entry | Student UI has personal history only; no student payment-entry path found. | Not implemented | N/A; implementation is absent. |
| ST-05 | Class-eligible instructor rating and submission | `StudentMenuForm` class/instructor dropdown → `StudentService.submitRating` → `ratings.txt`; checks active booked class, assigned instructor, 1–5, duplicate per class. Does not require completed/attended class, so eligibility is broader than a completed-session rubric. | Partial | Test eligibility with future, completed, cancelled and no-attendance sessions. |
| ST-06 | Student rating history | No student-facing rating history screen/query found. | Not implemented | N/A; implementation is absent. |
| IN-01 | Create instructor schedule | Instructor form uses current instructor ID, generated CLS preview, class/date/time/duration/capacity/location; `InstructorService.createSchedule` validates and appends `classes.txt`. | Implemented | Test boundaries, overlap, full window and write failure. |
| IN-02 | View/manage schedules, update/reschedule/cancel | Distinct `InstructorScheduleDialog`; owner-filtered table, search/filter, editable scheduled rows, reschedule/cancel and active-booking warning; service rewrites class file. | Implemented | Exercise edit/cancel and verify booking dropdown excludes cancelled class. |
| IN-03 | Instructor-specific ratings/filter/average | `InstructorRatingDialog` → `RatingService.getRatings(instructorId)`; search and visible mean/count; class/student mapping. | Implemented | Runtime-check identity scope and filtered mean. |
| IN-04 | Instructor facility issue CRUD | Instructor issue form creates an issue through `InstructorService.reportIssue` → `FacilitiesService.addIssue`; only description entered and default category/priority/status/equipment fields used. No instructor edit/delete UI. | Partial | Test reporter identity and whether instructor edits are required. |
| AT-01 | Class selection and eligible student selection | Attendance dashboard class dropdown → `getBookedStudentOptions` → eligible student dropdown; service rechecks booking/class date before save. | Implemented | Test no-class/no-booking and stale booking cases. |
| AT-02 | Attendance creation, duplicate prevention and correction | `AttendanceTableDialog`/dashboard → `AttendanceService.recordAttendance/correctAttendance` → `attendance.txt`; duplicate key student/class/date; correction replaces row atomically. | Implemented | Verify class-linked write, duplicate and corrected timestamp in test copy. |
| AT-03 | Attendance search, filters and summaries | `AttendanceTableDialog` filters by date, status, student and class; text search and weekly/monthly percentages. | Implemented | Test date parsing, hidden row selection and percentage calculations. |
| FA-01 | Facilities equipment add/view | `FacilitiesMenuForm` generated E ID → `FacilitiesService.addEquipment` → `equipment.txt`; list reads ID/name records. | Partial | CRUD is not complete; verify add/view only. |
| FA-02 | Equipment quantity, condition, reorder level and stock report | Current equipment schema has only `equipmentId,name`; no stock report or low-stock state found. | Not implemented | N/A; implementation is absent. |
| FA-03 | Facility issue create/update/delete/status/resolution | `FacilityIssueDialog` → `FacilitiesService` → current 13-field `issues.txt`; filters, categories, priorities, status, equipment, assignment, resolution validation and atomic rewrites. | Implemented | Exercise all fields, legacy row edit, resolution and delete in copy. |
| SH-03 | Service-level role authorization | Role strings control dashboard routing; services accept supplied IDs and have no authenticated actor/role check. | Not implemented | N/A; no service authorization path found. |
| DD-01 | Human-readable foreign-key dropdowns across workflows | Booking, cancellation, rating, payment, attendance, equipment and issue assignee use `ComboItem` IDs/labels. No staff role selector; not all requested workflows exist. | Partial | Exercise dropdown source data, refresh and empty/error states. |
| ID-01 | Central automatic ID generation and uniqueness | `IdGenerator` previews/commits `ADM,S,CLS,E,I`, scans files and maintains ledger. Wired to current admin/student/schedule/equipment/issue forms; no IDs for booking/payment/attendance/rating; preview race across processes. | Partial | Test delete/clear/reopen/concurrent preview behavior using copied data. |
| SE-01 | Live search across searchable tables | Multiple table forms attach document listeners and literal case-insensitive filters; some table types (notably attendance dashboard) lack auto-select; generic file table has no caller. | Partial | Runtime test all table screens and no-match behavior. |
| DI-01 | Preserve/migrate old schemas and keep backup | Login migration supports old class/rating/attendance/issue schemas, backs up before changed writes and stages per-file replacement. No transaction across several files. | Implemented | Test on disposable copies containing each legacy format and failure injection. |
| DI-02 | Consistent validation and write-result handling in every path | GUI paths commonly validate and check booleans; several legacy console methods write directly or ignore results. | Partial | Test every console and GUI route with invalid input/write failure. |
| DI-03 | Referential integrity across entity deletion and updates | Services check some references, but student delete only updates `users.txt`; no universal foreign-key/cascade validation. | Partial | Test deletion and audit every relation file in a copy. |
| VE-01 | Current build and all-role runtime verification | Prior `TEST_RESULTS.md` records Ant/JDK success and login window; this analysis did not rebuild or run GUI. Role workflows are explicitly not runtime verified. | Unverified | Rebuild current commit and smoke-test all roles/forms. |

### Totals

| Implemented | Partial | Not implemented | Unverified | Total |
|---:|---:|---:|---:|---:|
| 17 | 10 | 6 | 1 | 34 |

## Validation/business-rule lookup

| Feature | Input/rule | Code location | User-facing outcome / bypass |
|---|---|---|---|
| Login | username/password non-empty; trimmed string equality | `LoginForm.authenticateAndOpenDashboard`, `UserService.login` | Generic invalid message; console login also calls service; no lockout/hash. |
| Account CRUD | ID/name/username/password required where adding; duplicate ID/username; delimiters rejected | `StudentService.addStudent/updateStudent`, `ManagerService.addAdministrator/updateAdministrator` | GUI checks booleans; console overloads can bypass. |
| Schedule | Catalogue, date range, time slots, duration, capacity/location, overlap | `InstructorService.isValid/createSchedule/updateSchedule`; dialogs | Dialog messages; direct service calls return false. |
| Booking | Student, future Scheduled class, duplicate active booking | `BookingService.bookClass` | Generic failure dialog combines causes; no capacity rule. |
| Cancellation | active Booked row only | `FileManager.updateBookingStatus` | confirmation in student GUI; method directly rewrites. |
| Attendance | status/date/class/active booking/duplicate | `AttendanceService.recordAttendance` | GUI error combines ineligible and duplicate. |
| Rating | known student/instructor, 1–5, eligible active booking, no duplicate class | `StudentService.submitRating`, `DropdownService.getEligibleRatingOptions` | Console `submitRating()` bypasses checks. |
| Payment | valid student, positive amount, max 2 decimal places, ISO date | `PaymentService.addPayment`, `PaymentManagementForm.addPayment` | Console `PaymentService.addPayment()` writes raw fields. |
| Equipment | ID/name, unique ID, CSV delimiters rejected | `FacilitiesService.addEquipment` | No quantity/range validation because fields do not exist. |
| Issue | enum membership, date/reference/delimiter and resolved notes/date | `FacilitiesService.addIssue/updateIssue`, `FacilityIssueDialog.saveIssue` | User-facing warning; status/audit behavior described in analysis §13. |
| IDs | prefix/suffix/high-water and duplicate recheck | `IdGenerator.nextId/commitId` | Preview not reserved; next ID committed before append. |
| Dropdown selection | key retained separately from label | `ComboItem`, `DropdownService` | GUI uses `getId()`; lookup failures differ by caller. |

## Prioritised defect and risk register

| ID | Severity | Feature | Defect / root cause | Affected files | Reproduction outline | Suggested correction |
|---|---|---|---|---|---|---|
| R-01 | Critical | Startup/data safety | Login constructor invokes multi-file migration, backups and demo seeding before authentication; logout creates another login. | `src/gui/LoginForm.java`; `src/service/DataMigrationService.java`; `data/*` | Start login or log out with an old schema; compare files/backups before and after. | Move migration to explicit/versioned startup phase with preflight and recoverable transaction plan. |
| R-02 | Critical | Credentials | Plaintext password stored and compared directly. | `src/model/User.java`; `src/service/UserService.java`; `src/filehandling/FileManager.java`; `data/users.txt` | Inspect field handling in source; never print credential values. | Hash passwords with a suitable password-hashing scheme and migrate without exposing values. |
| R-03 | High | Authorization | Dashboard routing is the only effective role boundary; service methods accept IDs and no actor context. | `src/gui/LoginForm.java`; all `src/service/*` | Call a service method with another role's valid record ID from a non-role UI/test. | Enforce role/ownership at service boundary from authenticated session context. |
| R-04 | High | Record integrity | Student deletion removes only `users.txt` row; relational data remains. | `src/service/StudentService.java`; users/bookings/payments/attendance/ratings/issues | Delete a test student that has related rows; inspect references. | Define cascade/restrict policy and apply atomically across affected files. |
| R-05 | High | Booking capacity | `ClassSchedule.capacity` is stored and editable, but `BookingService.bookClass` does not count active bookings. | `src/service/BookingService.java`; `src/model/ClassSchedule.java`; `classes.txt`, `bookings.txt` | Book a class repeatedly beyond capacity using distinct students. | Enforce count and append under a single coordinated lock/transaction. |
| R-06 | High | Persistence | `overwriteUsers` and `updateBookingStatus` write directly to destination, potentially truncating on failure. | `src/filehandling/FileManager.java` | Interrupt/fail a test-copy rewrite after truncation. | Use temp sibling + flush + atomic replace with surfaced errors. |
| R-07 | High | Migration reliability | Per-file atomic replace does not make the entire classes/ratings/attendance/issues/seeding operation atomic; no full rollback. | `src/service/DataMigrationService.java` | Force a late file write failure in disposable data copy after earlier migration. | Precompute/validate all outputs, backup all inputs, commit/rollback coordinated set. |
| R-08 | Medium | Attendance eligibility | Dropdown called “scheduled classes” excludes Cancelled only; includes Completed rows. Service only rejects Cancelled and checks class date equality/booked student. | `DropdownService.getScheduledClassOptions`; `AttendanceService.recordAttendance`; attendance UI | Open attendance form with completed class and active booking on its date. | Define allowed attendance period/status and enforce in service and dropdown. |
| R-09 | Medium | Rating eligibility | Active `Booked` relation can make a future class rateable; no completed/attendance check. | `DropdownService.getEligibleRatingOptions`; `StudentService.submitRating` | Create future scheduled booking and inspect rating options. | Specify and enforce class completion/attendance eligibility. |
| R-10 | Medium | Console validation | Legacy console writer methods can bypass service-level GUI rules and ignore save result. | `StudentService`, `ManagerService`, `PaymentService`, `MenuRouter` | Use console paths with malformed values or unwritable test copy. | Route all entry paths through validated boolean/result-returning service methods. |
| R-11 | Medium | Read integrity | `readUsers` uses `split(",")`, assumes 5 fields, catches broad exception and returns partial list. | `src/filehandling/FileManager.java` | Put malformed row in disposable users file and read users. | Validate line-by-line with `split(",",-1)` and explicit structured errors. |
| R-12 | Medium | Error visibility | Several readers/helpers convert errors to empty list/zero or silently skip rows. | `PaymentService.readPayments`, `UiTheme.countLines`, dashboard count helpers, `InstructorService.readSchedules`, `AttendanceService.getAttendance`, `RatingService.getRatings` | Make file unreadable or insert malformed row in isolated copy. | Surface read errors and distinguish malformed count from empty file. |
| R-13 | Medium | ID uniqueness | Preview (`nextId`) and later commit/write are separate; synchronization is only per process. | `src/service/IdGenerator.java`; ID-bearing forms/services | Open two form instances/processes before either saves same prefix. | Reserve ID atomically and coordinate record persistence across processes. |
| R-14 | Medium | CSV integrity | No shared escaping policy; FileManager CSV writer substitutes commas with spaces while other record paths use delimiter checks inconsistently. | `FileManager`, service writers, `PaymentService` | Use a comma/newline in a permitted field in test copy and inspect exported data. | Centralize strict CSV encode/decode or consistently reject reserved delimiters. |
| R-15 | Low | Stale duplicate data | Student/staff snapshot files are not updated by account CRUD; active readers mostly use users file. | `students.txt`, `staff.txt`, student/manager services | Add/delete account and compare duplicate snapshots. | Declare snapshots obsolete or synchronize them in the same migration/write policy. |
| R-16 | Low | Working directory | Relative `data/...` means launch location controls record root. | All readers/writers; README run instructions | Launch from a different cwd with no matching data folder. | Resolve one explicit data directory and display it in diagnostics. |
| R-17 | Low | UI reporting | Dashboard count helpers catch errors and return 0; stats can look like genuine empty data. | `UiTheme.countLines`, `AttendanceOfficerDashboard.countStatus`, `StudentMenuForm` count helpers | Use missing/unreadable file in test copy. | Show an error/unknown state rather than a numeric zero. |

## Evidence map for future runtime report

| Requirement evidence | Exact screen/code | Suggested action | Expected visible result |
|---|---|---|---|
| Six roles and login error | `gui.LoginForm` | Login each role; try invalid credentials | Role-specific dashboard; generic invalid message |
| Manager admin CRUD | `gui.AdminManagementForm` | Add/update/delete on test copy | Readonly ADM ID, table update, success/failure |
| Manager reporting/export | `gui.ReportsForm` | Switch reports and export | Totals and generated CSV |
| Student CRUD/payments | `StudentManagementForm`, `PaymentManagementForm` | CRUD, invalid amount/date, filtered deletion | Confirmed persisted result and selected row |
| Student selection | `StudentMenuForm` | Book, cancel and rate | Human-readable class/student labels; correct selected IDs |
| Schedule OOP/validation | `InstructorScheduleCreateDialog`, `InstructorScheduleDialog`, `ClassSchedule` | Create conflicting and valid schedules, modify/cancel | Slot availability, conflict block, status retention |
| Attendance eligibility | `AttendanceOfficerDashboard`, `AttendanceTableDialog` | Record eligible, duplicate, and corrected rows | Class-linked record and exact validation |
| Issue lifecycle | `FacilityIssueDialog`, `FacilityIssue` | Create, assign, resolve, search, update, delete | 13 fields, status and resolution rules |
| Search behavior | Student/admin/staff/payment/schedule/issue/attendance forms | Type partial, regex punctuation and no-match queries | Immediate literal filter, empty-state text, correct row selection |
| IDs and file outputs | `IdGenerator`, `data/id-sequences.txt`, relevant data files | Add then delete and add again in test copy | No ID reuse; correct record written |
| File integrity and backups | `DataMigrationService`, `data/backups/*` | Migrate legacy copies twice | Backups preserved and second run idempotent |
