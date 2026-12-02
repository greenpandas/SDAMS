# SDAMS Final Implementation Status

**Assessment date:** 2 December 2026<br>
**Repository:** `greenpandas/SDAMS`
**Status basis:** source inspection, text-file checks, a successful `ant clean jar`, and a login-window startup smoke check. The checksum-verified JDK 26 and Ant 1.10.18 were run from a temporary directory; role-specific workflows were not manually exercised.

## Status summary

| Status | Meaning |
|---|---|
| Implemented | Verified in the running GUI and persistence layer |
| Partial | Some source-level behavior exists, but required behavior is absent or not runtime-verified |
| Not implemented | No adequate implementation was found in the repository |
| Blocked | Verification could not be completed because the required tool or environment is unavailable |

**No GUI workflow is marked Implemented in this report.** Source changes described below are pending compilation and interactive verification.

## Shared login, navigation, and security

| Requirement | Status | Evidence / limitation |
|---|---|---|
| Role-based login and dashboard routing | Partial | `src/gui/LoginForm.java`, `src/service/UserService.java`; routing exists for six roles, but cannot be run here |
| Successful login confirmation including name and role | Partial | Added in `LoginForm.authenticateAndOpenDashboard`; compiled, but the credential flow was not manually exercised |
| Generic invalid-login message; keep form open; clear password only | Partial | Source behavior in `LoginForm`; unverified at runtime |
| Prevent a second dashboard from one login attempt | Partial | Login action is guarded and disabled while authentication runs; unverified |
| Logout action on each role dashboard | Partial | Present in all six dashboard classes; role flows unverified |
| Passwords omitted from account tables and management edit fields | Partial | Student/administrator forms no longer copy stored password values into the password field; unverified |
| Password hashing, lockout, encrypted storage | Not implemented | `data/users.txt` contains plaintext demo passwords |
| One authoritative student source | Partial | Attendance lookup now uses `users.txt`; stale `students.txt` remains in the repository |

## Search and account management

| Requirement | Status | Evidence / limitation |
|---|---|---|
| Generic table search is live, case-insensitive, literal-safe, and selects/scrolls to first result | Partial | `src/gui/FileTableForm.java`; no-match and read-error labels added; runtime unverified |
| Administrator and student management search is live across visible columns | Partial | Row sorters and document listeners in the two management forms; runtime unverified |
| Staff search is live across ID/name/username/role | Partial | `src/gui/StaffViewForm.java`; runtime unverified |
| Payment search is live across table columns | Partial | `src/gui/PaymentManagementForm.java`; runtime unverified |
| First exact matching account is populated into edit controls | Partial | Table selection populates controls; no dedicated exact-match test could run |
| Manager administrator CRUD | Partial | Add/search/update/delete methods exist; ID generation and write-result handling improved; GUI unverified |
| Administrator student CRUD | Partial | User records are used; generated ID and update-password behavior improved; GUI unverified |
| Instructor/Facilities Officer staff CRUD | Not implemented | No staff CRUD form or service workflow |
| Automatic IDs for student, administrator, class, equipment, and issue records | Partial | `src/service/IdGenerator.java`, `data/id-sequences.txt`, and GUI entry points; only these existing forms are wired |
| IDs for manager, instructors, officers, bookings, payments, attendance, and ratings | Not implemented | Their create workflows or schemas do not support generated IDs |

## Role workflows

| Role / area | Status | Evidence / limitation |
|---|---|---|
| Student class booking, viewing, and cancellation | Partial | Booking service and dashboard exist. Booking/cancellation still require typed class IDs; no future-only selection, capacity, conflict, or rescheduling flow |
| Student instructor rating | Partial | 1-5 rating exists; selection is a manually typed instructor ID and rating is not tied to an eligible class |
| Student payment history | Partial | Student-specific history view exists; no payment-entry workflow for students |
| Instructor schedule creation | Partial | Basic class name/date/time form; class ID now generated. No discipline, instructor binding, duration, capacity, conflict checking, update, or cancellation workflow |
| Instructor ratings | Partial | Ratings can be viewed, but not scoped to the logged-in instructor and no filters/average |
| Instructor facility issues | Partial | Issue creation with generated ID exists. No category/priority/status/equipment, update, or deletion workflow |
| Manager administrator management | Partial | CRUD exists; no automated GUI execution |
| Manager staff report | Partial | Role totals exist for manager, administrators, instructors, attendance officers, and facilities officers; no role/name filters |
| Manager revenue report and CSV export | Partial | Aggregate and CSV export exist. Month/year filters and registration totals are absent |
| Administrator payments | Partial | Payment creation validates amount/date; search is live and deletion now targets one selected transaction. Student selection is still typed; no payment ID |
| Attendance recording | Partial | Present/Absent/Late and duplicate student/date checks exist; student lookup now uses `users.txt`. No class-first dropdown, booking eligibility, class reference, or correction workflow |
| Attendance summary and filters | Partial | Dashboard counts status totals; no full requested search dimensions or class/session summary |
| Facilities equipment inventory | Partial | Add/view exist and IDs are generated. Quantity, condition, location, reorder level, edit/delete, and low-stock reporting are absent |
| Facilities issue status workflow | Not implemented | Issues contain only ID and description; no state progression or resolution data |

## Data, build, and report requirements

| Requirement | Status | Evidence / limitation |
|---|---|---|
| Existing data preserved | Implemented | No original data file was rewritten or reseeded in this task |
| ID sequence ledger seeded from existing IDs | Partial | New `data/id-sequences.txt` added; first call scans known ID-bearing files and records the high-water mark |
| Updated future demonstration schedule | Not implemented | Existing `classes.txt` has 20 entries, only two future at the assessment timestamp |
| Data relation checks | Implemented | PowerShell audit found zero broken references for bookings, attendance, payments, or ratings |
| Build via `ant clean jar` | Implemented | Build succeeded; Ant compiled 44 source files and created `dist/SDAMS.jar` |
| Compile with Javac and launch configured main class | Implemented | The configured JAR launched successfully and opened `SDAMS - Login` |
| GUI role tests and screenshot capture | Partial | Login-window startup was smoke-tested; role workflows and screenshots were not captured |
| Requested PDF code-analysis report | Partial | Editable source and PDF generated; no app screenshots or runtime evidence included |

## Final limitation

The deliverable is an audited improvement pass, not a fully verified completion of the requested rubric. The Ant build and login-window startup succeeded, but role-specific GUI workflows remain untested. The missing functionality listed above must not be presented as complete in a university submission.
