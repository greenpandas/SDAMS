package service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import gui.ComboItem;
import model.ClassSchedule;
import model.Equipment;
import model.FacilityIssue;
import model.Rating;
import model.SessionContext;
import model.User;

public final class WorkflowServicesTest {

    private static final List<String> DATA_FILES = Arrays.asList(
            "users.txt", "classes.txt", "bookings.txt", "ratings.txt",
            "attendance.txt", "issues.txt", "equipment.txt",
            "id-sequences.txt", "payments.txt", "instructor-profiles.txt");

    private WorkflowServicesTest() {
    }

    public static void main(String[] args) throws Exception {
        Path data = Path.of("data");
        Map<String, byte[]> backups = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        Path backupDirectory = data.resolve("backups");
        Set<Path> existingBackupFiles = new HashSet<>();
        if (Files.exists(backupDirectory)) {
            try (java.util.stream.Stream<Path> paths = Files.list(backupDirectory)) {
                paths.forEach(existingBackupFiles::add);
            }
        }
        for (String file : DATA_FILES) {
            Path path = data.resolve(file);
            if (Files.exists(path)) {
                backups.put(file, Files.readAllBytes(path));
            } else {
                missing.add(file);
            }
        }
        try {
            runTests(data);
            System.out.println("WorkflowServicesTest: PASS (schedule, ratings, attendance, issues)");
        } finally {
            for (Map.Entry<String, byte[]> backup : backups.entrySet()) {
                Files.write(data.resolve(backup.getKey()), backup.getValue());
            }
            for (String file : missing) {
                Files.deleteIfExists(data.resolve(file));
            }
            if (Files.exists(backupDirectory)) {
                try (java.util.stream.Stream<Path> paths = Files.list(backupDirectory)) {
                    paths.filter(path -> !existingBackupFiles.contains(path))
                            .forEach(path -> {
                                try {
                                    Files.deleteIfExists(path);
                                } catch (java.io.IOException ex) {
                                    throw new IllegalStateException(ex);
                                }
                            });
                }
            }
        }
    }

