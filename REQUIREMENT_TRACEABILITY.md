# Requirement Traceability

**Review date:** 2 December 2026. Source claims were checked against the repository. A checksum-verified portable JDK 26/Ant 1.10.18 completed `ant clean jar`, and the configured JAR opened the login window; role-specific runtime evidence is unavailable.

| ID | Requirement group | Status | Source evidence / gap |
|---|---|---|---|
| SH-01 | Six-role login and correct dashboard routing | Partial | `gui.LoginForm#createDashboard`; cannot run |
| SH-02 | Success message names user and role | Partial | `gui.LoginForm#authenticateAndOpenDashboard`; uncompiled |
| SH-03 | Generic invalid message, retain login, clear password only | Partial | `gui.LoginForm`; uncompiled |
| SH-04 | Single login attempt opens at most one dashboard | Partial | Login guard and disabled button; uncompiled |
| SH-05 | Logout on every dashboard | Partial | `AdminMenuForm`, `ManagerMenuForm`, `StudentMenuForm`, `InstructorMenuForm`, `AttendanceOfficerDashboard`, `FacilitiesMenuForm` |
| SH-06 | Passwords not displayed in tables, logs, reports, or edit forms | Partial | GUI account tables omit password; selection no longer populates the password field. Plaintext remains in `data/users.txt` |
| SE-01 | Live search, selection, scroll, no-match state, safe special characters | Partial | `FileTableForm`; student, administrator, staff, and payment tables now filter live. Other screens are not covered |
| SE-02 | Search all relevant fields for each entity | Partial | Staff and payments search displayed columns; remaining entity-specific searches are absent |
| DD-01 | Human-readable foreign-key dropdowns across workflows | Not implemented | Student booking, cancellation, rating, payment, and attendance use typed IDs |
| ID-01 | Central, persistent, non-reusing ID generation | Partial | `service.IdGenerator`; first-field scans and persisted high-water marks; no locking across processes |
| ID-02 | Automatic IDs for student/admin/class/equipment/issue | Partial | Wired to those GUI forms; runtime unverified |
| ID-03 | Automatic booking/payment/attendance/rating IDs and all officer/user IDs | Not implemented | Current record formats lack these IDs and staff CRUD is absent |
| ST-01 | Future-only booking, duplicate prevention, capacity and conflicts | Partial | Active duplicate check exists; no future check, capacity, conflict, or selector |
| ST-02 | Active-booking cancellation with confirmation and history | Partial | Confirmation/status update exists; student still types class ID |
| ST-03 | Rescheduling workflow | Not implemented | No workflow |
| ST-04 | Class-eligible instructor rating and history | Partial | Rating exists but accepts a typed instructor ID and has no class eligibility/history |
| ST-05 | Student payment history / transaction entry | Partial | Read-only student payment history exists; no student transaction entry |
| IN-01 | Instructor schedule CRUD, future/conflict validation, full schedule fields | Partial | Basic create/view only; no instructor identity or capacity |
| IN-02 | Instructor-only ratings, filters, average, distribution | Partial | All ratings are displayed; no scoped filter/statistics |
| IN-03 | Facility issue category/priority/status/equipment and CRUD | Partial | Create/view with ID and description only |
| MG-01 | Administrator CRUD and destructive confirmation | Partial | CRUD form; writes now report failure; unverified |
| MG-02 | Staff filtering and totals for every staff role | Partial | Staff search and expanded role totals; role/name filter control is absent |
| MG-03 | Month/year revenue filters, registration count, CSV export | Partial | Aggregate and CSV export exist; filters and registration totals absent |
| AD-01 | Student CRUD, automatic ID, attendance source synchronization | Partial | User-file CRUD, generated IDs; `students.txt` remains stale but attendance reads `users.txt` |
| AD-02 | Instructor and facilities-officer CRUD | Not implemented | No relevant UI/service |
| AD-03 | Payment dropdown, transaction IDs, positive BigDecimal, search, one-record deletion | Partial | Positive amount/date validation, live search, selected-record deletion; typed student ID and no payment ID |
| AT-01 | Class-first selection and eligible student dropdown | Not implemented | No class-linked attendance |
| AT-02 | Present/Absent/Late and duplicate prevention | Partial | Status selector and duplicate student/date check; no class session |
| AT-03 | Attendance correction, filters, summaries | Partial | Dashboard counts only; no correction or requested filters |
| FA-01 | Equipment ID/name/category/quantity/condition/location/reorder level CRUD | Partial | ID/name add/view only |
| FA-02 | Stock report and low-stock highlighting | Not implemented | No quantity/reorder data or report |
| FA-03 | Issue workflow, status transitions, resolution notes/date and filters | Not implemented | Two-column issue file only |
| DT-01 | Required demonstration record counts, multiple months, 6+ future classes | Partial | Counts exist for most record categories, but payments are November only and only two classes are future at review time |
| DT-02 | Preserve/backup existing data before schema change | Implemented | No existing records or formats were changed; ledger was added separately |
| DI-01 | One student source | Partial | Attendance now uses `users.txt`; duplicate student/staff snapshot files remain |
| DI-02 | Write result propagation and success only after successful write | Partial | Boolean results added/propagated for modified login-adjacent CRUD, booking, payment, equipment, and attendance paths; other legacy paths remain |
| DI-03 | File read errors surfaced instead of empty success | Partial | `FileTableForm` labels read errors; several services still return empty lists on read failure |
| DI-04 | Input cannot corrupt CSV records | Partial | Student/admin services reject delimiters; other legacy writers are inconsistent |
| DI-05 | Stable paths when launched outside project root | Not implemented | File access still uses relative `data/...` paths |
| VE-01 | Full Ant build and application startup | Implemented | `ant clean jar` compiled 44 source files; `java -jar dist/SDAMS.jar` opened `SDAMS - Login` |
| VE-02 | Positive/negative GUI tests for every role | Partial | Only login-window startup was smoke-tested; credential and role workflows were not exercised |
| VE-03 | Runtime screenshots and output evidence | Partial | No screenshots captured; checklist remains recommendations only |
| RP-01 | Status, traceability, tests, screenshot checklist, credentials, schema, changelog | Implemented | New Markdown files in repository root |
| RP-02 | Complete source-based PDF and editable source | Partial | PDF and Markdown source supplied; runtime verification sections explicitly marked not run |

## Source evidence for OOP requirements

| OOP concept | Source evidence | Finding |
|---|---|---|
| Encapsulation | `src/model/User.java` | Private user attributes with getters/setters |
| Inheritance | `Student`, `Instructor`, `Administrator`, `Manager`, `AttendanceOfficer`, `FacilitiesOfficer` extend `User` | Role hierarchy exists, though subclasses are mostly data-empty |
| Service abstraction | `src/service/BookingService.java` | Booking/cancellation methods exist but directly read text files and call `FileManager` |
| Method overriding | `DefaultTableModel.isCellEditable` overrides in GUI forms | Used to make table data read-only |
| Automatic ID generation | `src/service/IdGenerator.java` | Prefix-aware scan plus persistent high-water file |
| Write failure handling | `src/filehandling/FileManager.java` | Append methods return booleans; several legacy callers still ignore results |
