package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class DataMigrationService {

    private static final Path DATA = DataPaths.dataDirectory();
    private static final Path BACKUPS = DATA.resolve("backups");
    private final Set<String> backedUpThisRun = new HashSet<>();
    private static final Map<String, List<String>> SEED_CLASSES =
            createSeedClasses();

    public void migrateLegacyFiles() {
        backedUpThisRun.clear();
        try {
            Files.createDirectories(BACKUPS);
            List<String> classes = read("classes.txt");
            List<String> ratings = read("ratings.txt");
            List<String> attendance = read("attendance.txt");
            List<String> issues = read("issues.txt");
            List<String> users = read("users.txt");
            List<String> bookings = read("bookings.txt");
            List<String> equipment = read("equipment.txt");
            List<String> payments = read("payments.txt");

            List<String> migratedClasses = migrateClasses(classes);
            List<String> migratedRatings = migrateRatings(ratings);
            List<String> migratedAttendance = migrateAttendance(attendance,
                    bookings, migratedClasses);
            List<String> migratedIssues = migrateIssues(issues);
            List<String> migratedEquipment = migrateEquipment(equipment);
            List<String> migratedPayments = migratePayments(payments);
            writeIfChanged("classes.txt", classes, migratedClasses);
            writeIfChanged("ratings.txt", ratings, migratedRatings);
            writeIfChanged("attendance.txt", attendance, migratedAttendance);
            writeIfChanged("issues.txt", issues, migratedIssues);
            writeIfChanged("equipment.txt", equipment, migratedEquipment);
            writeIfChanged("payments.txt", payments, migratedPayments);
        } catch (IOException ex) {
            throw new IllegalStateException("Data migration could not be completed.", ex);
        }
    }

    public void seedDemoData() {
        backedUpThisRun.clear();
        try {
            Files.createDirectories(BACKUPS);
            List<String> users = ensureDemoUsers(read("users.txt"));
            writeSeedFile("users.txt", users, read("users.txt"));
            ensureInstructorProfiles(users);
            seedRelativeSchedules(read("classes.txt"), users,
                    read("ratings.txt"), read("attendance.txt"));
            seedBookingStatuses(users, read("classes.txt"),
                    read("bookings.txt"));
            seedDemoPayments(users, read("classes.txt"), read("payments.txt"));
            seedDemoEquipment();
            seedDemoIssues(users, read("equipment.txt"), read("issues.txt"));
        } catch (IOException ex) {
            throw new IllegalStateException("Demo data could not be seeded.", ex);
        }
    }

    private List<String> ensureDemoUsers(List<String> users) throws IOException {
        List<String> result = new ArrayList<>(users);
        ensureRoleUsers(result, "Manager", "MGR", 1,
                Arrays.asList("Mei Lin Tan"));
        ensureRoleUsers(result, "Administrator", "ADM", 2,
                Arrays.asList("Aria Lim", "Khairul Azman"));
        ensureRoleUsers(result, "Student", "S", 6,
                Arrays.asList("Aiman Hakim", "Siti Nur Aisyah",
                        "Farah Nadira", "Daniel Wong", "Nur Izzati",
                        "Ravi Kumar"));
        ensureRoleUsers(result, "Instructor", "INS", 4,
                Arrays.asList("Nadia Farhana", "Chong Wei Jun",
                        "Daniel Kumar", "Saraswathy Devi"));
        ensureRoleUsers(result, "Facilities Officer", "FAC", 2,
                Arrays.asList("Lee Pei Shan", "Muhammad Faiz"));
        ensureRoleUsers(result, "Attendance Officer", "ATT", 1,
                Arrays.asList("Afiqah Rahman"));
        return result;
    }

    private void ensureRoleUsers(List<String> users, String role, String prefix,
            int minimum, List<String> demoNames) throws IOException {
        int existing = userIds(users, role).size();
        int nameIndex = existing;
        while (existing < minimum) {
            String name = demoNames.get(nameIndex % demoNames.size());
            String base = "demo." + name.toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9]+", ".");
            String username = base;
            int suffix = 2;
            while (usernameExists(users, username)) {
                username = base + suffix++;
            }
            String id = IdGenerator.nextId(prefix);
            commitSeededId(prefix, id);
            users.add(String.join(",", id, username, "DemoSDAMS-Only!",
                    name, role));
            existing++;
            nameIndex++;
        }
    }

    private boolean usernameExists(List<String> users, String username) {
        for (String line : users) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 2
                    && fields[1].trim().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    private void ensureInstructorProfiles(List<String> users) throws IOException {
        List<String> existing = read("instructor-profiles.txt");
        List<String> profiles = new ArrayList<>(existing);
        List<String> specializations = Arrays.asList("Karate", "Judo",
                "Taekwondo", "MMA", "Self-Defence");
        for (String instructorId : userIds(users, "Instructor")) {
            boolean present = profiles.stream().anyMatch(line ->
                    line.split(",", -1)[0].trim()
                            .equalsIgnoreCase(instructorId));
            if (!present) {
                profiles.add(instructorId + ","
                        + specializations.get(profiles.size()
                                % specializations.size()));
            }
        }
        writeSeedFile("instructor-profiles.txt", profiles, existing);
    }

    private void seedDemoPayments(List<String> users, List<String> classes,
            List<String> existing) throws IOException {
        List<String> students = userIds(users, "Student");
        if (students.isEmpty()) {
            return;
        }
        List<String> rows = new ArrayList<>(existing);
        LocalDate today = LocalDate.now();
        List<LocalDate> dates = Arrays.asList(today.minusMonths(2),
                today.minusMonths(1), today.minusYears(1).minusMonths(3),
                today.minusYears(1));
        List<String> purposes = Arrays.asList("Membership", "Class Fee",
                "Equipment Fee", "Other");
        List<String> methods = Arrays.asList("Cash", "Card",
                "Bank Transfer", "E-Wallet");
        String classId = firstClassId(classes, "Scheduled");
        for (int index = 0; index < dates.size(); index++) {
            LocalDate date = dates.get(index);
            boolean periodExists = rows.stream().anyMatch(line -> {
                String[] fields = line.split(",", -1);
                if (fields.length != 8) {
                    return false;
                }
                try {
                    LocalDate stored = LocalDate.parse(fields[5].trim());
                    return stored.getYear() == date.getYear()
                            && stored.getMonth() == date.getMonth();
                } catch (RuntimeException ex) {
                    return false;
                }
            });
            if (periodExists) {
                continue;
            }
            String paymentId = IdGenerator.nextId("PAY");
            commitSeededId("PAY", paymentId);
            String selectedClass = "Class Fee".equals(purposes.get(index))
                    ? classId : "";
            rows.add(String.join(",", paymentId,
                    students.get(index % students.size()), purposes.get(index),
                    selectedClass, new String[]{"45.00", "80.00", "35.50",
                        "60.00"}[index], date.toString(), methods.get(index),
                    "Demo payment record"));
        }
        writeSeedFile("payments.txt", rows, existing);
    }

    private String firstClassId(List<String> classes, String status) {
        for (String line : classes) {
            String[] fields = line.split(",", -1);
            if (fields.length > 6
                    && status.equalsIgnoreCase(fields[6].trim())) {
                return fields[0].trim();
            }
        }
        return "";
    }

    private void seedDemoEquipment() throws IOException {
        List<String> existing = read("equipment.txt");
        List<String> rows = new ArrayList<>(existing);
        List<String> wantedStatuses = Arrays.asList(
                "In Stock", "Low Stock", "Out of Stock");
        List<String[]> examples = Arrays.asList(
                new String[]{"Training Focus Pads", "Training Equipment",
                    "12", "Good", "Main Training Hall", "3"},
                new String[]{"Protective Head Guards", "Protective Gear",
                    "2", "Fair", "Equipment Store", "4"},
                new String[]{"First Aid Kits", "Safety Equipment",
                    "0", "Good", "Reception", "2"});
        for (int index = 0; index < wantedStatuses.size(); index++) {
            String stockStatus = wantedStatuses.get(index);
            boolean exists = rows.stream().anyMatch(line ->
                    stockStatus.equals(stockStatus(line)));
            if (exists) {
                continue;
            }
            String id = IdGenerator.nextId("E");
            commitSeededId("E", id);
            String[] item = examples.get(index);
            rows.add(String.join(",", id, item[0], item[1], item[2],
                    item[3], item[4], item[5], LocalDate.now().toString(),
                    "Active"));
        }
        writeSeedFile("equipment.txt", rows, existing);
    }

    private String stockStatus(String row) {
        String[] fields = row.split(",", -1);
        if (fields.length < 4) {
            return "";
        }
        try {
            int quantity = Integer.parseInt(fields[3].trim());
            int reorder = fields.length > 6
                    ? Integer.parseInt(fields[6].trim()) : 0;
            if (quantity == 0) {
                return "Out of Stock";
            }
            return quantity <= reorder ? "Low Stock" : "In Stock";
        } catch (NumberFormatException ex) {
            return "";
        }
    }

    private void seedDemoIssues(List<String> users, List<String> equipment,
            List<String> existing) throws IOException {
        List<String> instructors = userIds(users, "Instructor");
        List<String> officers = userIds(users, "Facilities Officer");
        if (instructors.isEmpty() || officers.isEmpty()) {
            return;
        }
        List<String> rows = new ArrayList<>(existing);
        List<String> statuses = new ArrayList<>();
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 13) {
                statuses.add(fields[9].trim());
            }
        }
        List<String> targetStatuses = Arrays.asList("Open", "In Progress", "Resolved");
        List<String> descriptions = Arrays.asList("Loose mat edge in training hall",
                "Equipment inspection in progress", "Repaired wall-mounted pads");
        for (int index = 0; index < targetStatuses.size(); index++) {
            String status = targetStatuses.get(index);
            if (statuses.stream().anyMatch(status::equalsIgnoreCase)) {
                continue;
            }
            String issueId = IdGenerator.nextId("I");
            commitSeededId("I", issueId);
            String equipmentId = firstEquipmentId(equipment);
            String assigned = "Open".equals(status) ? "" : officers.get(0);
            String notes = "Resolved".equals(status)
                    ? "Replaced the damaged fixture." : "";
            String resolvedDate = "Resolved".equals(status)
                    ? LocalDate.now().toString() : "";
            rows.add(String.join(",", issueId, instructors.get(index),
                    userName(users, instructors.get(index)), "Safety",
                    descriptions.get(index), equipmentId, "Main Training Hall",
                    "High", LocalDate.now().toString(), status, assigned, notes,
                    resolvedDate));
        }
        writeSeedFile("issues.txt", rows, existing);
    }

    private String firstEquipmentId(List<String> rows) {
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 9 && "Active".equalsIgnoreCase(fields[8].trim())) {
                return fields[0].trim();
            }
        }
        return "";
    }

    private String userName(List<String> users, String id) {
        for (String line : users) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 4
                    && fields[0].trim().equalsIgnoreCase(id)) {
                return fields[3].trim();
            }
        }
        return "Instructor";
    }

    private void seedBookingStatuses(List<String> users, List<String> classes,
            List<String> existing) throws IOException {
        List<String> students = userIds(users, "Student");
        if (students.size() < 3) {
            return;
        }
        List<String> rows = new ArrayList<>(existing);
        String scheduled = firstClassId(classes, "Scheduled");
        String completed = firstClassId(classes, "Completed");
        if (!scheduled.isEmpty() && !hasBookingStatus(rows, "Cancelled")) {
            String student = availableStudent(rows, students, scheduled);
            if (student != null) {
                rows.add(student + "," + scheduled + ",Cancelled");
            }
        }
        if (!completed.isEmpty() && !scheduled.isEmpty()
                && !hasBookingStatus(rows, "Rescheduled")) {
            String student = availableStudent(rows, students, completed);
            if (student != null) {
                rows.add(student + "," + completed + ",Rescheduled");
                if (!hasStudentClass(rows, student, scheduled)) {
                    rows.add(student + "," + scheduled + ",Booked");
                }
            }
        }
        writeSeedFile("bookings.txt", rows, existing);
    }

    private String availableStudent(List<String> bookings,
            List<String> students, String classId) {
        for (String student : students) {
            if (!hasStudentClass(bookings, student, classId)) {
                return student;
            }
        }
        return null;
    }

    private boolean hasBookingStatus(List<String> rows, String status) {
        return rows.stream().anyMatch(line -> {
            String[] fields = line.split(",", -1);
            return fields.length >= 3 && status.equalsIgnoreCase(fields[2].trim());
        });
    }

    private List<String> migrateClasses(List<String> rows) {
        List<String> migrated = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length < 4) {
                migrated.add(line);
                continue;
            }
            String instructor = fields.length > 4 ? fields[4].trim() : "";
            String duration = fields.length > 5 && !fields[5].trim().isEmpty()
                    ? fields[5].trim() : "60";
            String status = fields.length > 6 && !fields[6].trim().isEmpty()
                    ? fields[6].trim()
                    : isPast(fields[2], fields[3], today) ? "Completed" : "Scheduled";
            if ("Scheduled".equalsIgnoreCase(status)
                    && isPast(fields[2], fields[3], today)) {
                status = "Completed";
            }
            String capacity = "20";
            if (fields.length > 7 && !fields[7].trim().isEmpty()) {
                try {
                    if (Integer.parseInt(fields[7].trim()) > 0) {
                        capacity = fields[7].trim();
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            String location = fields.length > 8 && !fields[8].trim().isEmpty()
                    ? fields[8].trim() : "Main Training Hall";
            migrated.add(String.join(",", fields[0].trim(), fields[1].trim(),
                    fields[2].trim(), fields[3].trim(), instructor, duration,
                    status, capacity, location));
        }
        return migrated;
    }

    private List<String> migrateRatings(List<String> rows) {
        List<String> migrated = new ArrayList<>();
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length < 3) {
                migrated.add(line);
                continue;
            }
            if (fields.length >= 5) {
                migrated.add(line);
                continue;
            }
            migrated.add(fields[0].trim() + "," + fields[1].trim() + ","
                    + "," + fields[2].trim() + ","
                    + LocalDateTime.now().toString());
        }
        return migrated;
    }

    private List<String> migrateAttendance(List<String> rows, List<String> bookings,
            List<String> classes) {
        List<String> migrated = new ArrayList<>();
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length < 3) {
                migrated.add(line);
                continue;
            }
            if (fields.length >= 5) {
                migrated.add(line);
                continue;
            }
            boolean legacy = fields.length == 3;
            String studentId = fields[0].trim();
            String date = (legacy ? fields[1] : fields[2]).trim();
            String classId = legacy
                    ? findAttendanceClass(studentId, date, bookings, classes)
                    : fields[1].trim();
            String status = (legacy ? fields[2] : fields[3]).trim();
            migrated.add(studentId + "," + classId + "," + date + ","
                    + status + "," + LocalDateTime.now());
        }
        return migrated;
    }

    private List<String> migrateIssues(List<String> rows) {
        List<String> migrated = new ArrayList<>();
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length < 2) {
                migrated.add(line);
                continue;
            }
            if (fields.length >= 13) {
                migrated.add(line);
                continue;
            }
            String reporterId = "";
            String reportedBy = fields.length >= 10 ? fields[4].trim() : "Legacy";
            String category = fields.length >= 10 ? fields[2].trim() : "Other";
            String description = fields[1].trim();
            String equipmentId = fields.length >= 10 ? fields[6].trim() : "";
            String location = "Not specified";
            String priority = fields.length >= 10 ? fields[3].trim() : "Medium";
            String reportedDate = fields.length >= 10 ? fields[5].trim() : "";
            String status = fields.length >= 10
                    ? fields[7].trim()
                    : fields.length > 2 && !fields[2].trim().isEmpty()
                            ? fields[2].trim() : "Open";
            String assignedTo = "";
            String notes = fields.length >= 10 ? fields[9].trim()
                    : fields.length > 4 ? fields[4].trim() : "";
            String resolvedDate = fields.length >= 10 ? fields[8].trim()
                    : fields.length > 3 ? fields[3].trim() : "";

            if (category.equalsIgnoreCase("General")
                    || category.equalsIgnoreCase("Facility")) {
                category = "Other";
            } else if (category.equalsIgnoreCase("Cleanliness")) {
                category = "Cleaning";
            } else if (!Arrays.asList("Equipment", "Safety", "Cleaning",
                    "Electrical", "Plumbing", "Structural", "Other")
                    .contains(category)) {
                category = "Other";
            }
            if (priority.equalsIgnoreCase("Urgent")) {
                priority = "Critical";
            } else if (!Arrays.asList("Low", "Medium", "High", "Critical")
                    .contains(priority)) {
                priority = "Medium";
            }
            if (!Arrays.asList("Open", "In Progress", "Resolved")
                    .contains(status)) {
                status = "Open";
            }
            migrated.add(String.join(",", fields[0].trim(), reporterId, reportedBy,
                    category, description, equipmentId, location, priority,
                    reportedDate, status, assignedTo, notes, resolvedDate));
        }
        return migrated;
    }

    private List<String> migrateEquipment(List<String> rows) {
        List<String> migrated = new ArrayList<>();
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length == 2) {
                migrated.add(String.join(",", fields[0].trim(),
                        fields[1].trim(), "Other", "0", "Good",
                        "Not specified", "0", LocalDate.now().toString(),
                        "Active"));
            } else {
                migrated.add(line);
            }
        }
        return migrated;
    }

    private List<String> migratePayments(List<String> rows) throws IOException {
        List<String> migrated = new ArrayList<>();
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length == 8) {
                migrated.add(line);
                continue;
            }
            if (fields.length == 3 && !fields[0].trim().isEmpty()
                    && !fields[1].trim().isEmpty()
                    && !fields[2].trim().isEmpty()) {
                String paymentId = IdGenerator.nextId("PAY");
                commitSeededId("PAY", paymentId);
                migrated.add(String.join(",", paymentId, fields[0].trim(),
                        "Other", "", fields[1].trim(), fields[2].trim(),
                        "Cash", "Migrated legacy payment"));
            } else {
                migrated.add(line);
            }
        }
        return migrated;
    }

    private String findAttendanceClass(String studentId, String date,
            List<String> bookings, List<String> classes) {
        Map<String, String> dateByClass = new HashMap<>();
        for (String line : classes) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 3) {
                dateByClass.put(fields[0].trim().toUpperCase(Locale.ROOT),
                        fields[2].trim());
            }
        }
        Map<String, String[]> latestBookingByClass = new LinkedHashMap<>();
        for (String line : bookings) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 3 && fields[0].trim()
                    .equalsIgnoreCase(studentId)) {
                latestBookingByClass.put(fields[1].trim().toUpperCase(Locale.ROOT),
                        fields);
            }
        }
        String matchingClass = null;
        for (Map.Entry<String, String[]> booking : latestBookingByClass.entrySet()) {
            String[] fields = booking.getValue();
            if (!"Booked".equalsIgnoreCase(fields[2].trim())
                    || !date.equals(dateByClass.get(booking.getKey()))) {
                continue;
            }
            if (matchingClass != null
                    && !matchingClass.equalsIgnoreCase(booking.getKey())) {
                return "";
            }
            matchingClass = fields[1].trim();
        }
        return matchingClass == null ? "" : matchingClass;
    }

    private void seedRelativeSchedules(List<String> migratedClasses,
            List<String> users, List<String> ratings,
            List<String> attendance) throws IOException {
        List<String> instructors = userIds(users, "Instructor");
        List<String> students = userIds(users, "Student");
        if (instructors.isEmpty() || students.isEmpty()) {
            return;
        }
        List<String> classes = new ArrayList<>(migratedClasses);
        List<String> bookingRows = new ArrayList<>(read("bookings.txt"));
        List<String> ratingRows = new ArrayList<>(ratings);
        List<String> attendanceRows = new ArrayList<>(attendance);
        List<String> futureSeedIds = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (Map.Entry<String, List<String>> entry : SEED_CLASSES.entrySet()) {
            int present = countUpcomingClasses(classes, entry.getKey(), today);
            int classChoice = present;
            while (present < 2) {
                String className = entry.getValue().get(
                        classChoice % entry.getValue().size());
                String instructorId = null;
                LocalDate date = null;
                LocalTime time = null;
                int firstInstructor = (present + SEED_CLASSES.keySet().size())
                        % instructors.size();
                for (int attempt = 0; attempt < instructors.size(); attempt++) {
                    String candidateInstructor = instructors.get(
                            (firstInstructor + attempt) % instructors.size());
                    LocalDate candidateDate = findSeedDate(classes, today,
                            candidateInstructor);
                    LocalTime candidateTime = candidateDate == null ? null
                            : findSeedTime(classes, candidateDate,
                                    candidateInstructor);
                    if (candidateDate != null && candidateTime != null) {
                        instructorId = candidateInstructor;
                        date = candidateDate;
                        time = candidateTime;
                        break;
                    }
                }
                if (date == null || time == null || instructorId == null) {
                    break;
                }
                String classId = IdGenerator.nextId("CLS");
                commitSeededId("CLS", classId);
                classes.add(classId + "," + className + "," + date + ","
                        + time + "," + instructorId
                        + ",60,Scheduled,20,Main Training Hall");
                futureSeedIds.add(classId);
                present++;
                classChoice++;
            }
        }

        for (String classId : futureSeedIds) {
            addDemoBookings(classId, students, bookingRows, 2);
        }

        seedClassLinkedRecords(classes, instructors, students, bookingRows,
                ratingRows, attendanceRows);
        if (!classes.equals(migratedClasses)) {
            backupOnce("classes.txt");
            write("classes.txt", classes);
        }
        writeSeedFile("bookings.txt", bookingRows, read("bookings.txt"));
        writeSeedFile("ratings.txt", ratingRows, read("ratings.txt"));
        writeSeedFile("attendance.txt", attendanceRows, read("attendance.txt"));
    }

    private void seedClassLinkedRecords(List<String> classes,
            List<String> instructors, List<String> students,
            List<String> bookings, List<String> ratings,
            List<String> attendance) throws IOException {
        Set<String> completedDisciplines = new HashSet<>();
        for (String line : classes) {
            String[] row = line.split(",", -1);
            if (row.length < 7 || !"Completed".equalsIgnoreCase(row[6].trim())) {
                continue;
            }
            String id = row[0].trim();
            String category = discipline(row[1]);
            boolean booked = hasBookedClassReference(bookings, id);
            boolean hasAttendance = hasClassReference(attendance, id, 1);
            boolean hasRating = hasClassReference(ratings, id, 2);
            if (SEED_CLASSES.containsKey(category) && booked
                    && hasAttendance && hasRating) {
                completedDisciplines.add(category);
            }
        }
        int index = 0;
        for (Map.Entry<String, List<String>> entry : SEED_CLASSES.entrySet()) {
            if (completedDisciplines.contains(entry.getKey())) {
                index++;
                continue;
            }
            String classId = IdGenerator.nextId("CLS");
            commitSeededId("CLS", classId);
            String instructorId = instructors.get(index % instructors.size());
            String studentOne = students.get((index * 2) % students.size());
            String studentTwo = students.get((index * 2 + 1) % students.size());
            String studentThree = students.get((index * 2 + 2) % students.size());
            LocalDate date = LocalDate.now().minusDays(index + 1);
            String className = entry.getValue().get(0);
            classes.add(classId + "," + className + "," + date
                    + ",18:00," + instructorId
                    + ",60,Completed,20,Main Training Hall");
            addBooking(bookings, studentOne, classId);
            addBooking(bookings, studentTwo, classId);
            addBooking(bookings, studentThree, classId);
            attendance.add(studentOne + "," + classId + "," + date
                    + ",Present," + LocalDateTime.now());
            if (!studentOne.equalsIgnoreCase(studentTwo)) {
                attendance.add(studentTwo + "," + classId + "," + date
                        + ",Late," + LocalDateTime.now());
            }
            if (!studentThree.equalsIgnoreCase(studentOne)
                    && !studentThree.equalsIgnoreCase(studentTwo)) {
                attendance.add(studentThree + "," + classId + "," + date
                        + ",Absent," + LocalDateTime.now());
            }
            ratings.add(studentOne + "," + instructorId + "," + classId
                    + ",5," + LocalDateTime.now());
            index++;
        }
    }

    private int countUpcomingClasses(List<String> classes, String category,
            LocalDate today) {
        int count = 0;
        for (String line : classes) {
            String[] row = line.split(",", -1);
            if (row.length < 7 || !category.equals(discipline(row[1]))
                    || !"Scheduled".equalsIgnoreCase(row[6].trim())) {
                continue;
            }
            try {
                LocalDate date = LocalDate.parse(row[2].trim());
                if (!date.isBefore(today) && !date.isAfter(today.plusDays(7))) {
                    count++;
                }
            } catch (RuntimeException ignored) {
            }
        }
        return count;
    }

    private LocalDate findSeedDate(List<String> classes, LocalDate today,
            String instructorId) {
        for (int offset = 1; offset <= 7; offset++) {
            LocalDate date = today.plusDays(offset);
            if (findSeedTime(classes, date, instructorId) != null) {
                return date;
            }
        }
        return null;
    }

    private LocalTime findSeedTime(List<String> classes, LocalDate date,
            String instructorId) {
        List<LocalTime> candidates = new ArrayList<>();
        for (LocalTime time = LocalTime.of(18, 0);
                !time.isAfter(LocalTime.of(21, 0)); time = time.plusMinutes(30)) {
            candidates.add(time);
        }
        for (LocalTime time = LocalTime.of(7, 0);
                !time.isAfter(LocalTime.of(17, 30)); time = time.plusMinutes(30)) {
            candidates.add(time);
        }
        for (LocalTime time : candidates) {
            LocalTime end = time.plusMinutes(60);
            if (end.isAfter(LocalTime.of(22, 0))) {
                continue;
            }
            boolean overlaps = false;
            for (String line : classes) {
                String[] row = line.split(",", -1);
                if (row.length < 5
                        || !row[4].trim().equalsIgnoreCase(instructorId)
                        || !date.toString().equals(row[2].trim())
                        || row.length > 6 && !"Scheduled".equalsIgnoreCase(row[6].trim())) {
                    continue;
                }
                try {
                    LocalTime otherStart = LocalTime.parse(row[3].trim());
                    int duration = row.length > 5 && !row[5].trim().isEmpty()
                            ? Integer.parseInt(row[5].trim()) : 60;
                    LocalTime otherEnd = otherStart.plusMinutes(duration);
                    if (time.isBefore(otherEnd) && otherStart.isBefore(end)) {
                        overlaps = true;
                        break;
                    }
                } catch (RuntimeException ignored) {
                }
            }
            if (!overlaps) {
                return time;
            }
        }
        return null;
    }

    private void addDemoBookings(String classId, List<String> students,
            List<String> bookings, int desiredCount) {
        int existing = 0;
        for (String line : bookings) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 3 && fields[1].trim()
                    .equalsIgnoreCase(classId)
                    && "Booked".equalsIgnoreCase(fields[2].trim())) {
                existing++;
            }
        }
        for (String student : students) {
            if (existing >= desiredCount) {
                break;
            }
            if (!hasStudentClass(bookings, student, classId)) {
                addBooking(bookings, student, classId);
                existing++;
            }
        }
    }

    private void addBooking(List<String> bookings, String studentId,
            String classId) {
        if (!hasStudentClass(bookings, studentId, classId)) {
            bookings.add(studentId + "," + classId + ",Booked");
        }
    }

    private boolean hasStudentClass(List<String> rows, String studentId,
            String classId) {
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 2 && fields[0].trim()
                    .equalsIgnoreCase(studentId)
                    && fields[1].trim().equalsIgnoreCase(classId)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasClassReference(List<String> rows, String classId,
            int classColumn) {
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length > classColumn && fields[classColumn].trim()
                    .equalsIgnoreCase(classId)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBookedClassReference(List<String> rows, String classId) {
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 3 && fields[1].trim()
                    .equalsIgnoreCase(classId)
                    && "Booked".equalsIgnoreCase(fields[2].trim())) {
                return true;
            }
        }
        return false;
    }

    private List<String> userIds(List<String> users, String role) {
        List<String> ids = new ArrayList<>();
        for (String line : users) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 5 && role.equalsIgnoreCase(fields[4].trim())) {
                ids.add(fields[0].trim());
            }
        }
        return ids;
    }

    private String discipline(String className) {
        int separator = className.indexOf(" - ");
        return separator < 0 ? "" : className.substring(0, separator).trim();
    }

    private void writeSeedFile(String name, List<String> rows,
            List<String> existingRows) throws IOException {
        if (!rows.equals(existingRows)) {
            backupOnce(name);
            write(name, rows);
        }
    }

    private void commitSeededId(String prefix, String id) throws IOException {
        backupOnce("id-sequences.txt");
        IdGenerator.commitId(prefix, id);
    }

    private static Map<String, List<String>> createSeedClasses() {
        Map<String, List<String>> seed = new LinkedHashMap<>();
        seed.put("Karate", Arrays.asList("Karate - Beginner",
                "Karate - Intermediate"));
        seed.put("Judo", Arrays.asList("Judo - Fundamentals",
                "Judo - Throws and Grappling"));
        seed.put("Taekwondo", Arrays.asList("Taekwondo - Beginner",
                "Taekwondo - Intermediate"));
        seed.put("MMA", Arrays.asList("MMA - Fundamentals", "MMA - Striking"));
        seed.put("Self-Defence", Arrays.asList(
                "Self-Defence - Fundamentals",
                "Self-Defence - Situational Skills"));
        return Collections.unmodifiableMap(seed);
    }

    private boolean isPast(String date, String time, LocalDate today) {
        try {
            return LocalDateTime.of(LocalDate.parse(date.trim()),
                    LocalTime.parse(time.trim())).isBefore(LocalDateTime.now());
        } catch (RuntimeException ex) {
            return true;
        }
    }

    private void writeIfChanged(String fileName, List<String> original,
            List<String> migrated) throws IOException {
        if (!original.equals(migrated)) {
            backupOnce(fileName);
            write(fileName, migrated);
        }
    }

    private void backupOnce(String fileName) throws IOException {
        if (backedUpThisRun.add(fileName)) {
            backup(fileName);
        }
    }

    private void backup(String fileName) throws IOException {
        Path source = DATA.resolve(fileName);
        Path backup = BACKUPS.resolve(fileName + ".pre-migration.bak");
        if (!Files.exists(source)) {
            return;
        }
        if (!Files.exists(backup)) {
            Files.copy(source, backup);
            return;
        }
        if (!java.util.Arrays.equals(Files.readAllBytes(source),
                Files.readAllBytes(backup))) {
            String timestamp = java.time.LocalDateTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
            Path datedBackup = BACKUPS.resolve(fileName
                    + ".pre-migration-" + timestamp + ".bak");
            int suffix = 1;
            while (Files.exists(datedBackup)) {
                datedBackup = BACKUPS.resolve(fileName + ".pre-migration-"
                        + timestamp + "-" + suffix++ + ".bak");
            }
            Files.copy(source, datedBackup);
        }
    }

    private List<String> read(String fileName) throws IOException {
        Path path = DATA.resolve(fileName);
        return Files.exists(path)
                ? Files.readAllLines(path, StandardCharsets.UTF_8)
                : new ArrayList<>();
    }

    private void write(String fileName, List<String> rows) throws IOException {
        Path path = DATA.resolve(fileName);
        AtomicFileWriter.replaceLines(path, rows);
    }
}
