# SDAMS data migration notes

`ApplicationBootstrap.initialize()` runs `DataMigrationService.migrateLegacyFiles()`
once at application startup, before the login window opens. Normal startup does
not seed demo data. To request demo schedules and related booking, rating, and
attendance records, pass `--seed-demo-data` to the application entry point.
Migration is idempotent and only replaces files whose rows change.

| File | Current row shape | Legacy migration |
|---|---|---|
| `classes.txt` | `classId,name,date,time,instructorId,durationMinutes,status,capacity,location` | Adds missing fields; duration defaults to 60, capacity to 20, and location to `Main Training Hall`. A missing status is inferred from the class date, and past Scheduled classes become Completed. |
| `ratings.txt` | `studentId,instructorId,classId,rating,ratedAt` | Three-field rows preserve the score and receive an empty class ID and migration timestamp. The class is not guessed from booking history. |
| `attendance.txt` | `studentId,classId,date,status,recordedAt` | Legacy attendance is linked only if exactly one Booked class matches that student and date. Missing or ambiguous class links remain empty. |
| `issues.txt` | `issueId,reporterId,reportedBy,category,description,equipmentId,location,priority,reportedDate,status,assignedTo,resolutionNotes,resolvedDate` | Rows with fewer than 13 fields are expanded where possible; unknown metadata receives safe defaults, including `Legacy`, `Other`, `Not specified`, `Medium`, and `Open`. |
| `equipment.txt` | `equipmentId,name,category,quantity,condition,location,reorderLevel,lastUpdated,activeStatus` | Legacy two-field rows keep their ID and name; category defaults to `Other`, quantity and reorder level to `0`, condition to `Good`, location to `Not specified`, last-updated date to migration date, and active status to `Active`. |
| `payments.txt` | `paymentId,studentId,purpose,classId,amount,date,method,reference` | Legacy three-field rows keep Student ID, amount, and date; a generated `PAY` ID is added with purpose `Other`, no class, method `Cash`, and a migration reference. Rows with ambiguous or malformed field counts are retained unchanged. |
| `users.txt`, `bookings.txt`, `instructor-profiles.txt` | Existing application formats | Startup schema migration does not rewrite these files. Explicit demo seeding may append linked class and booking records. |

Malformed rows that do not meet the minimum recognized field count are retained
unchanged. No credentials are emitted by migration.

Before a migration rewrite, the source is copied to
`data/backups/<filename>.pre-migration.bak`. If that backup exists and differs
from the current source, migration creates a uniquely timestamped backup rather
than replacing either copy. Rewrites use a same-directory temporary file and
atomic replacement where supported, with a replacement fallback otherwise.
The current process uses idempotent row normalization rather than a separate
schema-version registry. Retain `data/backups/` until migrated files have been
verified.
