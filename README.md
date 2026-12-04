# SDAMS - Self Defence Academy Management System

SDAMS is a Java Swing desktop application for managing a self-defence academy. It supports role-based login, file-backed business records, student and staff operations, class scheduling, attendance, payments, bookings, equipment, facility issues and ratings.

## Implementation Status

SDAMS is a coursework prototype with six role dashboards and file-backed workflows. Several rubric items remain partial or unimplemented; this README summarizes the current source-visible workflows and data formats. Older status reports may not reflect the current source.

| Area | Status |
|---|---|
| Authentication and role routing | Implemented; demo credentials are plaintext in the data file |
| Manager and administrator workflows | Partial; account CRUD and payment workflows exist, but staff CRUD and period-filtered reports are absent |
| Student workflows and bookings | Partial; booking, cancellation and history exist; rescheduling and student payment entry are absent |
| Instructor, attendance and facilities workflows | Partial; schedule management, class-linked attendance and issue CRUD exist; equipment inventory remains basic |
| Payments, ratings and reports | Partial; payment records, ratings and CSV export exist with schema and eligibility limitations |
| Persistence | Text files; no transactions or locking |
| University rubric coverage | Not complete; see traceability report |

## Architecture

```text
Java Swing GUI
      |
      v
Service Layer
      |
      v
FileManager
      |
      v
Text files in data/
```

SDAMS intentionally remains file-based. No database or replacement persistence framework is introduced.

## Technology

- Java
- Java Swing
- NetBeans-compatible Ant build
- `FileManager` and text-file persistence
- Git/GitHub

## Project Structure

```text
src/
  gui/             Swing forms and dashboard components
  service/         Business logic and validation
  filehandling/    FileManager text-file persistence
  model/           User, role and domain classes
data/
  users.txt        Accounts and login credentials
  students.txt     Duplicate student snapshot; current account workflows use users.txt
  staff.txt        Duplicate staff snapshot
  classes.txt      Class schedules
  bookings.txt     Student bookings
  attendance.txt   Attendance records
  payments.txt     Payment records
  equipment.txt    Equipment inventory
  issues.txt       Facility issue reports
  ratings.txt      Student ratings
  id-sequences.txt Persisted high-water marks for generated IDs
  instructor-profiles.txt Instructor specialisations
  backups/         Checked-in pre-migration snapshots
docs/              Audit and submission documentation
```

## Text-File Formats

Current records are headerless comma-delimited lines. The schema below reflects the current source and checked-in data. `DATA_SCHEMA.md` is an earlier report and may not match current files or legacy migration behavior.

| File | Current fields, in order |
|---|---|
| `users.txt` | `userId,username,password,name,role` |
| `students.txt`, `staff.txt` | Duplicate five-field snapshots; not the authoritative active account store |
| `classes.txt` | `classId,className,date,startTime,instructorId,durationMinutes,status,capacity,location` |
| `bookings.txt` | `studentId,classId,status` |
| `attendance.txt` | `studentId,classId,date,status,recordedAt` |
| `payments.txt` | `studentId,amount,date` |
| `ratings.txt` | `studentId,instructorId,classId,rating,ratedAt` |
| `equipment.txt` | `equipmentId,name` |
| `issues.txt` | `issueId,reporterId,reportedBy,category,description,equipmentId,location,priority,reportedDate,status,assignedTo,resolutionNotes,resolvedDate` |
| `id-sequences.txt` | `prefix,highestReservedNumber` |
| `instructor-profiles.txt` | `instructorId,specialisation` |

Facility issue and class/attendance/rating formats have checked-in legacy backups under `data/backups/`. Text files have no general CSV escaping, transaction, or referential-integrity layer. `users.txt` contains plaintext demo passwords; do not use real credentials.

## Demo Accounts

Usernames are listed in `DEMO_CREDENTIALS.md`. Passwords are intentionally omitted from documentation; the current demo `users.txt` stores plaintext credentials and should be treated as sensitive local demo data.

| Role | Username |
|---|---|
| Manager | `manager` |
| Administrator | `admin1`, `admin2`, `admin3` |
| Instructor | `instructor1`, `instructor2`, `instructor3` |
| Attendance Officer | `attendance1`, `attendance2` |
| Facilities Officer | `facilities1`, `facilities2` |
| Student | `student1` through `student20` |

Demo names and records are stored in Malaysian academic context.

## Role Workflows

