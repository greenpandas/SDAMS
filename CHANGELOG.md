# Changelog

## 2 December 2026 - Source audit and reliability pass

- Added successful-login confirmation with the account name and role and guarded against duplicate dashboard launches.
- Added live filtering, safe literal matching, first-result selection/scrolling, and empty-result feedback to generic record tables and account/staff/payment tables.
- Added automatic ID generation with a persistent high-water ledger for student, administrator, class, equipment, and facility-issue records.
- Removed stored password population from student/administrator edit forms; blank password on update retains the existing password.
- Changed payment deletion from deleting every payment for a student to deleting only the selected transaction; replacement uses a temporary file and atomic move where supported.
- Propagated write success/failure for the modified user, booking, payment, equipment, rating, and attendance operations.
- Changed attendance student lookup to use `users.txt` instead of the duplicate `students.txt` snapshot.
- Corrected manager revenue display to Malaysian ringgit and expanded role totals for attendance and facilities officers.
- Added repository status, traceability, test-results, screenshot, demo-account, schema, changelog, and code-analysis report documents.

### Not completed / not verified

- Ant/Javac build, GUI launch, interactive tests, and screenshot capture were blocked by the missing Java and Ant toolchain.
- The broader requested class, dropdown, attendance, payment-ID, rescheduling, staff-CRUD, equipment-stock, issue-status, and filtered-report features remain partial or unimplemented; see the traceability matrix.
- Existing text data schemas were not changed. The new ID ledger is additive.
