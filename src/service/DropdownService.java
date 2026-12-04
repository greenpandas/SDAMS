package service;

import gui.ComboItem;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import model.ClassSchedule;
import model.SessionContext;

public final class DropdownService {

    private static final Path USERS_FILE = Paths.get("data", "users.txt");
    private static final Path CLASSES_FILE = Paths.get("data", "classes.txt");
    private static final Path BOOKINGS_FILE = Paths.get("data", "bookings.txt");
    private static final Path RATINGS_FILE = Paths.get("data", "ratings.txt");
    private static final Path INSTRUCTOR_PROFILES_FILE =
            Paths.get("data", "instructor-profiles.txt");
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("d MMM uuuu, h:mm a", Locale.ENGLISH);

    public List<ComboItem> getFutureClassOptions() {
        LocalDateTime now = LocalDateTime.now();
        List<ClassRecord> classes = readClasses();
        List<ComboItem> options = new ArrayList<>();
        Map<String, String[]> instructors = usersById("Instructor");
        BookingService bookings = new BookingService();
        for (ClassRecord classRecord : classes) {
            if (classRecord.getDateTime().isAfter(now)
                    && "Scheduled".equalsIgnoreCase(classRecord.status)
                    && instructors.containsKey(classRecord.instructorId
                            .toUpperCase(Locale.ROOT))) {
                int remainingPlaces = bookings.getRemainingPlaces(classRecord.id);
                if (remainingPlaces > 0) {
                    options.add(new ComboItem(classRecord.id,
                            classRecord.toComboItem() + " - "
                            + remainingPlaces + " places remaining"));
                }
            }
        }
        return options;
    }

    @Deprecated
    public List<ComboItem> getReschedulableClassOptions(String studentId,
            String currentClassId) {
        return new ArrayList<>();
    }

    public List<ComboItem> getReschedulableClassOptions(SessionContext session,
            String currentClassId) {
        Map<String, String[]> instructors = usersById("Instructor");
        java.util.Set<String> eligibleIds = new BookingService()
                .getReschedulableClassIds(session, currentClassId);
        List<ComboItem> options = new ArrayList<>();
        for (ClassRecord classRecord : readClasses()) {
            if (!eligibleIds.contains(classRecord.id.toUpperCase(Locale.ROOT))
                    || !instructors.containsKey(classRecord.instructorId
                            .toUpperCase(Locale.ROOT))) {
                continue;
            }
            int remainingPlaces = new BookingService()
                    .getRemainingPlaces(classRecord.id);
            if (remainingPlaces > 0) {
                options.add(new ComboItem(classRecord.id,
                        classRecord.toComboItem() + " - "
                        + remainingPlaces + " places remaining"));
            }
        }
        return options;
    }

    public List<ComboItem> getScheduledClassOptions() {
        List<ComboItem> options = new ArrayList<>();
        for (ClassRecord classRecord : readClasses()) {
            if (!"Cancelled".equalsIgnoreCase(classRecord.status)) {
                options.add(classRecord.toComboItem());
            }
        }
        return options;
    }

    public List<ComboItem> getAttendanceClassOptions() {
        List<ComboItem> options = new ArrayList<>();
        for (ClassRecord classRecord : readClasses()) {
            options.add(classRecord.toComboItem());
        }
        return options;
    }

    public List<ComboItem> getClassOptions() {
        List<ComboItem> options = new ArrayList<>();
        for (ClassRecord classRecord : readClasses()) {
            if ("Scheduled".equalsIgnoreCase(classRecord.status)) {
                options.add(classRecord.toComboItem());
            }
        }
        return options;
    }