### Manager
- Add, search, update and delete administrator accounts.
- View/search staff and see dashboard counts.
- View aggregate revenue/staff summaries and export payments to CSV.
- Reports do not provide month/year revenue filters or class-registration totals.

### Administrator
- Add, search, update and delete students.
- Add payments from a student dropdown; search and delete one selected payment row.
- View staff and dashboard student/payment/staff counts.
- Instructor and Facilities Officer CRUD are not available.

### Instructor
- Create schedules and separately view, filter, update/reschedule or cancel schedules.
- View instructor-scoped ratings and averages.
- Report a basic facility issue; full issue maintenance is available in the Facilities Officer workflow.

### Student
- View future scheduled classes, book, review booking history and cancel active bookings.
- View personal payment and attendance history.
- Rate an eligible booked instructor/class from 1 to 5.
- Student-side rescheduling and payment entry are not available.

### Attendance Officer
- Select a scheduled class and an actively booked student, then record Present, Absent or Late.
- Search/filter attendance and correct existing linked records.
- Review date-period summaries; legacy records without class IDs cannot be corrected in the table.

### Facilities Officer
- Add and view equipment records (currently ID and name only).
- Create, search, filter, edit, resolve and delete facility issues.
- Quantity, condition, reorder-level and stock-report workflows are not implemented.

## GUI

The GUI uses `UiTheme` for shared colors, typography, cards, sidebars, headers and styled tables. Dashboards provide role-specific KPIs and recent-record panels. Management forms use Swing tables and dialogs rather than introducing another presentation framework.

## Running the Application

1. Open the repository in NetBeans as an existing Java project.
2. Ensure the working directory contains `data/`.
3. Run `src/gui/LoginForm.java`, or build and run the default Ant project.
4. Sign in with a demo credential above.

By default, SDAMS reads files from `data/` under the working directory. Set
`SDAMS_DATA_DIR` or the JVM property `-Dsdams.dataDir` to use another data
directory when launching the application.

Alternative from a terminal that has the JDK and Ant configured:

```bash
ant clean jar
ant run
```

When running directly with `javac`, compile under `src` and include the project working directory as the application base so relative `data/...` paths resolve correctly.

## Validation and Security

- Validation is implemented in several GUI/service paths, but legacy console paths do not consistently reuse it.
- Schedule creation checks date/time windows, operating hours, capacity and instructor overlap.
- Booking requires a future scheduled class and checks duplicate active booking; it does not enforce stored class capacity.
- Payment service checks a positive amount and ISO date; rating values are 1–5; attendance status is Present/Absent/Late.
- Generated account, class, equipment and issue IDs use `IdGenerator` with a persistent high-water file. IDs are previews until save and other record types have no generated ID.
- Passwords are omitted from account tables, but are stored and compared in plaintext in `users.txt`; do not use real credentials.
- Service-level role authorization is not implemented. Login routing alone is not an authorization boundary.

Authentication remains a local text-file demo. Passwords are stored and compared in plaintext, and service-level role authorization is not implemented.

## Testing Coverage

The historical `TEST_RESULTS.md` records a successful Ant build with JDK 26/Ant 1.10.18 and a login-window startup smoke check. This analysis did not rerun the build or GUI; role workflows remain unverified. Three standalone Java test programs are present under `test/`; two overwrite and restore files under `data/`, so run them only against disposable copies. See `TEST_RESULTS.md` and `SCREENSHOT_CHECKLIST.md` for prior results and evidence suggestions.

The historical `TEST_RESULTS.md` records prior build and startup results; it does not verify the current state or role-specific workflows.

## System Limitations

- Text files provide no transactions or concurrent multi-user locking.
- Password storage is suitable for demonstration, not production deployment.
- Data integrity depends on comma-free fields and consistent record schemas.
- Local file writes depend on the application's working directory.
- There is no automated database-backed audit log.

## Future Improvements

- Add automated JUnit and UI smoke tests.
- Add CSV/PDF report export.
- Add password hashing and account-lockout controls.
- Add an audit/activity log file.
- Add transaction-safe file writes and record locking.
- Introduce optional backups and data reset tools.

## Assessment Documentation

Earlier reviews remain available in `docs/SDAMS_UNIVERSITY_PROJECT_UPGRADE_PLAN.md` and `docs/SDAMS_FINAL_SUBMISSION_READINESS.md`. Where older reports differ, use the current source and the schema/workflow summary in this README.
