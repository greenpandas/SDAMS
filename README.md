# SDAMS - Self Defence Academy Management System

SDAMS is a Java Swing desktop application for managing a self-defence academy. It supports role-based login, file-backed business records, student and staff operations, class scheduling, attendance, payments, bookings, equipment, facility issues and ratings.

## Implementation Status

SDAMS is a coursework prototype with role dashboards and file-backed workflows. Several rubric items remain partial or unimplemented; see `FINAL_IMPLEMENTATION_STATUS.md` and `REQUIREMENT_TRACEABILITY.md` for source-based findings and execution limits.

| Area | Status |
|---|---|
| Authentication and role routing | Implemented; demo credentials are plaintext in the data file |
| Manager and administrator workflows | Partial |
| Student workflows and bookings | Partial |
| Instructor, attendance and facilities workflows | Partial |
| Payments, ratings and reports | Partial |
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
  students.txt     Student records
  classes.txt      Class schedules
  bookings.txt     Student bookings
  attendance.txt   Attendance records
  payments.txt     Payment records
  equipment.txt    Equipment inventory
  issues.txt       Facility issue reports
  ratings.txt      Student ratings
  id-sequences.txt Persisted high-water marks for generated IDs
docs/              Audit and submission documentation
screenshots/       Presentation evidence
```

## Text-File Formats

| File | Format |
|---|---|
| `users.txt` | `ID,username,password,name,role` |
| `students.txt` | `studentID,username,password,name,Student` |
| `classes.txt` | `classID,name,date,time` |
| `bookings.txt` | `studentID,classID,status` |
| `attendance.txt` | `studentID,date,status` |
| `payments.txt` | `studentID,amount,date` |
| `equipment.txt` | `equipmentID,name` |
| `issues.txt` | `issueID,description` |
| `ratings.txt` | `studentID,instructorID,rating` |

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
- Manage administrator accounts.
- View and search staff.
- Generate revenue and staff reports.
- Review recent payments.

### Administrator
- Add, search, update and delete students.
- View staff.
- Add, search and delete payment records.
- Review live student/payment/staff KPIs.

### Instructor
- Create class schedules.
- View schedules and ratings.
- Report facility issues.

### Student
- View available classes.
- Book classes.
- View personal bookings.
- View personal payment history.
- Submit a rating from 1 to 5.

### Attendance Officer
- Record validated Present, Absent or Late attendance.
- View and filter attendance records.

### Facilities Officer
- View equipment.
- View facility issues.
- Add equipment when the corresponding GUI/service workflow is available.

## GUI

The GUI uses `UiTheme` for shared colors, typography, cards, sidebars, headers and styled tables. Dashboards provide role-specific KPIs and recent-record panels. Management forms use Swing tables and dialogs rather than introducing another presentation framework.

## Running the Application

1. Open the repository in NetBeans as an existing Java project.
2. Ensure the working directory contains `data/`.
3. Run `src/gui/LoginForm.java`, or build and run the default Ant project.
4. Sign in with a demo credential above.

Alternative from a terminal that has the JDK and Ant configured:

```bash
ant clean jar
ant run
```

When running directly with `javac`, compile under `src` and include the project working directory as the application base so relative `data/...` paths resolve correctly.

## Validation and Security

- Required text fields must be non-empty.
- Comma characters are rejected where they would corrupt text-file records.
- Student and staff IDs must exist where the workflow requires account lookup.
- Ratings accept only whole numbers from 1 to 5.
- Payment amounts must be positive numeric values.
- Payment dates must use `yyyy-MM-dd`.
- Attendance dates must use `yyyy-MM-dd`, and statuses are restricted to Present, Absent or Late.
- Generated account, class, equipment and issue IDs use `IdGenerator` and persisted high-water marks. Other record types do not yet have generated IDs.
- Passwords are not displayed in account tables or edit fields. Passwords remain plaintext in `users.txt`, so this application is not suitable for real accounts.

Authentication remains a demo text-file login suitable for a university desktop project. Passwords are not hashed and there is no network security layer.

## Testing Coverage

The Ant build passed with a temporary, checksum-verified JDK 26 and Ant 1.10.18, and the built JAR opened the login window. Role-specific GUI workflows have not been tested; see `TEST_RESULTS.md` for exact results and `SCREENSHOT_CHECKLIST.md` for recommended evidence:

- Login with every role and confirm role routing.
- CRUD a temporary student and administrator record.
- Add, search and delete a payment.
- Submit an invalid and valid rating.
- Record and view attendance.
- Create a schedule and report an issue.
- Add/view equipment and view issues.
- Re-run demo data to verify exact counts.
- Run compilation and the NetBeans build before submission.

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

See `docs/SDAMS_UNIVERSITY_PROJECT_UPGRADE_PLAN.md` for the P0/P1/P2 audit and `docs/SDAMS_FINAL_SUBMISSION_READINESS.md` for the final assessor report and one-week action plan.