    public List<ComboItem> getInstructorOptions() {
        List<ComboItem> options = new ArrayList<>();
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("Instructor".equalsIgnoreCase(user[4])) {
                options.add(new ComboItem(user[0], user[0] + " - " + user[3]));
            }
        }
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    public List<ComboItem> getFacilitiesOfficerOptions() {
        List<ComboItem> options = new ArrayList<>();
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("FacilitiesOfficer".equalsIgnoreCase(user[4])
                    || "Facilities Officer".equalsIgnoreCase(user[4])) {
                options.add(new ComboItem(user[0], user[3]));
            }
        }
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    public String getFacilitiesOfficerName(String officerId) {
        requireValue(officerId, "Facilities Officer ID");
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if (("FacilitiesOfficer".equalsIgnoreCase(user[4])
                    || "Facilities Officer".equalsIgnoreCase(user[4]))
                    && user[0].equalsIgnoreCase(officerId.trim())) {
                return user[3];
            }
        }
        return "Unknown officer";
    }

    public String getClassInstructorId(String classId) {
        requireValue(classId, "Class ID");
        ClassRecord classRecord = classesById().get(
                classId.trim().toUpperCase(Locale.ROOT));
        if (classRecord == null || classRecord.instructorId.isEmpty()) {
            throw new IllegalArgumentException(
                    "This class does not have an instructor assignment.");
        }
        return classRecord.instructorId;
    }

    public String getStudentLabel(String studentId) {
        requireValue(studentId, "Student ID");
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("Student".equalsIgnoreCase(user[4])
                    && user[0].equalsIgnoreCase(studentId.trim())) {
                return user[3];
            }
        }
        return studentId.trim();
    }

    public String getStudentName(String studentId) {
        requireValue(studentId, "Student ID");
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("Student".equalsIgnoreCase(user[4])
                    && user[0].equalsIgnoreCase(studentId.trim())) {
                return user[3];
            }
        }
        return "Unknown student";
    }

    public String getInstructorLabel(String instructorId) {
        requireValue(instructorId, "Instructor ID");
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("Instructor".equalsIgnoreCase(user[4])
                    && user[0].equalsIgnoreCase(instructorId.trim())) {
                return user[0] + " - " + user[3];
            }
        }
        return instructorId.trim();
    }

    public String getInstructorName(String instructorId) {
        requireValue(instructorId, "Instructor ID");
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("Instructor".equalsIgnoreCase(user[4])
                    && user[0].equalsIgnoreCase(instructorId.trim())) {
                return user[3];
            }
        }
        return "Unknown instructor";
    }

    public String getInstructorSpecialisation(String instructorId) {
        requireValue(instructorId, "Instructor ID");
        if (!Files.exists(INSTRUCTOR_PROFILES_FILE)) {
            return "Not specified";
        }
        for (String[] profile : readRecords(INSTRUCTOR_PROFILES_FILE, 2)) {
            if (profile[0].equalsIgnoreCase(instructorId.trim())) {
                return profile[1];
            }
        }
        return "Not specified";
    }

    public String getClassLabel(String classId) {
        requireValue(classId, "Class ID");
        ClassRecord classRecord = classesById().get(
                classId.trim().toUpperCase(Locale.ROOT));
        return classRecord == null ? classId.trim()
                : classRecord.toComboItem().toString();
    }

    public String getClassDate(String classId) {
        requireValue(classId, "Class ID");
        ClassRecord classRecord = classesById().get(
                classId.trim().toUpperCase(Locale.ROOT));
        if (classRecord == null) {
            throw new IllegalArgumentException("Class was not found.");
        }
        return classRecord.dateTime.toLocalDate().toString();
    }

    public ClassSchedule getClassSchedule(String classId) {
        requireValue(classId, "Class ID");
        ClassRecord classRecord = classesById().get(
                classId.trim().toUpperCase(Locale.ROOT));
        if (classRecord == null) {
            return null;
        }
        return new ClassSchedule(classRecord.id, classRecord.name,
                classRecord.dateTime.toLocalDate(),
                classRecord.dateTime.toLocalTime(), classRecord.instructorId,
                classRecord.durationMinutes, classRecord.capacity,
                classRecord.location, classRecord.status);
    }

    public String getDiscipline(String className) {
        if (className == null || className.trim().isEmpty()) {
            return "";
        }
        String value = className.trim();
        int separator = value.indexOf(" - ");
        return separator < 0 ? value : value.substring(0, separator).trim();
    }

    public List<ComboItem> getEquipmentOptions() {
        Path equipmentFile = Paths.get("data", "equipment.txt");
        if (!Files.exists(equipmentFile)) {
            return new ArrayList<>();
        }
        List<ComboItem> options = new ArrayList<>();
        for (String[] equipment : readRecords(equipmentFile, 2)) {
            options.add(new ComboItem(equipment[0], equipment[1]));
        }
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    public String getEquipmentLabel(String equipmentId) {
        requireValue(equipmentId, "Equipment ID");
        for (ComboItem option : getEquipmentOptions()) {
            if (option.getId().equalsIgnoreCase(equipmentId.trim())) {
                return option.toString();
            }
        }
        return equipmentId.trim();
    }

    @Deprecated
    public List<ComboItem> getActiveBookingOptions(String studentId) {
        return new ArrayList<>();
    }

    public List<ComboItem> getActiveBookingOptions(SessionContext session) {
        if (session == null || !session.hasRole("Student")
                || !isAuthenticatedStudent(session)) {
            throw new IllegalArgumentException(
                    "You are not authorised to view these bookings.");
        }
        Map<String, ClassRecord> classesById = classesById();
        Map<String, ComboItem> optionsById = new LinkedHashMap<>();
        for (String[] booking : readRecords(BOOKINGS_FILE, 3)) {
            if (!booking[0].equalsIgnoreCase(session.getUserId())
                    || !"Booked".equalsIgnoreCase(booking[2])) {
                continue;
            }
            ClassRecord classRecord = classesById.get(
                    booking[1].toUpperCase(Locale.ROOT));
            if (classRecord == null) {
                throw invalidRecord(BOOKINGS_FILE,
                        "active booking refers to missing class " + booking[1]);
            }
            optionsById.putIfAbsent(classRecord.id.toUpperCase(Locale.ROOT),
                    classRecord.toComboItem());
        }
        List<ComboItem> options = new ArrayList<>(optionsById.values());
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    @Deprecated
    public List<ComboItem> getStudentBookingOptions(String studentId) {
        return new ArrayList<>();
    }

    public List<ComboItem> getStudentBookingOptions(SessionContext session) {
        if (session == null || !session.hasRole("Student")
                || !isAuthenticatedStudent(session)) {
            throw new IllegalArgumentException(
                    "You are not authorised to view these bookings.");
        }
        Map<String, ClassRecord> classesById = classesById();
        List<ComboItem> options = new ArrayList<>();
        for (String[] booking : readRecords(BOOKINGS_FILE, 3)) {
            if (!booking[0].equalsIgnoreCase(session.getUserId())) {
                continue;
            }
            ClassRecord classRecord = classesById.get(
                    booking[1].toUpperCase(Locale.ROOT));
            if (classRecord == null) {
                throw invalidRecord(BOOKINGS_FILE,
                        "booking refers to missing class " + booking[1]);
            }
            options.add(new ComboItem(classRecord.id,
                    classRecord.toComboItem() + " - " + booking[2]));
        }
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    private boolean isAuthenticatedStudent(SessionContext session) {
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("Student".equalsIgnoreCase(user[4])
                    && user[0].equalsIgnoreCase(session.getUserId())
                    && user[3].equals(session.getFullName())) {
                return true;
            }
        }
        return false;
    }

    public List<ComboItem> getStudentOptions() {
        Map<String, ComboItem> optionsById = new LinkedHashMap<>();
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if (!"Student".equalsIgnoreCase(user[4])) {
                continue;
            }
            optionsById.putIfAbsent(user[0].toUpperCase(Locale.ROOT),
                    new ComboItem(user[0], user[3]));
        }
        List<ComboItem> options = new ArrayList<>(optionsById.values());
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    public List<ComboItem> getBookedStudentOptions(String classId) {
        requireValue(classId, "Class ID");
        String normalizedClassId = classId.trim().toUpperCase(Locale.ROOT);
        Map<String, String[]> studentsById = new LinkedHashMap<>();
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if ("Student".equalsIgnoreCase(user[4])) {
                studentsById.putIfAbsent(user[0].toUpperCase(Locale.ROOT), user);
            }
        }

        Map<String, String[]> latestBookingByStudent = new LinkedHashMap<>();
        for (String[] booking : readRecords(BOOKINGS_FILE, 3)) {
            if (!booking[1].equalsIgnoreCase(normalizedClassId)) {
                continue;
            }
            String studentKey = booking[0].toUpperCase(Locale.ROOT);
            latestBookingByStudent.put(studentKey, booking);
        }

        Map<String, ComboItem> optionsById = new LinkedHashMap<>();
        for (String[] booking : latestBookingByStudent.values()) {
            if (!"Booked".equalsIgnoreCase(booking[2])) {
                continue;
            }
            String studentKey = booking[0].toUpperCase(Locale.ROOT);
            String[] student = studentsById.get(studentKey);
            if (student == null) {
                throw invalidRecord(BOOKINGS_FILE,
                        "active booking refers to missing student " + booking[0]);
            }
            optionsById.putIfAbsent(studentKey,
                    new ComboItem(student[0], student[3]));
        }
        List<ComboItem> options = new ArrayList<>(optionsById.values());
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    @Deprecated
    public List<ComboItem> getEligibleRatingOptions(String studentId) {
        return new ArrayList<>();
    }

    public List<ComboItem> getEligibleRatingOptions(SessionContext session) {
        if (session == null || !session.hasRole("Student")
                || !isAuthenticatedStudent(session)) {
            throw new IllegalArgumentException(
                    "You are not authorised to view rating options.");
        }
        return getEligibleRatingOptionsFor(session.getUserId());
    }

    private List<ComboItem> getEligibleRatingOptionsFor(String studentId) {
        String normalizedStudentId = studentId.trim().toUpperCase(Locale.ROOT);
        Map<String, String[]> students = usersById("Student");
        if (!students.containsKey(normalizedStudentId)) {
            throw new IllegalArgumentException("Student account was not found.");
        }
        Map<String, String[]> instructors = usersById("Instructor");
        Map<String, ClassRecord> classesById = classesById();
        Map<String, ComboItem> optionsByInstructor = new LinkedHashMap<>();
        TreeSet<String> alreadyRatedClassIds = new TreeSet<>(
                String.CASE_INSENSITIVE_ORDER);
        for (String[] rating : readRecords(RATINGS_FILE, 3)) {
            if (rating[0].equalsIgnoreCase(studentId.trim())) {
                if (rating.length >= 5 && !rating[2].isEmpty()) {
                    alreadyRatedClassIds.add(rating[2]);
                } else {
                    alreadyRatedClassIds.add("INSTRUCTOR:" + rating[1]);
                }
            }
        }

        for (String[] booking : readRecords(BOOKINGS_FILE, 3)) {
            if (!booking[0].equalsIgnoreCase(studentId.trim())
                    || !"Booked".equalsIgnoreCase(booking[2])) {
                continue;
            }
            ClassRecord classRecord = classesById.get(
                    booking[1].toUpperCase(Locale.ROOT));
            if (classRecord == null) {
                throw invalidRecord(BOOKINGS_FILE,
                        "active booking refers to missing class " + booking[1]);
            }
            String instructorId = classRecord.instructorId;
            if (instructorId == null || instructorId.isEmpty()
                    || alreadyRatedClassIds.contains(classRecord.id)
                    || alreadyRatedClassIds.contains("INSTRUCTOR:" + instructorId)
                    || "Cancelled".equalsIgnoreCase(classRecord.status)) {
                continue;
            }
            String[] instructor = instructors.get(
                    instructorId.toUpperCase(Locale.ROOT));
            if (instructor == null) {
                throw invalidRecord(CLASSES_FILE,
                        "class " + classRecord.id
                                + " refers to missing instructor " + instructorId);
            }
            optionsByInstructor.putIfAbsent(classRecord.id.toUpperCase(Locale.ROOT),
                    new ComboItem(classRecord.id, instructor[3] + " - "
                            + classRecord.name + " - "
                            + classRecord.dateTime.format(DISPLAY_DATE)));
        }
        List<ComboItem> options = new ArrayList<>(optionsByInstructor.values());
        options.sort(Comparator.comparing(ComboItem::toString,
                String.CASE_INSENSITIVE_ORDER));
        return options;
    }

    private Map<String, String[]> usersById(String role) {
        Map<String, String[]> users = new LinkedHashMap<>();
        for (String[] user : readRecords(USERS_FILE, 5)) {
            if (role.equalsIgnoreCase(user[4])) {
                users.putIfAbsent(user[0].toUpperCase(Locale.ROOT), user);
            }
        }
        return users;
    }

    private Map<String, ClassRecord> classesById() {
        Map<String, ClassRecord> classes = new LinkedHashMap<>();
        for (ClassRecord classRecord : readClasses()) {
            classes.putIfAbsent(classRecord.id.toUpperCase(Locale.ROOT),
                    classRecord);
        }
        return classes;
    }

    private List<ClassRecord> readClasses() {
        List<String[]> rows = readRecords(CLASSES_FILE, 4);
        Map<String, ClassRecord> classes = new LinkedHashMap<>();
        for (String[] row : rows) {
            LocalDate date;
            LocalTime time;
            try {
                date = LocalDate.parse(row[2]);
                time = LocalTime.parse(row[3]);
            } catch (DateTimeParseException ex) {
                throw invalidRecord(CLASSES_FILE,
                        "class " + row[0] + " has an invalid date or time", ex);
            }
            ClassRecord classRecord = new ClassRecord(row[0], row[1],
                    LocalDateTime.of(date, time),
                    row.length > 4 ? row[4] : "",
                    row.length > 6 && !row[6].isEmpty()
                            ? row[6] : "Scheduled",
                    row.length > 5 && !row[5].trim().isEmpty()
                            ? parseDuration(row[5], row[0]) : 60,
                    row.length > 7 && !row[7].trim().isEmpty()
                            ? parseCapacity(row[7], row[0]) : 20,
                    row.length > 8 && !row[8].trim().isEmpty()
                            ? row[8] : "Main Training Hall");
            classes.putIfAbsent(row[0].toUpperCase(Locale.ROOT), classRecord);
        }
        List<ClassRecord> result = new ArrayList<>(classes.values());
        result.sort(Comparator.comparing((ClassRecord value) -> value.dateTime)
                .thenComparing(value -> value.id,
                        String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private List<String[]> readRecords(Path path, int minimumFields) {
        List<String[]> records = new ArrayList<>();
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw invalidRecord(path, "could not read file: " + ex.getMessage(), ex);
        }
        for (int i = 0; i < lines.size(); i++) {
            String[] fields = lines.get(i).split(",", -1);
            if (fields.length < minimumFields) {
                throw invalidRecord(path,
                        "line " + (i + 1) + " has fewer than "
                                + minimumFields + " fields");
            }
            for (int j = 0; j < minimumFields; j++) {
                fields[j] = fields[j].trim();
                boolean unresolvedRatingClass = path.equals(RATINGS_FILE)
                        && j == 2 && fields.length >= 5;
                if (fields[j].isEmpty() && !unresolvedRatingClass) {
                    throw invalidRecord(path,
                            "line " + (i + 1) + " has an empty required field");
                }
            }
            records.add(fields);
        }
        return records;
    }

    private static void requireValue(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
    }

    private static IllegalStateException invalidRecord(Path path, String message) {
        return new IllegalStateException(path + ": " + message);
    }

    private static IllegalStateException invalidRecord(
            Path path, String message, Exception cause) {
        return new IllegalStateException(path + ": " + message, cause);
    }

    private final class ClassRecord {

        private final String id;
        private final String name;
        private final LocalDateTime dateTime;
        private final String instructorId;
        private final String status;
        private final int durationMinutes;
        private final int capacity;
        private final String location;

        private ClassRecord(String id, String name, LocalDateTime dateTime,
                String instructorId, String status, int durationMinutes,
                int capacity, String location) {
            this.id = id;
            this.name = name;
            this.dateTime = dateTime;
            this.instructorId = instructorId;
            this.status = status;
            this.durationMinutes = durationMinutes;
            this.capacity = capacity;
            this.location = location;
        }

        private LocalDateTime getDateTime() {
            return dateTime;
        }

        private ComboItem toComboItem() {
            String instructorLabel = instructorId == null || instructorId.trim().isEmpty()
                    ? "" : new DropdownService().getInstructorName(instructorId);
            return new ComboItem(id, name + " - "
                    + dateTime.format(DISPLAY_DATE)
                    + (instructorLabel.isEmpty() ? "" : " - " + instructorLabel));
        }
    }

    private int parseDuration(String value, String classId) {
        try {
            int duration = Integer.parseInt(value.trim());
            return duration > 0 ? duration : 60;
        } catch (NumberFormatException ex) {
            throw invalidRecord(CLASSES_FILE,
                    "class " + classId + " has an invalid duration", ex);
        }
    }

    private int parseCapacity(String value, String classId) {
        try {
            int capacity = Integer.parseInt(value.trim());
            return capacity > 0 ? capacity : 20;
        } catch (NumberFormatException ex) {
            throw invalidRecord(CLASSES_FILE,
                    "class " + classId + " has an invalid capacity", ex);
        }
    }
}
