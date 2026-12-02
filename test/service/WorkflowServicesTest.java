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
import model.FacilityIssue;
import model.Rating;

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
        Files.writeString(data.resolve("users.txt"),
                "S001,student,pw,Ada Student,Student\n"
                + "S002,student2,pw,Bea Student,Student\n"
                + "INS001,instructor,pw,Sam Instructor,Instructor\n"
                + "FAC001,facilities,pw,Lee Facilities,Facilities Officer\n",
                StandardCharsets.UTF_8);
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalDate later = LocalDate.now().plusDays(2);
        Files.writeString(data.resolve("classes.txt"),
                "C001,Karate - Beginner," + tomorrow + ",18:00,INS001,60,Scheduled\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("bookings.txt"),
                "S001,C001,Booked\n", StandardCharsets.UTF_8);
        List<ComboItem> studentBookings = new DropdownService()
                .getStudentBookingOptions("S001");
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
                .getEligibleRatingOptions("S001");
        assertEquals(1, eligibleRatings.size(),
                "booked classes are eligible for rating");
        assertTrue(eligibleRatings.get(0).toString().contains("Sam Instructor")
                && eligibleRatings.get(0).toString().contains("Karate - Beginner")
                && !eligibleRatings.get(0).toString().contains("INS001"),
                "rating dropdown labels use instructor and class names");
        InstructorService schedules = new InstructorService("INS001");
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
        assertTrue(students.submitRating("S001", "INS001", "C001", "5"),
                "eligible student can submit class-linked instructor rating");
        assertTrue(!students.submitRating("S001", "INS001", "C001", "4"),
                "duplicate rating for the same class is rejected");
        List<Rating> ratings = new RatingService().getRatings("INS001", "");
        assertEquals(1, ratings.size(), "ratings are instructor-scoped");
        assertEquals("C001", ratings.get(0).getClassId(),
                "rating keeps its class link");
        assertEquals(5.0, new RatingService().average("INS001"),
                "instructor average is calculated");

        AttendanceService attendance = new AttendanceService();
        assertTrue(attendance.recordAttendance("S001", "C001",
                tomorrow.toString(), "Present"),
                "booked student attendance should be recorded");
        assertTrue(!attendance.recordAttendance("S001", "C001",
                tomorrow.toString(), "Absent"),
                "duplicate session attendance is rejected");
        assertTrue(attendance.correctAttendance("S001", "C001",
                tomorrow.toString(), "Late"),
                "existing attendance can be corrected");
        assertEquals(100.0, attendance.weeklyPercentage("S001", tomorrow),
                "late attendance counts in weekly percentage");
        assertEquals(100.0, attendance.monthlyPercentage("S001",
                java.time.YearMonth.from(tomorrow)),
                "late attendance counts in monthly percentage");
        Files.writeString(data.resolve("classes.txt"),
                Files.readString(data.resolve("classes.txt"), StandardCharsets.UTF_8)
                + "C002,Judo - Fundamentals," + tomorrow
                + ",20:00,INS001,60,Scheduled\n", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("bookings.txt"),
                Files.readString(data.resolve("bookings.txt"), StandardCharsets.UTF_8)
                + "S001,C002,Booked\n", StandardCharsets.UTF_8);
        assertTrue(attendance.recordAttendance("S001", "C002",
                tomorrow.toString(), "Absent"),
                "separate booked sessions on the same date can be recorded");
        Files.writeString(data.resolve("classes.txt"),
                Files.readString(data.resolve("classes.txt"), StandardCharsets.UTF_8)
                + "C003,Taekwondo - Beginner," + tomorrow
                + ",21:00,INS001,60,Cancelled\n", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("bookings.txt"),
                Files.readString(data.resolve("bookings.txt"), StandardCharsets.UTF_8)
                + "S001,C003,Booked\n", StandardCharsets.UTF_8);
        assertTrue(!attendance.recordAttendance("S001", "C003",
                tomorrow.toString(), "Present"),
                "attendance cannot be recorded for a cancelled class");

        FacilitiesService facilities = new FacilitiesService();
        assertTrue(facilities.addIssue("I001", "Loose mat seam",
                "Safety", "High", "Facilities Officer", LocalDate.now(), ""),
                "new issues are created");
        FacilityIssue newIssue = facilities.getIssues(null, null).get(0);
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
        assertTrue(facilities.updateIssue(updatedIssue),
                "complete issue details can be edited and resolved");
        assertEquals("Dojo A", facilities.getIssues(null, null).get(0).getLocation(),
                "issue location is saved");
        assertEquals("Critical", facilities.getIssues(null, null).get(0).getPriority(),
                "issue priority is saved");
        assertEquals("FAC001", facilities.getIssues(null, null).get(0).getAssignedTo(),
                "assigned officers are persisted by their underlying ID");
        assertTrue(!facilities.updateIssue(new FacilityIssue("I001", "",
                "Facilities Officer", "Safety", "Loose mat seam repaired", "",
                "Dojo A", "Critical", LocalDate.now(), FacilityIssue.RESOLVED,
                "FAC999", "Replaced the mat", LocalDate.now())),
                "issue cannot be assigned to an unknown facilities officer");
        assertTrue(!facilities.updateIssue(new FacilityIssue("I001", "",
                "Facilities Officer", "Safety", "Loose mat seam repaired", "",
                "Dojo A", "Critical", LocalDate.now(), FacilityIssue.RESOLVED,
                "", "Replaced the mat",
                LocalDate.now().minusDays(1))),
                "resolved date cannot precede reported date");
        assertEquals(1, facilities.getIssues(FacilityIssue.RESOLVED,
                "Safety", "Critical", "mat").size(),
                "issue category, priority and text filters work together");
        assertTrue(facilities.updateIssueStatus("I001", FacilityIssue.IN_PROGRESS,
                "", null), "issue can move to In Progress");
        assertTrue(facilities.updateIssueStatus("I001", FacilityIssue.RESOLVED,
                "Replaced the mat", LocalDate.now()),
                "resolution requires notes and date");
        assertTrue(!facilities.updateIssueStatus("I001", FacilityIssue.RESOLVED,
                "", LocalDate.now()), "resolution cannot omit notes");
        assertTrue(facilities.updateIssueStatus("I001", FacilityIssue.OPEN,
                "", null), "resolved issues can be reopened");
        assertEquals("Replaced the mat", facilities.getIssues(
                FacilityIssue.OPEN, null).get(0).getResolutionNotes(),
                "reopening retains the prior resolution notes");
        assertEquals(LocalDate.now(), facilities.getIssues(
                FacilityIssue.OPEN, null).get(0).getResolvedDate(),
                "reopening retains the prior resolution date");
        assertEquals(1, facilities.getIssues(FacilityIssue.OPEN, "mat").size(),
                "issue list supports status and text filtering");

        String originalUsers = Files.readString(data.resolve("users.txt"),
                StandardCharsets.UTF_8);
        String originalPayments = Files.readString(data.resolve("payments.txt"),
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
        new DataMigrationService().migrateLegacyFiles();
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
                    "migration seeds two upcoming " + discipline + " schedules");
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
        assertEquals(originalUsers, Files.readString(data.resolve("users.txt"),
                StandardCharsets.UTF_8), "migration does not modify user credentials");
        assertEquals(originalPayments, Files.readString(data.resolve("payments.txt"),
                StandardCharsets.UTF_8), "migration does not modify payments");
        Path backupDirectory = data.resolve("backups");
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