    private static void runTests(Path data) throws Exception {
        Files.createDirectories(data);
        Files.writeString(data.resolve("payments.txt"), "",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("users.txt"),
                "S001,student,pw,Ada Student,Student\n"
                + "S002,student2,pw,Bea Student,Student\n"
                + "INS001,instructor,pw,Sam Instructor,Instructor\n"
                + "FAC001,facilities,pw,Lee Facilities,Facilities Officer\n"
                + "ADM001,admin,pw,Aria Administrator,Administrator\n"
                + "MGR001,manager,pw,Mei Manager,Manager\n"
                + "ATT001,attendance,pw,Adi Attendance,Attendance Officer\n",
                StandardCharsets.UTF_8);
        String[][] roleCredentials = {
            {"manager", "Manager"},
            {"admin", "Administrator"},
            {"student", "Student"},
            {"instructor", "Instructor"},
            {"facilities", "Facilities Officer"},
            {"attendance", "Attendance Officer"}
        };
        UserService authentication = new UserService();
        for (String[] credentials : roleCredentials) {
            User authenticated = authentication.login(credentials[0], "pw");
            assertTrue(authenticated != null
                    && credentials[1].equals(authenticated.getRole()),
                    "valid account can log in as " + credentials[1]);
        }
        assertTrue(authentication.login("manager", "wrong") == null,
                "invalid credentials do not authenticate");
        String initialUsers = Files.readString(data.resolve("users.txt"),
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("users.txt"), initialUsers
                + "malformed account row\n", StandardCharsets.UTF_8);
        boolean malformedUsersRejected = false;
        try {
            new filehandling.FileManager().readUsers();
        } catch (IllegalStateException ex) {
            malformedUsersRejected = ex.getMessage().contains("row 8");
        }
        assertTrue(malformedUsersRejected,
                "malformed account data fails explicitly instead of returning partial users");
        Files.writeString(data.resolve("users.txt"), initialUsers,
                StandardCharsets.UTF_8);
        List<Runnable> legacyWrites = Arrays.asList(
                () -> new StudentService().addStudent(),
                () -> new StudentService().updateStudent(),
                () -> new StudentService().deleteStudent(),
                () -> new ManagerService().addAdministrator(),
                () -> new ManagerService().updateAdministrator(),
                () -> new ManagerService().deleteAdministrator(),
                () -> new AdminService().manageStudents(),
                () -> new AdminService().managePayments(),
                () -> new FacilitiesService().addEquipment(),
                () -> new InstructorService().createSchedule());
        for (Runnable legacyWrite : legacyWrites) {
            boolean disabled = false;
            try {
                legacyWrite.run();
            } catch (UnsupportedOperationException ex) {
                disabled = ex.getMessage().contains("legacy console");
            }
            assertTrue(disabled,
                    "legacy console account mutations are explicitly disabled");
            assertEquals(initialUsers, Files.readString(data.resolve("users.txt"),
                    StandardCharsets.UTF_8),
                    "disabled legacy mutations do not alter accounts");
        }
        Path atomicTarget = data.resolve("atomic-target");
        Files.createDirectory(atomicTarget);
        Files.writeString(atomicTarget.resolve("sentinel.txt"), "preserve",
                StandardCharsets.UTF_8);
        boolean atomicWriteFailed = false;
        try {
            AtomicFileWriter.replaceLines(atomicTarget,
                    Arrays.asList("replacement"));
        } catch (java.io.IOException ex) {
            atomicWriteFailed = true;
        }
        assertTrue(atomicWriteFailed,
                "atomic replacement surfaces a destination failure");
        assertEquals("preserve", Files.readString(
                atomicTarget.resolve("sentinel.txt"), StandardCharsets.UTF_8),
                "failed atomic replacement preserves the existing destination");
        try (java.util.stream.Stream<Path> paths = Files.list(data)) {
            assertEquals(0L, paths.filter(path -> path.getFileName().toString()
                    .startsWith("sdams-") && path.getFileName().toString()
                    .endsWith(".tmp")).count(),
                    "failed atomic replacement cleans its temporary file");
        }
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalDate later = LocalDate.now().plusDays(2);
        Files.writeString(data.resolve("classes.txt"),
                "C001,Karate - Beginner," + tomorrow
                + ",18:00,INS001,60,Scheduled,1\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("bookings.txt"),
                "S001,C001,Booked\n", StandardCharsets.UTF_8);
        List<ComboItem> studentBookings = new DropdownService()
                .getStudentBookingOptions(new SessionContext(
                        "S001", "Ada Student", "Student"));
        assertEquals(1, studentBookings.size(),
                "student booking lookup returns only that student's records");
        assertTrue(studentBookings.get(0).toString().contains("Sam Instructor")
                && studentBookings.get(0).toString().contains("Karate - Beginner")
                && !studentBookings.get(0).toString().contains("C001")
                && !studentBookings.get(0).toString().contains("S001")
                && !studentBookings.get(0).toString().contains("INS001"),
                "student booking labels show class details without raw IDs");
        Files.writeString(data.resolve("ratings.txt"), "", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("attendance.txt"), "", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("issues.txt"), "", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("equipment.txt"), "", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("id-sequences.txt"), "CLS,0\nI,0\n",
                StandardCharsets.UTF_8);
        List<ComboItem> eligibleRatings = new DropdownService()
                .getEligibleRatingOptions(new SessionContext(
                        "S001", "Ada Student", "Student"));
        assertEquals(1, eligibleRatings.size(),
                "booked classes are eligible for rating");
        assertTrue(eligibleRatings.get(0).toString().contains("Sam Instructor")
                && eligibleRatings.get(0).toString().contains("Karate - Beginner")
                && !eligibleRatings.get(0).toString().contains("INS001"),
                "rating dropdown labels use instructor and class names");
        InstructorService schedules = new InstructorService(new SessionContext(
                "INS001", "Sam Instructor", "Instructor"));
        List<LocalTime> todaySlots = InstructorService.getAvailableSlots(LocalDate.now());
        LocalTime earliest = LocalTime.now().plusMinutes(30);
        for (LocalTime slot : todaySlots) {
            assertTrue(slot.getMinute() % 30 == 0,
                    "today slots use 30-minute increments");
            assertTrue(!slot.isBefore(LocalTime.of(7, 0))
                    && !slot.isAfter(LocalTime.of(21, 30)),
                    "today slots stay within operating hours");
            assertTrue(!slot.isBefore(earliest) || todaySlots.isEmpty(),
                    "today slots are rounded to at least 30 minutes ahead");
        }
        assertTrue(schedules.createSchedule("Karate - Intermediate",
                tomorrow, LocalTime.of(19, 0)), "valid schedule should save");
        assertTrue(!schedules.getAvailableSlots(tomorrow,
                "Judo - Fundamentals", 60, null).contains(LocalTime.of(19, 0)),
                "time options exclude instructor overlaps");
        assertTrue(!schedules.getAvailableSlots(tomorrow,
                "Judo - Fundamentals", 90, null).contains(LocalTime.of(18, 30)),
                "time options account for selected duration");
        ClassSchedule created = schedules.listSchedules("INS001").stream()
                .filter(row -> row.getClassId().startsWith("CLS"))
                .findFirst().orElseThrow(AssertionError::new);
        assertTrue(created.getClassId().matches("CLS\\d{3,}"),
                "schedule IDs use generated CLS prefix");
        assertEquals(60, created.getDurationMinutes(), "default duration is 60 minutes");
        assertEquals(20, created.getCapacity(),
                "existing schedule creation defaults to a 20-person capacity");
        assertEquals("Main Training Hall", created.getLocation(),
                "existing schedule creation defaults to the main training hall");
        assertEquals(1, schedules.getActiveBookingCount("C001"),
                "active class bookings are counted for cancellation warnings");
        String capacityScheduleId = IdGenerator.nextId("CLS");
        assertTrue(schedules.createSchedule(capacityScheduleId, "Judo - Fundamentals",
                later, LocalTime.of(17, 0), 60, 16, "Studio 2"),
                "capacity and location can be persisted for a schedule");
        ClassSchedule configured = schedules.getSchedule(capacityScheduleId);
        assertEquals(16, configured.getCapacity(),
                "custom capacity is retained");
        assertEquals("Studio 2", configured.getLocation(),
                "custom training room is retained");
        assertTrue(!schedules.createSchedule("Judo - Fundamentals",
                tomorrow, LocalTime.of(19, 0)),
                "overlapping schedules for an instructor are rejected");
        assertTrue(!schedules.createSchedule("Karate - Beginner",
                LocalDate.now().plusDays(8), LocalTime.of(19, 0)),
                "dates more than seven days away are rejected");
        assertTrue(!schedules.createSchedule("Karate - Beginner",
                tomorrow, LocalTime.of(21, 30), 60),
                "sessions cannot run past closing time");
        assertTrue(schedules.reschedule(created.getClassId(), later,
                LocalTime.of(19, 30)), "schedule can be rescheduled");
        assertTrue(schedules.cancelSchedule(created.getClassId()),
                "scheduled class can be cancelled");
        assertEquals(ClassSchedule.CANCELLED,
                schedules.getSchedule(created.getClassId()).getStatus(),
                "cancelled history is retained");
        assertTrue(new DropdownService().getFutureClassOptions().stream()
                .noneMatch(item -> created.getClassId().equals(item.getId())),
                "cancelled schedules do not appear in student booking choices");
        assertTrue(schedules.searchSchedules("", ClassSchedule.SCHEDULED).stream()
                .noneMatch(row -> ClassSchedule.CANCELLED.equals(row.getStatus())),
                "actionable schedule results omit cancelled history");
        assertTrue(schedules.createSchedule("Taekwondo - Beginner",
                later, LocalTime.of(20, 0)), "a separate valid schedule saves");
        ClassSchedule toComplete = schedules.listSchedules("INS001").stream()
                .filter(row -> "Taekwondo - Beginner".equals(row.getClassName()))
                .findFirst().orElseThrow(AssertionError::new);
        assertTrue(schedules.completeSchedule(toComplete.getClassId()),
                "scheduled class can be completed");

        StudentService students = new StudentService();
        assertTrue(students.submitRating(new SessionContext(
                "S001", "Ada Student", "Student"),
                "INS001", "C001", "5"),
                "eligible student can submit class-linked instructor rating");
        assertTrue(!students.submitRating(new SessionContext(
                "S001", "Ada Student", "Student"),
                "INS001", "C001", "4"),
                "duplicate rating for the same class is rejected");
        List<Rating> ratings = new RatingService().getRatings(
                new SessionContext("INS001", "Sam Instructor", "Instructor"), "");
        assertEquals(1, ratings.size(), "ratings are instructor-scoped");
        assertEquals("C001", ratings.get(0).getClassId(),
                "rating keeps its class link");
        assertEquals(5.0, new RatingService().average(
                new SessionContext("INS001", "Sam Instructor", "Instructor")),
                "instructor average is calculated");
        Files.writeString(data.resolve("ratings.txt"),
                Files.readString(data.resolve("ratings.txt"), StandardCharsets.UTF_8)
                + "S001,INS001,C001,4,2000-01-01T10:00\n"
                + "S002,INS001,C001,3,2000-01-01T10:00\n",
                StandardCharsets.UTF_8);
        User studentContext = new User(
                "S001", "student", "pw", "Ada Student", "Student");
        List<Rating> studentHistory =
                new RatingService().getStudentRatings(studentContext);
        assertEquals(2, studentHistory.size(),
                "student rating history is scoped to the requested student");
        assertTrue(studentHistory.stream()
                .allMatch(rating -> rating.getStudentId().equals("S001")),
                "student rating history does not expose another student's rating");
        assertTrue(studentHistory.get(0).getRatedAt()
                .isAfter(studentHistory.get(1).getRatedAt()),
                "student rating history is ordered most recent first");
        boolean unauthorizedRatingHistory = false;
        try {
            new RatingService().getStudentRatings(new User(
                    "S001", "instructor", "pw", "Ada Student", "Instructor"));
        } catch (IllegalArgumentException ex) {
            unauthorizedRatingHistory = ex.getMessage().contains(
                    "not authorised");
        }
        assertTrue(unauthorizedRatingHistory,
                "non-student sessions cannot read student rating history");

        AttendanceService attendance = new AttendanceService();
        SessionContext attendanceSession = new SessionContext(
                "ATT001", "Adi Attendance", "Attendance Officer");
        assertTrue(attendance.recordAttendance(attendanceSession, "S001", "C001",
                tomorrow.toString(), "Present"),
                "booked student attendance should be recorded");
        assertTrue(!attendance.recordAttendance(attendanceSession, "S001", "C001",
                tomorrow.toString(), "Absent"),
                "duplicate session attendance is rejected");
        assertTrue(attendance.correctAttendance(attendanceSession, "S001", "C001",
                tomorrow.toString(), "Late"),
                "existing attendance can be corrected");
        assertEquals(100.0, attendance.weeklyPercentage(
                attendanceSession, "S001", tomorrow),
                "late attendance counts in weekly percentage");
        assertEquals(100.0, attendance.monthlyPercentage(
                attendanceSession, "S001",
                java.time.YearMonth.from(tomorrow)),
                "late attendance counts in monthly percentage");
        SessionContext attendanceStudent = new SessionContext(
                "S001", "Ada Student", "Student");
        assertTrue(attendance.getAttendance(attendanceStudent,
                "S001", null, tomorrow, tomorrow).size() > 0,
                "students can view their own attendance records");
        boolean unauthorizedAttendanceRead = false;
        try {
            attendance.getAttendance(attendanceStudent,
                    "S002", null, tomorrow, tomorrow);
        } catch (IllegalArgumentException ex) {
            unauthorizedAttendanceRead = ex.getMessage().contains("not authorised");
        }
        assertTrue(unauthorizedAttendanceRead,
                "students cannot view another student's attendance");
        assertTrue(!attendance.recordAttendance(attendanceStudent, "S001",
                "C002", tomorrow.toString(), "Present"),
                "students cannot record attendance");
        Files.writeString(data.resolve("classes.txt"),
                Files.readString(data.resolve("classes.txt"), StandardCharsets.UTF_8)
                + "C002,Judo - Fundamentals," + tomorrow
                + ",20:00,INS001,60,Scheduled\n", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("bookings.txt"),
                Files.readString(data.resolve("bookings.txt"), StandardCharsets.UTF_8)
                + "S001,C002,Booked\n", StandardCharsets.UTF_8);
        assertTrue(attendance.recordAttendance(attendanceSession, "S001", "C002",
                tomorrow.toString(), "Absent"),
                "separate booked sessions on the same date can be recorded");
        Files.writeString(data.resolve("classes.txt"),
                Files.readString(data.resolve("classes.txt"), StandardCharsets.UTF_8)
                + "C003,Taekwondo - Beginner," + tomorrow
                + ",21:00,INS001,60,Cancelled\n", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("bookings.txt"),
                Files.readString(data.resolve("bookings.txt"), StandardCharsets.UTF_8)
                + "S001,C003,Booked\n", StandardCharsets.UTF_8);
        assertTrue(!attendance.recordAttendance(attendanceSession, "S001", "C003",
                tomorrow.toString(), "Present"),
                "attendance cannot be recorded for a cancelled class");

        FacilitiesService facilities = new FacilitiesService();
        SessionContext facilitiesSession = new SessionContext(
                "FAC001", "Lee Facilities", "Facilities Officer");
        assertTrue(facilities.addIssue(facilitiesSession, "I001", "",
                "Facilities Officer", "Safety", "Loose mat seam", "",
                "Dojo A", "High", LocalDate.now(), FacilityIssue.OPEN,
                "", "", null),
                "new issues are created");
        FacilityIssue newIssue = facilities.getIssues(facilitiesSession,
                null, null, null, null).get(0);
        boolean unauthorizedLegacyIssueRead = false;
        try {
            facilities.getIssues(null, null);
        } catch (IllegalArgumentException ex) {
            unauthorizedLegacyIssueRead = ex.getMessage().contains("session");
        }
        assertTrue(unauthorizedLegacyIssueRead,
                "legacy unscoped issue reads report the missing session");
        boolean unauthorizedIssueWrite = false;
        try {
            facilities.updateIssue(new SessionContext(
                    "MGR001", "Mei Manager", "Manager"), null);
        } catch (IllegalArgumentException ex) {
            unauthorizedIssueWrite = ex.getMessage().contains("not authorised");
        }
        assertTrue(unauthorizedIssueWrite,
                "non-Facilities sessions cannot modify facility issues");
        assertEquals(FacilityIssue.OPEN, newIssue.getStatus(),
                "new issues start Open");
        assertEquals("Safety", newIssue.getCategory(),
                "issues retain their requested category");
        assertEquals("High", newIssue.getPriority(),
                "issues retain their requested priority");
        assertEquals("Facilities Officer", newIssue.getReportedBy(),
                "issues retain their reporter");
        FacilityIssue updatedIssue = new FacilityIssue("I001", "", "Facilities Officer",
                "Safety", "Loose mat seam repaired", "", "Dojo A", "Critical",
                LocalDate.now(), FacilityIssue.RESOLVED, "FAC001",
                "Replaced the mat", LocalDate.now());
        assertTrue(facilities.updateIssue(facilitiesSession, updatedIssue),
                "complete issue details can be edited and resolved");
        assertEquals("Dojo A", facilities.getIssues(facilitiesSession,
                null, null, null, null).get(0).getLocation(),
                "issue location is saved");
        assertEquals("Critical", facilities.getIssues(facilitiesSession,
                null, null, null, null).get(0).getPriority(),
                "issue priority is saved");
        assertEquals("FAC001", facilities.getIssues(facilitiesSession,
                null, null, null, null).get(0).getAssignedTo(),
                "assigned officers are persisted by their underlying ID");
        assertTrue(!facilities.updateIssue(facilitiesSession,
                new FacilityIssue("I001", "",
                "Facilities Officer", "Safety", "Loose mat seam repaired", "",
                "Dojo A", "Critical", LocalDate.now(), FacilityIssue.RESOLVED,
                "FAC999", "Replaced the mat", LocalDate.now())),
                "issue cannot be assigned to an unknown facilities officer");
        assertTrue(!facilities.updateIssue(facilitiesSession,
                new FacilityIssue("I001", "",
                "Facilities Officer", "Safety", "Loose mat seam repaired", "",
                "Dojo A", "Critical", LocalDate.now(), FacilityIssue.RESOLVED,
                "", "Replaced the mat",
                LocalDate.now().minusDays(1))),
                "resolved date cannot precede reported date");
        assertEquals(1, facilities.getIssues(facilitiesSession,
                FacilityIssue.RESOLVED, "Safety", "Critical", "mat").size(),
                "issue category, priority and text filters work together");
        assertTrue(facilities.updateIssueStatus(facilitiesSession,
                "I001", FacilityIssue.IN_PROGRESS,
                "", null), "issue can move to In Progress");
        assertTrue(facilities.updateIssueStatus(facilitiesSession,
                "I001", FacilityIssue.RESOLVED,
                "Replaced the mat", LocalDate.now()),
                "resolution requires notes and date");
        assertTrue(!facilities.updateIssueStatus(facilitiesSession,
                "I001", FacilityIssue.RESOLVED,
                "", LocalDate.now()), "resolution cannot omit notes");
        assertTrue(facilities.updateIssueStatus(facilitiesSession,
                "I001", FacilityIssue.OPEN,
                "", null), "resolved issues can be reopened");
        assertEquals("Replaced the mat", facilities.getIssues(facilitiesSession,
                FacilityIssue.OPEN, null, null, null).get(0).getResolutionNotes(),
                "reopening retains the prior resolution notes");
        assertEquals(LocalDate.now(), facilities.getIssues(facilitiesSession,
                FacilityIssue.OPEN, null, null, null).get(0).getResolvedDate(),
                "reopening retains the prior resolution date");
        assertEquals(1, facilities.getIssues(facilitiesSession,
                FacilityIssue.OPEN, null, null, "mat").size(),
                "issue list supports status and text filtering");

        BookingService bookings = new BookingService();
        assertEquals(0, bookings.getRemainingPlaces("C001"),
                "active bookings consume the class capacity");
        assertTrue(!bookings.bookClass(new SessionContext(
                "S002", "Bea Student", "Student"), "C001"),
                "a full class rejects a new booking");
        Files.writeString(data.resolve("classes.txt"),
                Files.readString(data.resolve("classes.txt"), StandardCharsets.UTF_8)
                + "C004,Judo - Fundamentals," + later
                + ",18:00,INS001,60,Scheduled,1\n"
                + "C005,Taekwondo - Beginner," + tomorrow
                + ",20:00,INS001,60,Scheduled,5\n",
                StandardCharsets.UTF_8);
        assertTrue(new DropdownService().getReschedulableClassOptions(
                new SessionContext("S001", "Ada Student", "Student"),
                "C001").stream()
                .anyMatch(item -> "C004".equals(item.getId())),
                "eligible rescheduling classes include available sessions");
        assertTrue(new DropdownService().getReschedulableClassOptions(
                new SessionContext("S001", "Ada Student", "Student"),
                "C001").stream()
                .noneMatch(item -> "C005".equals(item.getId())),
                "rescheduling excludes sessions that overlap another booking");
        assertTrue(bookings.rescheduleBooking(new SessionContext(
                "S001", "Ada Student", "Student"), "C001", "C004"),
                "rescheduling atomically replaces an active booking");
        List<String> rescheduledRows = Files.readAllLines(data.resolve("bookings.txt"));
        assertTrue(rescheduledRows.contains("S001,C001,Rescheduled"),
                "rescheduling preserves the original booking as history");
        assertTrue(rescheduledRows.contains("S001,C004,Booked"),
                "rescheduling creates an active replacement booking");
        assertEquals(0, bookings.getRemainingPlaces("C004"),
                "a replacement booking consumes the destination capacity");

        EquipmentService inventory = new EquipmentService();
        Equipment heavyBag = inventory.addWithId(facilitiesSession,
                IdGenerator.nextId("E"), "Heavy Bag", "Training Equipment",
                4, "Good", "Dojo A", 2, true);
        boolean unauthorizedEquipmentWrite = false;
        try {
            inventory.update(new SessionContext(
                    "MGR001", "Mei Manager", "Manager"),
                    new Equipment(heavyBag.getEquipmentId(), heavyBag.getName(),
                            heavyBag.getCategory(), 4, heavyBag.getCondition(),
                            heavyBag.getLocation(), heavyBag.getReorderLevel(),
                            heavyBag.getLastUpdated(), true));
        } catch (IllegalArgumentException ex) {
            unauthorizedEquipmentWrite = ex.getMessage().contains("not authorised");
        }
        assertTrue(unauthorizedEquipmentWrite,
                "non-Facilities sessions cannot modify equipment");
        assertTrue(heavyBag.getEquipmentId().matches("E\\d{3,}"),
                "equipment identifiers are generated automatically");
        assertEquals("In Stock", heavyBag.getStockStatus(),
                "stock above reorder level is In Stock");
        assertTrue(inventory.update(facilitiesSession, new Equipment(heavyBag.getEquipmentId(),
                heavyBag.getName(), heavyBag.getCategory(), 2, "Good",
                heavyBag.getLocation(), 2, heavyBag.getLastUpdated(), true)),
                "equipment quantities and condition can be updated");
        assertEquals("Low Stock",
                inventory.find(heavyBag.getEquipmentId()).getStockStatus(),
                "stock at the reorder level is Low Stock");
        assertTrue(inventory.update(facilitiesSession, new Equipment(heavyBag.getEquipmentId(),
                heavyBag.getName(), heavyBag.getCategory(), 0, "Damaged",
                heavyBag.getLocation(), 2, heavyBag.getLastUpdated(), true)),
                "equipment can be updated to zero quantity and damaged condition");
        assertEquals("Out of Stock",
                inventory.find(heavyBag.getEquipmentId()).getStockStatus(),
                "zero quantity is Out of Stock");
        FacilitiesService equipmentIssues = new FacilitiesService();
        assertTrue(equipmentIssues.addIssue(facilitiesSession, "I002", "",
                "Facilities Officer", "Equipment", "Torn heavy bag",
                heavyBag.getEquipmentId(), "Dojo A", "High", LocalDate.now(),
                FacilityIssue.OPEN, "", "", null),
                "facility issues can reference inventory equipment");
        assertTrue(inventory.isReferencedByIssue(heavyBag.getEquipmentId()),
                "equipment issue references are detected");
        assertTrue(!inventory.delete(facilitiesSession, heavyBag.getEquipmentId()),
                "equipment referenced by an issue cannot be deleted");
        assertTrue(inventory.deactivate(facilitiesSession, heavyBag.getEquipmentId()),
                "referenced equipment can be deactivated instead of deleted");
        assertTrue(!inventory.find(heavyBag.getEquipmentId()).isActive(),
                "deactivation is persisted");

        StaffManagementService staffService = new StaffManagementService();
        SessionContext adminSession = SessionContext.fromUser(new User(
                "ADM001", "admin", "pw", "Aria Administrator", "Administrator"));
        User newInstructor = staffService.add(adminSession, "Instructor",
                "Nadia Instructor", "nadia.instructor", "coursework-pass",
                "Karate");
        assertTrue(newInstructor.getUserId().matches("INS\\d{3,}"),
                "instructor IDs are generated with the INS prefix");
        assertEquals("Karate", new DropdownService()
                .getInstructorSpecialisation(newInstructor.getUserId()),
                "instructor specialisation is saved to its profile file");
        assertTrue(staffService.update(adminSession, newInstructor.getUserId(),
                "Nadia Tan", "nadia.tan", "", "Taekwondo"),
                "staff updates retain the generated ID and allow password preservation");
        User updatedInstructor = staffService.getStaff(adminSession).stream()
                .filter(item -> item.getUserId().equals(newInstructor.getUserId()))
                .findFirst().orElseThrow(AssertionError::new);
        assertEquals("coursework-pass", updatedInstructor.getPassword(),
                "blank update password preserves the existing credential");
        assertEquals(newInstructor.getUserId(), updatedInstructor.getUserId(),
                "staff updates preserve the generated ID");
        assertEquals("Taekwondo", new DropdownService()
                .getInstructorSpecialisation(newInstructor.getUserId()),
                "updating an instructor synchronizes the profile file");
        assertTrue(staffService.delete(adminSession, newInstructor.getUserId()),
                "unreferenced instructors can be deleted");

        User newFacilitiesOfficer = staffService.add(adminSession,
                "Facilities Officer",
                "Farah Officer", "farah.officer", "coursework-pass", "");
        assertTrue(newFacilitiesOfficer.getUserId().matches("FAC\\d{3,}"),
                "facilities officer IDs are generated with the FAC prefix");
        assertTrue(new FacilitiesService().addIssue(facilitiesSession, "I003", "INS001",
                "Sam Instructor", "Plumbing", "Water leak in studio",
                "", "Studio 2", "High", LocalDate.now(), FacilityIssue.OPEN,
                newFacilitiesOfficer.getUserId(), "", null),
                "facility issues can be assigned to new facilities officers");
        FacilitiesService instructorIssues = new FacilitiesService();
        SessionContext instructorSession = new SessionContext(
                "INS001", "Sam Instructor", "Instructor");
        assertTrue(instructorIssues.createInstructorIssue(instructorSession,
                "Safety", "Loose mat edge", "", "Main Hall", "High"),
                "instructors can create issues scoped to their account");
        FacilityIssue ownIssue = instructorIssues.getInstructorIssues(
                instructorSession, "").stream()
                .filter(issue -> "Loose mat edge".equals(issue.getDescription()))
                .findFirst().orElseThrow(AssertionError::new);
        assertTrue(instructorIssues.updateInstructorIssue(instructorSession,
                ownIssue.getIssueId(), "Safety", "Mat edge secured", "",
                "Main Hall", "Medium"),
                "instructors can update their own open issue");
        assertTrue(instructorIssues.withdrawInstructorIssue(
                instructorSession, ownIssue.getIssueId()),
                "instructors can withdraw their own unassigned open issue");
        assertTrue(!instructorIssues.updateInstructorIssue(instructorSession,
                "I003", "Plumbing", "Changed assigned issue", "",
                "Studio 2", "High"),
                "instructors cannot update issues after assignment");
        boolean unauthorizedIssueQuery = false;
        try {
            instructorIssues.getInstructorIssues(
                    new SessionContext("S001", "Ada Student", "Student"), "");
        } catch (IllegalArgumentException ex) {
            unauthorizedIssueQuery = ex.getMessage().contains("not authorised");
        }
        assertTrue(unauthorizedIssueQuery,
                "students cannot query instructor issue records");
        assertTrue(staffService.deletionRestriction(adminSession,
                newFacilitiesOfficer.getUserId()).contains("unresolved issues"),
                "assigned officers cannot be deleted while issues are unresolved");
        StudentService studentManagement = new StudentService();
        assertTrue(studentManagement.deletionRestriction(
                adminSession, "S001").contains("operational history"),
                "students with operational records cannot be deleted");
        assertTrue(!studentManagement.addStudent(
                SessionContext.fromUser(new User("MGR001", "manager", "pw",
                        "Mei Manager", "Manager")),
                "S099", "Unauthorised", "unauthorised", "pw"),
                "Managers cannot perform Administrator-only Student management");

        PaymentService paymentService = new PaymentService();
        User studentSession = new User("S001", "student", "pw",
                "Ada Student", "Student");
        assertTrue(paymentService.addStudentPayment(
                SessionContext.fromUser(studentSession), "Membership", "",
                "45.25", LocalDate.now().toString(), "Card", "Receipt 102"),
                "a student can record a valid payment against their own account");
        List<model.Payment> studentPayments = paymentService.getStudentPayments(
                SessionContext.fromUser(studentSession));
        assertEquals(1, studentPayments.size(),
                "student payment history is scoped to the logged-in student");
        assertTrue(studentPayments.get(0).getPaymentId().startsWith("PAY"),
                "payments receive generated IDs");
        assertTrue(!paymentService.addStudentPayment(
                SessionContext.fromUser(studentSession), "Class Fee", "",
                "15.00", LocalDate.now().toString(), "Cash", ""),
                "class fees require a valid class selection");
        assertTrue(!paymentService.addStudentPayment(
                SessionContext.fromUser(new User("S002", "student2", "pw",
                        "Ada Student", "Student")),
                "Membership", "", "20.00", LocalDate.now().toString(),
                "Cash", ""),
                "payment submission rejects a session that does not match the account");
        RevenueReportService revenueReports = new RevenueReportService();
        SessionContext managerSession = SessionContext.fromUser(new User(
                "MGR001", "manager", "pw", "Mei Manager", "Manager"));
        model.RevenueReport monthlyReport = revenueReports.createReport(
                managerSession, "Monthly", LocalDate.now().getMonthValue(),
                LocalDate.now().getYear());
        assertEquals(1, monthlyReport.getPaymentCount(),
                "monthly revenue filters transactions by payment date");
        assertEquals("45.25", monthlyReport.getTotalRevenue().toPlainString(),
                "revenue totals use exact decimal arithmetic");
        assertTrue(monthlyReport.getRegistrationCount() > 0,
                "period report counts booked registrations for the class date");
        Path exportedReport = revenueReports.exportCsv(managerSession,
                "Monthly", LocalDate.now().getMonthValue(),
                LocalDate.now().getYear());
        assertEquals(2, Files.readAllLines(exportedReport).size(),
                "filtered CSV contains its header and only matching payments");

        String originalUsers = Files.readString(data.resolve("users.txt"),
                StandardCharsets.UTF_8);
        String originalPayments = Files.readString(data.resolve("payments.txt"),
                StandardCharsets.UTF_8);
        Path backupDirectory = data.resolve("backups");
        String legacyPayment = "S002,12.50," + LocalDate.now().minusDays(2);
        Files.writeString(data.resolve("payments.txt"),
                originalPayments + legacyPayment + System.lineSeparator(),
                StandardCharsets.UTF_8);
        LocalDate legacyDate = LocalDate.now().minusDays(1);
        Files.writeString(data.resolve("classes.txt"),
                "C009,Karate - Beginner," + legacyDate + ",18:00,INS001\n"
                + "C010,Karate - Intermediate," + legacyDate + ",19:00,INS001\n"
                + "C011,Judo - Fundamentals," + legacyDate.minusDays(1)
                        + ",18:00,INS001\n",
                StandardCharsets.UTF_8);
        String legacyClassRecord = "C009,Karate - Beginner,"
                + legacyDate + ",18:00,INS001\n"
                + "C010,Karate - Intermediate," + legacyDate + ",19:00,INS001\n"
                + "C011,Judo - Fundamentals," + legacyDate.minusDays(1)
                        + ",18:00,INS001";
        Files.writeString(data.resolve("bookings.txt"),
                "S001,C009,Booked\nS001,C011,Booked\n"
                + "S002,C009,Booked\nS002,C010,Booked\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("ratings.txt"), "S001,INS001,4\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("attendance.txt"),
                "S001," + legacyDate + ",Present\n"
                + "S002," + legacyDate + ",Absent\n", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("issues.txt"), "I009,Old issue\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("equipment.txt"), "E090,Heavy Bag\n",
                StandardCharsets.UTF_8);
        new DataMigrationService().migrateLegacyFiles();
        assertEquals(3, Files.readAllLines(data.resolve("classes.txt")).size(),
                "schema migration does not seed demo schedules");
        Equipment migratedEquipment = new EquipmentService().find("E090");
        assertEquals("Other", migratedEquipment.getCategory(),
                "legacy equipment receives a safe category default");
        assertEquals(0, migratedEquipment.getQuantity(),
                "legacy equipment receives a safe quantity default");
        assertEquals("Good", migratedEquipment.getCondition(),
                "legacy equipment receives a safe condition default");
        assertEquals("Not specified", migratedEquipment.getLocation(),
                "legacy equipment receives a safe location default");
        assertEquals(originalUsers, Files.readString(data.resolve("users.txt"),
                StandardCharsets.UTF_8),
                "schema migration preserves user records before optional demo seeding");
        new DataMigrationService().seedDemoData();
        List<String> seededUsers = Files.readAllLines(data.resolve("users.txt"));
        assertTrue(countRole(seededUsers, "Manager") >= 1,
                "demo seeding supplies a Manager account");
        assertTrue(countRole(seededUsers, "Administrator") >= 2,
                "demo seeding supplies two Administrator accounts");
        assertTrue(countRole(seededUsers, "Student") >= 6,
                "demo seeding supplies six Student accounts");
        assertTrue(countRole(seededUsers, "Instructor") >= 4,
                "demo seeding supplies four Instructor accounts");
        assertTrue(countRole(seededUsers, "Facilities Officer") >= 2,
                "demo seeding supplies two Facilities Officers");
        assertTrue(countRole(seededUsers, "Attendance Officer") >= 1,
                "demo seeding supplies an Attendance Officer");
        assertTrue(Arrays.asList(originalUsers.trim().split("\\R"))
                .stream().allMatch(seededUsers::contains),
                "demo seeding preserves existing valid accounts");
        List<String> migratedClasses = Files.readAllLines(data.resolve("classes.txt"));
        String[] migratedLegacyClass = migratedClasses.stream()
                .filter(line -> line.startsWith("C009,"))
                .findFirst().orElseThrow(AssertionError::new).split(",", -1);
        assertEquals(9, migratedLegacyClass.length,
                "legacy schedules migrate to the capacity and location schema");
        assertEquals("20", migratedLegacyClass[7],
                "legacy schedule capacity receives a safe default");
        assertEquals("Main Training Hall", migratedLegacyClass[8],
                "legacy schedule location receives a safe default");
        for (String discipline : Arrays.asList("Karate", "Judo",
                "Taekwondo", "MMA", "Self-Defence")) {
            long upcoming = migratedClasses.stream().filter(line -> {
                String[] fields = line.split(",", -1);
                if (fields.length < 7 || !"Scheduled".equals(fields[6])
                        || !fields[1].startsWith(discipline + " - ")) {
                    return false;
                }
                LocalDate date = LocalDate.parse(fields[2]);
                return !date.isBefore(LocalDate.now())
                        && !date.isAfter(LocalDate.now().plusDays(7));
            }).count();
            assertTrue(upcoming >= 2,
                    "explicit demo seeding adds two upcoming "
                    + discipline + " schedules");
        }
        assertTrue(Files.readAllLines(data.resolve("ratings.txt")).stream()
                .anyMatch(line -> line.startsWith("S001,INS001,,4,")),
                "legacy ratings remain unresolved rather than guessing a booking");
        assertTrue(Files.readAllLines(data.resolve("attendance.txt")).stream()
                .anyMatch(line -> line.startsWith("S001,C009," + legacyDate + ",Present,")),
                "migration links attendance when exactly one booking matches");
        assertTrue(Files.readAllLines(data.resolve("attendance.txt")).stream()
                .anyMatch(line -> line.startsWith("S002,," + legacyDate + ",Absent,")),
                "ambiguous attendance links remain empty");
        assertTrue(!new AttendanceService().correctAttendance("S002", "C009",
                legacyDate.toString(), "Present"),
                "ambiguous legacy attendance cannot be corrected against a guessed class");
        List<String> seededClasses = Files.readAllLines(data.resolve("classes.txt"));
        List<String> seededBookings = Files.readAllLines(data.resolve("bookings.txt"));
        for (String classRow : seededClasses) {
            String[] fields = classRow.split(",", -1);
            if (fields.length >= 7 && fields[0].startsWith("CLS")
                    && "Scheduled".equals(fields[6])) {
                long booked = seededBookings.stream().filter(line -> {
                    String[] booking = line.split(",", -1);
                    return booking.length >= 3 && booking[1].equals(fields[0])
                            && "Booked".equalsIgnoreCase(booking[2]);
                }).count();
                assertTrue(booked >= 2,
                        "new demo schedules have matching booked students");
            }
        }
        assertTrue(Files.readAllLines(data.resolve("ratings.txt")).stream()
                .anyMatch(line -> line.matches("S\\d+,INS\\d+,CLS\\d+,[1-5],.*")),
                "migration seeds class-linked demo ratings");
        assertTrue(Files.readAllLines(data.resolve("attendance.txt")).stream()
                .anyMatch(line -> line.matches("S\\d+,CLS\\d+,\\d{4}-\\d{2}-\\d{2},(Present|Late),.*")),
                "migration seeds class-linked demo attendance");
        assertTrue(Files.readAllLines(data.resolve("attendance.txt")).stream()
                .anyMatch(line -> line.matches("S\\d+,CLS\\d+,\\d{4}-\\d{2}-\\d{2},Absent,.*")),
                "demo attendance includes class-linked absences");
        assertTrue(Files.readAllLines(data.resolve("bookings.txt")).stream()
                .anyMatch(line -> line.endsWith(",Cancelled")),
                "demo seeding includes cancelled booking history");
        assertTrue(Files.readAllLines(data.resolve("bookings.txt")).stream()
                .anyMatch(line -> line.endsWith(",Rescheduled")),
                "demo seeding includes rescheduled booking history");
        assertTrue(Files.readAllLines(data.resolve("payments.txt")).stream()
                .filter(line -> line.split(",", -1).length == 8)
                .map(line -> line.split(",", -1)[5].substring(0, 4))
                .distinct().count() >= 2,
                "demo payments span multiple years");
        List<String> seededEquipment = Files.readAllLines(
                data.resolve("equipment.txt"));
        assertTrue(seededEquipment.stream().map(WorkflowServicesTest::stockStatus)
                .anyMatch("In Stock"::equals)
                && seededEquipment.stream().map(WorkflowServicesTest::stockStatus)
                        .anyMatch("Low Stock"::equals)
                && seededEquipment.stream().map(WorkflowServicesTest::stockStatus)
                        .anyMatch("Out of Stock"::equals),
                "demo equipment covers all stock levels");
        List<String> seededIssueRows = Files.readAllLines(data.resolve("issues.txt"));
        for (String expectedStatus : Arrays.asList("Open", "In Progress", "Resolved")) {
            assertTrue(seededIssueRows.stream().anyMatch(line -> {
                String[] fields = line.split(",", -1);
                return fields.length >= 13
                        && expectedStatus.equalsIgnoreCase(fields[9]);
            }), "demo issues cover " + expectedStatus + " status");
        }
        Map<String, List<String>> seededSnapshot = new LinkedHashMap<>();
        for (String file : DATA_FILES) {
            seededSnapshot.put(file, Files.readAllLines(data.resolve(file)));
        }
        Set<String> backupsBeforeSeedRerun = fileNames(backupDirectory);
        new DataMigrationService().seedDemoData();
        for (Map.Entry<String, List<String>> snapshot : seededSnapshot.entrySet()) {
            assertEquals(snapshot.getValue(),
                    Files.readAllLines(data.resolve(snapshot.getKey())),
                    "re-running demo seeding is idempotent for "
                    + snapshot.getKey());
        }
        assertEquals(backupsBeforeSeedRerun, fileNames(backupDirectory),
                "re-running unchanged demo seeding does not create redundant backups");
        List<String> migratedIssues = Files.readAllLines(data.resolve("issues.txt"));
        String[] migratedLegacyIssue = migratedIssues.stream()
                .filter(line -> line.startsWith("I009,"))
                .findFirst().orElseThrow(AssertionError::new).split(",", -1);
        assertEquals(13, migratedLegacyIssue.length,
                "legacy issues migrate to the complete 13-field schema");
        assertEquals("Legacy", migratedLegacyIssue[2],
                "legacy reporter information receives a safe default");
        assertEquals("Other", migratedLegacyIssue[3],
                "legacy category receives a safe default");
        assertEquals("Old issue", migratedLegacyIssue[4],
                "migration preserves legacy issue description");
        assertEquals("Not specified", migratedLegacyIssue[6],
                "legacy issue location receives a safe default");
        assertEquals("Medium", migratedLegacyIssue[7],
                "legacy issue priority receives a safe default");
        assertEquals("Open", migratedLegacyIssue[9],
                "legacy issue status receives a safe default");
        int classCount = Files.readAllLines(data.resolve("classes.txt")).size();
        int bookingCount = Files.readAllLines(data.resolve("bookings.txt")).size();
        int ratingCount = Files.readAllLines(data.resolve("ratings.txt")).size();
        int attendanceCount = Files.readAllLines(data.resolve("attendance.txt")).size();
        List<String> classesAfterMigration = Files.readAllLines(
                data.resolve("classes.txt"));
        List<String> bookingsAfterMigration = Files.readAllLines(
                data.resolve("bookings.txt"));
        List<String> ratingsAfterMigration = Files.readAllLines(
                data.resolve("ratings.txt"));
        List<String> attendanceAfterMigration = Files.readAllLines(
                data.resolve("attendance.txt"));
        new DataMigrationService().migrateLegacyFiles();
        assertEquals(classCount, Files.readAllLines(data.resolve("classes.txt")).size(),
                "re-running migration does not duplicate schedules");
        assertEquals(bookingCount, Files.readAllLines(data.resolve("bookings.txt")).size(),
                "re-running migration does not duplicate seed bookings");
        assertEquals(ratingCount, Files.readAllLines(data.resolve("ratings.txt")).size(),
                "re-running migration does not duplicate ratings");
        assertEquals(attendanceCount,
                Files.readAllLines(data.resolve("attendance.txt")).size(),
                "re-running migration does not duplicate attendance");
        assertEquals(classesAfterMigration,
                Files.readAllLines(data.resolve("classes.txt")),
                "re-running migration does not rewrite schedule schema");
        assertEquals(bookingsAfterMigration,
                Files.readAllLines(data.resolve("bookings.txt")),
                "re-running migration preserves bookings");
        assertEquals(ratingsAfterMigration,
                Files.readAllLines(data.resolve("ratings.txt")),
                "re-running migration preserves ratings");
        assertEquals(attendanceAfterMigration,
                Files.readAllLines(data.resolve("attendance.txt")),
                "re-running migration preserves attendance");
        List<String> migratedPayments = Files.readAllLines(
                data.resolve("payments.txt"), StandardCharsets.UTF_8);
        assertTrue(migratedPayments.size() >= 2,
                "legacy payment migration preserves existing and legacy records");
        assertTrue(migratedPayments.stream()
                .allMatch(line -> line.split(",", -1).length == 8),
                "migrated payments use the expanded eight-field schema");
        assertTrue(migratedPayments.get(0).equals(originalPayments.trim()),
                "existing expanded payment records are preserved");
        assertTrue(hasBackupWithContents(backupDirectory, "payments.txt",
                (originalPayments + legacyPayment + System.lineSeparator()).trim()),
                "migration keeps an exact backup of legacy payment records");
        assertTrue(Files.exists(backupDirectory
                        .resolve("classes.txt.pre-migration.bak")),
                "migration backup is available");
        assertTrue(hasBackupWithContents(backupDirectory, "classes.txt",
                legacyClassRecord),
                "migration preserves the exact pre-migration user file");
    }

