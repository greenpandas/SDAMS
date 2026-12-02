# Test Results

**Execution date:** 2 December 2026
**Environment:** Windows worktree. `ant`, `java`, and `javac` were not found on PATH. The NetBeans Ant build therefore could not be executed. No GUI test is marked passed.

| Test ID | Requirement | Preconditions | Input | Expected result | Actual result | Status | Evidence / recommendation |
|---|---|---|---|---|---|---|---|
| DATA-01 | Demo user inventory | `data/users.txt` present | Count users by role | 1 manager, 2+ admins, 3 instructors, 1+ attendance and facilities officers, 5+ students | 31 users: 1 manager, 3 administrators, 3 instructors, 2 attendance officers, 2 facilities officers, 20 students | Pass | PowerShell read-only record audit; screenshot not applicable |
| DATA-02 | Data foreign-key integrity | All record files present | Check booking, attendance, payment, rating references against `users.txt` and `classes.txt` | All references resolve | 0 invalid references in all four checked relations | Pass | PowerShell read-only record audit |
| DATA-03 | Future demonstration sessions | Assessment timestamp 2026-12-02 16:31 | Parse class date/time | At least six future classes | 2 future class records | Fail | `data/classes.txt`; refresh data and repeat |
| BUILD-01 | Ant compile/package | Ant and JDK installed | `ant clean jar` | Successful JAR build | `ant` command not recognized | Blocked | Install/configure required JDK and Ant; rerun |
| LOGIN-01 | Successful login confirmation and routing | Built application and demo account | Valid credentials for each role | One success message and correct dashboard | Not executable in this environment | Not Run | Capture success dialog and dashboard for each role |
| LOGIN-02 | Invalid login behavior | Login window open | Invalid username/password | Generic error, window remains, password cleared | Not executable in this environment | Not Run | Capture invalid-login dialog |
| SEARCH-01 | Live safe search | Built GUI with records | Type partial, exact, special-character and absent queries | Immediate filtering, first result selected/scrolled, empty result label | Source inspection only; no runtime test | Not Run | Test FileTable, student, admin, staff, payment tables |
| ID-01 | Automatic ID high-water behavior | Existing IDs and ledger present | Generate IDs after a deletion and malformed suffix | Next unique ID; deletion does not cause reuse | Source inspection only; Java could not run | Not Run | Verify `IdGenerator.nextId` with isolated temporary test data |
| CRUD-01 | Account create/update/delete | Administrator/manager dashboard | Add, edit without changing password, delete selected user | File updates only after successful write | Not executable in this environment | Not Run | Compare `users.txt` before/after; do not capture passwords |
| PAYMENT-01 | Delete one transaction | Payment history with two records for one student | Select and delete one payment | Exactly one matching transaction removed | Source inspection only; no runtime test | Not Run | Test identical and distinct payment rows |
| BOOK-01 | Cancel/rebook behavior | Student with booking history | Cancel then book same class again | Cancelled history retained; one active booking | Source inspection only; no runtime test | Not Run | Verify `bookings.txt` before/after |
| ATT-01 | Attendance write handling | Valid student and attendance file | Record valid and duplicate attendance | Success only after write; duplicate rejected | Not executable in this environment | Not Run | Test GUI and inspect `attendance.txt` |
| GUI-01 | Layout and role smoke tests | Built application and display | Open each dashboard/form at standard display scale | No clipped controls; flows complete | Application could not be launched | Not Run | Use `SCREENSHOT_CHECKLIST.md` |
| CSV-01 | CSV export | Payment records and writable output directory | Export manager report | CSV created and success message shown | Not executable in this environment | Not Run | Confirm `reports/payments_report.csv` contents |

## Test interpretation

- DATA-01 through DATA-03 were performed as read-only checks against the committed text files.
- The source changes have not been compiled or run. All code-path tests remain **Not Run** even where the source appears to implement the behavior.
- `reports/payments_report.csv` was not generated in this task.
