package service;

import gui.ComboItem;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DropdownAndIdGeneratorTest {

    private DropdownAndIdGeneratorTest() {
    }

    public static void main(String[] args) throws Exception {
        Path data = Path.of("data");
        List<String> files = Arrays.asList("users.txt", "classes.txt",
                "bookings.txt", "ratings.txt", "attendance.txt",
                "equipment.txt", "issues.txt", "id-sequences.txt");
        Map<String, byte[]> backups = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        for (String file : files) {
            Path path = data.resolve(file);
            if (Files.exists(path)) {
                backups.put(file, Files.readAllBytes(path));
            } else {
                missing.add(file);
            }
        }
        try {
            runTests(data);
        } finally {
            for (Map.Entry<String, byte[]> backup : backups.entrySet()) {
                Files.write(data.resolve(backup.getKey()), backup.getValue());
            }
            for (String file : missing) {
                Files.deleteIfExists(data.resolve(file));
            }
        }
    }

    private static void runTests(Path data) throws Exception {
        Files.createDirectories(data);
        LocalDate today = LocalDate.now();
        String tomorrow = today.plusDays(1).toString();
        String dayAfter = today.plusDays(2).toString();
        String past = today.minusDays(2).toString();

        Files.writeString(data.resolve("users.txt"),
                "M001,manager,pw,Manager,Manager\n"
                + "S001,student1,pw,Aina Rahman,Student\n"
                + "S002,student2,pw,Ben Lee, student \n"
                + "S003,student3,pw,Chen Wei,Student\n"
                + "S002,student2b,pw,Duplicate Student,Student\n"
                + "INS001,instructor1,pw,Daniel Tan,Instructor\n"
                + "INS002,instructor2,pw,Sara Lim,Instructor\n"
                + "ADM001,admin,pw,Aria Administrator,Administrator\n"
                + "ATT001,attendance,pw,Adi Attendance,Attendance Officer\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("classes.txt"),
                "C002,Intermediate Judo," + dayAfter + ",18:00,INS002\n"
                + "C001,Beginner Karate," + tomorrow + ",18:00,INS001\n"
                + "C003,Past Session," + past + ",18:00,INS001\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("bookings.txt"),
                "S001,C001,Booked\n"
                + "S001,C001,Booked\n"
                + "S001,C002,Booked\n"
                + "S001,C003,Booked\n"
                + "S001,C003,Cancelled\n"
                + "S002,C001,Booked\n"
                + "S002,C002,Cancelled\n",
                StandardCharsets.UTF_8);
        Files.writeString(data.resolve("ratings.txt"),
                "S001,INS001,5\n", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("attendance.txt"),
                "S001," + tomorrow + ",Present\n", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("equipment.txt"), "", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("issues.txt"), "", StandardCharsets.UTF_8);
        Files.writeString(data.resolve("id-sequences.txt"),
                "S,3\n", StandardCharsets.UTF_8);

        IdGenerator.nextId("S");
        String ledgerBefore = Files.readString(
                data.resolve("id-sequences.txt"), StandardCharsets.UTF_8);
        assertEquals("S004", IdGenerator.nextId("S"),
                "ID preview must not reserve an identifier");
        assertEquals(ledgerBefore, Files.readString(
                data.resolve("id-sequences.txt"), StandardCharsets.UTF_8),
                "generating an ID must not modify the ledger");

        DropdownService dropdowns = new DropdownService();
        model.SessionContext studentSession = new model.SessionContext(
                "S001", "Aina Rahman", "Student");
        List<ComboItem> futureClasses = dropdowns.getFutureClassOptions();
        assertIds(futureClasses, "C001", "C002");
        assertEquals("C001", futureClasses.get(0).getId(),
                "future classes must sort by date then ID");

        List<ComboItem> activeBookings = dropdowns.getActiveBookingOptions(
                studentSession);
        assertIds(activeBookings, "C001", "C002", "C003");
        assertEquals(0, dropdowns.getActiveBookingOptions(
                new model.SessionContext("S003", "Chen Wei", "Student")).size(),
                "students without active bookings receive an empty option list");

        List<ComboItem> students = dropdowns.getStudentOptions();
        assertEquals(3, students.size(),
                "only unique Student accounts should be offered");
        List<ComboItem> classStudents = dropdowns.getBookedStudentOptions("C001");
        assertIds(classStudents, "S001", "S002");

        List<ComboItem> ratingOptions = dropdowns.getEligibleRatingOptions(
                studentSession);
        assertIds(ratingOptions, "C002");
        assertTrue(ratingOptions.get(0).toString().contains("Intermediate Judo"),
                "rating labels must identify the eligible class");

        BookingService bookingService = new BookingService();
        assertTrue(bookingService.cancelBooking(studentSession, "C001"),
                "active booking should cancel successfully");
        assertIds(dropdowns.getBookedStudentOptions("C001"), "S002");
        assertIds(dropdowns.getActiveBookingOptions(studentSession), "C002", "C003");
        assertTrue(bookingService.bookClass(studentSession, "C001"),
                "a cancelled class can be booked again");
        assertIds(dropdowns.getBookedStudentOptions("C001"), "S001", "S002");
        assertIds(dropdowns.getActiveBookingOptions(studentSession),
                "C001", "C002", "C003");

        AttendanceService attendance = new AttendanceService();
        model.SessionContext attendanceSession = new model.SessionContext(
                "ATT001", "Adi Attendance", "Attendance Officer");
        assertFalse(attendance.recordAttendance(attendanceSession,
                "S001", "C001", tomorrow, "Late"),
                "legacy attendance for the same student/date must block duplicates");
        assertTrue(attendance.recordAttendance(attendanceSession,
                "S002", "C001", tomorrow, "Present"),
                "a booked student can be recorded for the selected class");
        assertFalse(attendance.recordAttendance(attendanceSession,
                "S002", "C001", tomorrow, "Absent"),
                "duplicate class-session attendance must be rejected");
        assertTrue(Files.readAllLines(data.resolve("attendance.txt")).stream()
                        .anyMatch(line -> line.startsWith(
                                "S002,C001," + tomorrow + ",Present,")),
                "new attendance rows must retain the class ID");

        StudentService studentService = new StudentService();
        model.SessionContext adminSession = new model.SessionContext(
                "ADM001", "Aria Administrator", "Administrator");
        assertTrue(studentService.addStudent(adminSession,
                "S004", "Cleo Ng", "student4", "pw"),
                "successful create must commit the candidate ID");
        assertTrue(dropdowns.getStudentOptions().stream()
                        .anyMatch(item -> "S004".equals(item.getId())),
                "student dropdown options refresh from newly saved records");
        assertFalse(studentService.addStudent(adminSession,
                "S004", "Duplicate Student", "student5", "pw"),
                "duplicate ID must be rechecked immediately before save");
        assertEquals("S005", IdGenerator.nextId("S"),
                "next ID must advance after a successful create");
        assertTrue(studentService.deleteStudent(adminSession, "S004"),
                "test record should be removable");
        assertFalse(dropdowns.getStudentOptions().stream()
                        .anyMatch(item -> "S004".equals(item.getId())),
                "student dropdown excludes deleted records after refresh");
        assertEquals("S005", IdGenerator.nextId("S"),
                "deleting a record must not reuse its ID");

        Files.writeString(data.resolve("classes.txt"),
                "C003,Past Session," + past + ",18:00,INS001\n",
                StandardCharsets.UTF_8);
        assertEquals(0, dropdowns.getFutureClassOptions().size(),
                "no-future-class data returns an explicit empty options list");

        boolean malformedDataReported = false;
        Files.writeString(data.resolve("classes.txt"),
                "C009,Bad Date,not-a-date,18:00\n",
                StandardCharsets.UTF_8);
        try {
            dropdowns.getScheduledClassOptions();
        } catch (IllegalStateException ex) {
            malformedDataReported = ex.getMessage().contains("classes.txt");
        }
        assertTrue(malformedDataReported,
                "malformed dropdown source data must be reported");
        System.out.println("DropdownAndIdGeneratorTest: PASS");
    }

    private static void assertIds(List<ComboItem> options, String... ids) {
        assertEquals(ids.length, options.size(), "unexpected option count");
        for (int i = 0; i < ids.length; i++) {
            assertEquals(ids[i], options.get(i).getId(),
                    "unexpected option at index " + i);
        }
    }

    private static void assertEquals(Object expected, Object actual,
            String message) {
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

    private static void assertFalse(boolean value, String message) {
        assertTrue(!value, message);
    }
}