    private static boolean hasBackupWithContents(Path directory, String prefix,
            String expected) throws Exception {
        try (java.util.stream.Stream<Path> paths = Files.list(directory)) {
            java.util.Iterator<Path> iterator = paths.iterator();
            while (iterator.hasNext()) {
                Path path = iterator.next();
                if (path.getFileName().toString().startsWith(prefix + ".pre-migration")
                        && Files.readString(path, StandardCharsets.UTF_8)
                                .trim().equals(expected)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long countRole(List<String> users, String role) {
        return users.stream().filter(line -> {
            String[] fields = line.split(",", -1);
            return fields.length >= 5 && role.equalsIgnoreCase(fields[4].trim());
        }).count();
    }

    private static Set<String> fileNames(Path directory) throws Exception {
        try (java.util.stream.Stream<Path> paths = Files.list(directory)) {
            return paths.map(path -> path.getFileName().toString())
                    .collect(java.util.stream.Collectors.toSet());
        }
    }

    private static String stockStatus(String row) {
        String[] fields = row.split(",", -1);
        if (fields.length < 7) {
            return "";
        }
        try {
            int quantity = Integer.parseInt(fields[3].trim());
            int reorderLevel = Integer.parseInt(fields[6].trim());
            if (quantity == 0) {
                return "Out of Stock";
            }
            return quantity <= reorderLevel ? "Low Stock" : "In Stock";
        } catch (NumberFormatException ex) {
            return "";
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected
                    + ", got " + actual);
        }
    }

    private static void assertTrue(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }
}
