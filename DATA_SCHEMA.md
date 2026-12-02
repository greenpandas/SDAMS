# SDAMS Text-File Data Schema

All records are comma-separated, headerless text. Commas and newlines in user-supplied values can corrupt these formats unless that workflow rejects them. Files are loaded using paths relative to the process working directory.

| File | Current fields | Notes and integrity limitations |
|---|---|---|
| `data/users.txt` | `userId,username,password,name,role` | Authoritative login/student source. Password is plaintext. |
| `data/students.txt` | `studentId,username,password,name,role` | Duplicate student snapshot; can drift from `users.txt`. Attendance now reads `users.txt`. |
| `data/staff.txt` | `userId,username,password,name,role` | Duplicate non-student snapshot; no demonstrated synchronization. |
| `data/classes.txt` | `classId,className,date,time` | No discipline, instructor, duration, end time, capacity, or status. |
| `data/bookings.txt` | `studentId,classId,status` | No booking ID, timestamp, or reschedule audit trail. |
| `data/attendance.txt` | `studentId,date,status` | No attendance ID or class/session reference. |
| `data/payments.txt` | `studentId,amount,date` | No payment ID, currency field, or transaction reference. |
| `data/ratings.txt` | `studentId,instructorId,rating` | No rating ID, class link, comment, or rating date. |
| `data/equipment.txt` | `equipmentId,name` | No category, quantity, condition, location, or reorder level. |
| `data/issues.txt` | `issueId,description` | No category, priority, equipment reference, reporter, status, or resolution. |
| `data/id-sequences.txt` | `prefix,highestReservedNumber` | New sidecar ledger for generated IDs; does not change existing file schemas. |

## Migration and preservation

- No existing data file was reseeded or rewritten during this audit.
- `data/id-sequences.txt` was added with high-water marks derived from current existing account, class, equipment, and issue IDs: `ADM=3`, `S=20`, `C=20`, `E=15`, `I=10`.
- The ID generator rescans known record files and persists the increased high-water mark before returning an ID. Reserved IDs may be skipped if a later record write fails; they are not reused.
- Existing schema changes, backups, and migrations were not needed. If a future feature adds identifiers or columns, it must first copy the original files and migrate every reader/writer together.

## Current demonstration data inventory

At the review timestamp there are 31 users (1 manager, 3 administrators, 3 instructors, 2 attendance officers, 2 facilities officers, 20 students), 20 classes, 20 bookings, 20 attendance records, 20 payments, 20 ratings, 15 equipment records, and 10 issues. The four checked relation files have no broken references. Only two class sessions are future-dated at the review timestamp, and all payments are in November 2026.
