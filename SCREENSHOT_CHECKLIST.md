# Screenshot Capture Checklist

**Capture status:** No application screenshots were captured. Java/Ant are unavailable in the current environment, so each item below is a recommendation, not completed evidence. Never capture account passwords or the contents of the password column in `users.txt`.

## Shared

- [ ] 01 Login interface
- [ ] 02 Successful login message
- [ ] 03 Invalid login message with password cleared and login still open
- [ ] 04 Logout confirmation and return to login

## Manager

- [ ] 05 Manager dashboard
- [ ] 06 Administrator create/search/update/delete
- [ ] 07 Staff search and role filtering
- [ ] 08 Staff totals by role
- [ ] 09 Monthly/yearly revenue filtering
- [ ] 10 Payment count, class-registration count, and revenue total
- [ ] 11 CSV export success

## Administrator

- [ ] 12 Student create/search/update/delete
- [ ] 13 Instructor create/search/update/delete
- [ ] 14 Facilities Officer create/search/update/delete
- [ ] 15 Payment creation and filtered payment history

## Student

- [ ] 16 Available-class dropdown
- [ ] 17 Successful booking
- [ ] 18 Duplicate/invalid booking rejection
- [ ] 19 Active-booking cancellation dropdown
- [ ] 20 Successful cancellation
- [ ] 21 Rescheduling workflow
- [ ] 22 Instructor/class rating dropdown
- [ ] 23 Successful rating
- [ ] 24 Rating history
- [ ] 25 Student payment history or payment entry

## Instructor

- [ ] 26 Schedule creation with automatic ID
- [ ] 27 Schedule search/update/cancellation
- [ ] 28 Ratings table with student and class context
- [ ] 29 Rating filters and average
- [ ] 30 Facility issue creation with automatic ID
- [ ] 31 Issue update/delete and status view

## Attendance Officer

- [ ] 32 Class dropdown
- [ ] 33 Eligible-student dropdown
- [ ] 34 Successful attendance record
- [ ] 35 Duplicate attendance rejection
- [ ] 36 Attendance correction
- [ ] 37 Attendance search/filter
- [ ] 38 Attendance summary

## Facilities Officer

- [ ] 39 Equipment creation with automatic ID
- [ ] 40 Equipment search/update/delete
- [ ] 41 Stock report and low-stock indicator
- [ ] 42 Facility issue list
- [ ] 43 Issue status update
- [ ] 44 Resolved issue with resolution notes

## Code and output evidence

- [ ] 45 User encapsulation
- [ ] 46 User-role inheritance
- [ ] 47 BookingService abstraction
- [ ] 48 Swing method overriding
- [ ] 49 Automatic ID generator and persisted sequence
- [ ] 50 File write success/failure handling
- [ ] 51 Updated text-file records (do not expose passwords)
- [ ] 52 Exported payment CSV
- [ ] 53 Backup/migration files if schemas change

## Recommended capture order

1. Login, invalid credentials, successful message, and logout.
2. Role dashboards in this order: Manager, Administrator, Student, Instructor, Attendance Officer, Facilities Officer.
3. CRUD/search forms, followed immediately by their validation or success dialogs.
4. Booking, rating, payment, schedule, attendance, equipment, and issue workflows.
5. Reports and CSV output.
6. Short code excerpts for OOP, ID generation, and write-result handling.
7. Final text-file schemas/output, with passwords and personal information redacted.

Capture a screenshot only after building the final source and completing the corresponding GUI test. Items that are not implemented must not be staged as if they were working.
