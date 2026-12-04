package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import model.SessionContext;
import model.ClassSchedule;

public class InstructorService {

    private static final Path CLASSES = Paths.get("data", "classes.txt");
    private static final Path BOOKINGS = Paths.get("data", "bookings.txt");
    private static final LocalTime OPENING_TIME = LocalTime.of(7, 0);
    private static final LocalTime LAST_START_TIME = LocalTime.of(21, 30);
    private static final LocalTime CLOSING_TIME = LocalTime.of(22, 0);
    private final String instructorId;
    private final SessionContext session;

    public InstructorService() {
        this((SessionContext) null);
    }

    @Deprecated
    public InstructorService(String instructorId) {
        this.instructorId = "";
        this.session = null;
    }

    public InstructorService(SessionContext session) {
        this.session = session;
        this.instructorId = session != null && session.hasRole("Instructor")
                ? session.getUserId() : "";
    }

    public String getInstructorId() {
        return instructorId;
    }

    public static List<LocalTime> getAvailableSlots(LocalDate date) {
        List<LocalTime> slots = new ArrayList<>();
        if (date == null) {
            return slots;
        }
        LocalTime first = OPENING_TIME;
        if (date.equals(LocalDate.now())) {
            LocalDateTime earliest = LocalDateTime.now().plusMinutes(30);
            if (!earliest.toLocalDate().equals(date)) {
                return slots;
            }
            LocalTime earliestSlot = ceilToSlot(earliest).toLocalTime();
            if (earliestSlot.isAfter(first)) {
                first = earliestSlot;
            }
        }
        for (LocalTime slot = first; !slot.isAfter(LAST_START_TIME);
                slot = slot.plusMinutes(30)) {
            slots.add(slot);
        }
        return slots;
    }

    public List<LocalTime> getAvailableSlots(LocalDate date, String className,
            int durationMinutes, String ignoredClassId) {
        List<LocalTime> available = new ArrayList<>();
        for (LocalTime slot : getAvailableSlots(date)) {
            ClassSchedule candidate = new ClassSchedule(
                    ignoredClassId == null ? "" : ignoredClassId,
                    className, date, slot, instructorId, durationMinutes,
                    ClassSchedule.SCHEDULED);
            if (isValid(className, date, slot, durationMinutes)
                    && !overlaps(candidate, ignoredClassId)) {
                available.add(slot);
            }
        }
        return available;
    }

    public boolean createSchedule(String className, LocalDate date,
            LocalTime time) {
        return createSchedule(className, date, time, 60);
    }

    public boolean createSchedule(String className, LocalDate date,
            LocalTime time, int durationMinutes) {
        return createSchedule(IdGenerator.nextId("CLS"), className, date,
                time, durationMinutes);
    }

    public boolean createSchedule(String classId, String className,
            LocalDate date, LocalTime time, int durationMinutes) {
        return createSchedule(classId, className, date, time, durationMinutes,
                20, "Main Training Hall");
    }

    public boolean createSchedule(String classId, String className,
            LocalDate date, LocalTime time, int durationMinutes,
            int capacity, String location) {
        if (!isAuthenticatedInstructor() || instructorId.isEmpty() || classId == null
                || !classId.matches("(?i)CLS\\d{3,}")
                || !isValid(className, date, time, durationMinutes)
                || capacity <= 0 || !validLocation(location)) {
            return false;
        }
        ClassSchedule candidate = new ClassSchedule(classId, className.trim(),
                date, time, instructorId, durationMinutes, capacity,
                location.trim(),
                ClassSchedule.SCHEDULED);
        if (find(classId) != null || overlaps(candidate, null)) {
            return false;
        }

        IdGenerator.commitId("CLS", classId);
        return append(candidate);
    }

    public boolean createSchedule(String classId, String className,
            String date, String time) {
        if (!isAuthenticatedInstructor() || classId == null || className == null
                || date == null || time == null) {
            return false;
        }
        try {
            LocalDate parsedDate = LocalDate.parse(date.trim());
            LocalTime parsedTime = LocalTime.parse(time.trim());
            if (!isValid(className, parsedDate, parsedTime, 60)
                    || find(classId) != null || overlaps(new ClassSchedule(
                            classId.trim(), className.trim(), parsedDate, parsedTime,
                            instructorId, 60, ClassSchedule.SCHEDULED), null)) {
                return false;
            }
            if (!instructorId.isEmpty()) {
                IdGenerator.commitId("CLS", classId.trim());
            } else {
                IdGenerator.commitId("C", classId.trim());
            }
            return append(new ClassSchedule(classId.trim(), className.trim(),
                    parsedDate, parsedTime, instructorId, 60,
                    ClassSchedule.SCHEDULED));
        } catch (DateTimeParseException | IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean updateSchedule(String classId, String className,
            LocalDate date, LocalTime time, int durationMinutes) {
        ClassSchedule existing = find(classId);
        return existing != null && updateSchedule(classId, className, date, time,
                durationMinutes, existing.getCapacity(), existing.getLocation());
    }

    public boolean updateSchedule(String classId, String className,
            LocalDate date, LocalTime time, int durationMinutes,
            int capacity, String location) {
        ClassSchedule existing = find(classId);
        if (!isAuthenticatedInstructor() || existing == null
                || !existing.getInstructorId().equalsIgnoreCase(instructorId)
                || !ClassSchedule.SCHEDULED.equals(existing.getStatus())
                || !isValid(className, date, time, durationMinutes)
                || capacity <= 0 || !validLocation(location)) {
            return false;
        }
        ClassSchedule updated = new ClassSchedule(existing.getClassId(),
                className.trim(), date, time, instructorId, durationMinutes,
                capacity, location.trim(),
                existing.getStatus());
        if (overlaps(updated, existing.getClassId())) {
            return false;
        }
        return replace(updated, existing.getClassId());
    }

    public boolean reschedule(String classId, LocalDate date, LocalTime time) {
        ClassSchedule existing = find(classId);
        return existing != null && updateSchedule(classId,
                existing.getClassName(), date, time, existing.getDurationMinutes());
    }

    public boolean cancelSchedule(String classId) {
        return updateStatus(classId, ClassSchedule.CANCELLED);
    }

    public boolean completeSchedule(String classId) {
        return updateStatus(classId, ClassSchedule.COMPLETED);
    }

    public List<ClassSchedule> listSchedules(String instructorFilter) {
        if (!isAuthenticatedInstructor()
                || (instructorFilter != null && !instructorFilter.trim().isEmpty()
                && !instructorId.equalsIgnoreCase(instructorFilter.trim()))) {
            return new ArrayList<>();
        }
        List<ClassSchedule> schedules = readSchedules();
        schedules.removeIf(schedule -> !schedule.getInstructorId()
                .equalsIgnoreCase(instructorId));
        schedules.sort(Comparator.comparing(ClassSchedule::getDate)
                .thenComparing(ClassSchedule::getStartTime)
                .thenComparing(ClassSchedule::getClassId,
                        String.CASE_INSENSITIVE_ORDER));
        return schedules;
    }

    public List<ClassSchedule> searchSchedules(String query, String status) {
        String term = query == null ? "" : query.trim().toLowerCase();
        List<ClassSchedule> matches = listSchedules(instructorId);
        matches.removeIf(schedule ->
                (!term.isEmpty() && !schedule.getClassId().toLowerCase().contains(term)
                && !schedule.getClassName().toLowerCase().contains(term)
                && !schedule.getDate().toString().contains(term)
                && !schedule.getStatus().toLowerCase().contains(term))
                || (status != null && !status.isEmpty()
                && !schedule.getStatus().equalsIgnoreCase(status)));
        return matches;
    }

    public ClassSchedule getSchedule(String classId) {
        if (!isAuthenticatedInstructor()) {
            return null;
        }
        ClassSchedule schedule = find(classId);
        return schedule != null && schedule.getInstructorId()
                .equalsIgnoreCase(instructorId) ? schedule : null;
    }

    public int getActiveBookingCount(String classId) {
        ClassSchedule schedule = getSchedule(classId);
        if (schedule == null) {
            return 0;
        }
        Map<String, String> latestStatusByStudent = new LinkedHashMap<>();
        try {
            for (String line : Files.readAllLines(BOOKINGS, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length >= 3
                        && fields[1].trim().equalsIgnoreCase(classId.trim())) {
                    latestStatusByStudent.put(fields[0].trim(),
                            fields[2].trim());
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read class bookings.", ex);
        }
        int count = 0;
        for (String status : latestStatusByStudent.values()) {
            if ("Booked".equalsIgnoreCase(status)) {
                count++;
            }
        }
        return count;
    }

    public boolean isValid(String className, LocalDate date, LocalTime time,
            int durationMinutes) {
        if (className == null || className.trim().isEmpty()
                || !ClassCatalogue.getClassNames().contains(className.trim())
                || date == null || time == null || instructorId.isEmpty()
                || durationMinutes < 30 || durationMinutes > 900
                || durationMinutes % 30 != 0
                || time.isBefore(OPENING_TIME) || time.isAfter(LAST_START_TIME)
                || time.getMinute() % 30 != 0
                || time.plusMinutes(durationMinutes).isAfter(CLOSING_TIME)) {
            return false;
        }
        LocalDate today = LocalDate.now();
        if (date.isBefore(today) || date.isAfter(today.plusDays(7))) {
            return false;
        }
        return !date.equals(today)
                || !LocalDateTime.of(date, time).isBefore(
                        roundUpToSlot(LocalDateTime.now().plusMinutes(30)));
    }

    private boolean validLocation(String location) {
        return location != null && !location.trim().isEmpty()
                && !location.contains(",") && !location.contains("\n")
                && !location.contains("\r");
    }

    private static LocalDateTime roundUpToSlot(LocalDateTime value) {
        return ceilToSlot(value);
    }

    private static LocalDateTime ceilToSlot(LocalDateTime value) {
        int minuteOfDay = value.getHour() * 60 + value.getMinute();
        int extra = value.getSecond() == 0 && value.getNano() == 0 ? 29 : 30;
        int rounded = ((minuteOfDay + extra) / 30) * 30;
        return value.toLocalDate().atStartOfDay().plusMinutes(rounded);
    }

    private boolean updateStatus(String classId, String status) {
        ClassSchedule existing = find(classId);
        if (!isAuthenticatedInstructor() || existing == null
                || !existing.getInstructorId().equalsIgnoreCase(instructorId)
                || !ClassSchedule.SCHEDULED.equals(existing.getStatus())) {
            return false;
        }
        ClassSchedule changed = new ClassSchedule(existing.getClassId(),
                existing.getClassName(), existing.getDate(), existing.getStartTime(),
                existing.getInstructorId(), existing.getDurationMinutes(),
                existing.getCapacity(), existing.getLocation(), status);
        return replace(changed, existing.getClassId());
    }

    private ClassSchedule find(String classId) {
        if (classId == null) {
            return null;
        }
        for (ClassSchedule schedule : readSchedules()) {
            if (schedule.getClassId().equalsIgnoreCase(classId.trim())) {
                return schedule;
            }
        }
        return null;
    }

    private boolean overlaps(ClassSchedule candidate, String ignoredId) {
        for (ClassSchedule other : readSchedules()) {
            if (ignoredId != null && other.getClassId().equalsIgnoreCase(ignoredId)) {
                continue;
            }
            if (!ClassSchedule.SCHEDULED.equals(other.getStatus())
                    || !other.getInstructorId().equalsIgnoreCase(candidate.getInstructorId())
                    || !other.getDate().equals(candidate.getDate())) {
                continue;
            }
            if (candidate.getStartTime().isBefore(other.getEndTime())
                    && other.getStartTime().isBefore(candidate.getEndTime())) {
                return true;
            }
        }
        return false;
    }

    private boolean isAuthenticatedInstructor() {
        if (session == null || !session.hasRole("Instructor")
                || instructorId.isEmpty()) {
            return false;
        }
        try {
            for (String line : Files.readAllLines(Paths.get("data", "users.txt"),
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length >= 5
                        && "Instructor".equalsIgnoreCase(fields[4].trim())
                        && fields[0].trim().equalsIgnoreCase(instructorId)
                        && fields[3].trim().equals(session.getFullName())) {
                    return true;
                }
            }
            return false;
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not verify Instructor account.", ex);
        }
    }

    private boolean append(ClassSchedule schedule) {
        try {
            AtomicFileWriter.appendLine(CLASSES, schedule.toRecord());
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save class schedule.", ex);
        }
    }

    private boolean replace(ClassSchedule updated, String id) {
        List<String> rows = new ArrayList<>();
        boolean found = false;
        for (ClassSchedule schedule : readSchedules()) {
            if (schedule.getClassId().equalsIgnoreCase(id)) {
                rows.add(updated.toRecord());
                found = true;
            } else {
                rows.add(schedule.toRecord());
            }
        }
        if (!found) {
            return false;
        }
        try {
            AtomicFileWriter.replaceLines(CLASSES, rows);
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not update class schedule.", ex);
        }
    }

    private List<ClassSchedule> readSchedules() {
        List<ClassSchedule> result = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(CLASSES, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length < 4) {
                    continue;
                }
                try {
                    result.add(new ClassSchedule(fields[0].trim(), fields[1].trim(),
                            LocalDate.parse(fields[2].trim()),
                            LocalTime.parse(fields[3].trim()),
                            fields.length > 4 ? fields[4].trim() : "",
                            fields.length > 5 ? Integer.parseInt(fields[5].trim()) : 60,
                                fields.length > 7 ? Integer.parseInt(fields[7].trim()) : 20,
                                fields.length > 8 && !fields[8].trim().isEmpty()
                                        ? fields[8].trim() : "Main Training Hall",
                            fields.length > 6 && !fields[6].trim().isEmpty()
                                    ? fields[6].trim() : ClassSchedule.SCHEDULED));
                } catch (DateTimeParseException | NumberFormatException ignored) {
                    // Invalid legacy rows remain untouched and are excluded from typed results.
                }
            }
            return result;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read class schedules.", ex);
        }
    }

    public void createSchedule() {
        if (instructorId.isEmpty()) {
            System.out.println("Sign in as an instructor before creating schedules.");
            return;
        }
        Scanner scanner = new Scanner(System.in);
        List<String> names = ClassCatalogue.getClassNames();
        for (int i = 0; i < names.size(); i++) {
            System.out.println((i + 1) + ". " + names.get(i));
        }
        try {
            System.out.print("Class option: ");
            int option = Integer.parseInt(scanner.nextLine().trim());
            if (option < 1 || option > names.size()) {
                System.out.println("Select a listed class option.");
                return;
            }
            System.out.print("Date (yyyy-MM-dd): ");
            LocalDate date = LocalDate.parse(scanner.nextLine().trim());
            System.out.print("Time (HH:mm): ");
            LocalTime time = LocalTime.parse(scanner.nextLine().trim());
            String id = IdGenerator.nextId("CLS");
            System.out.println(createSchedule(id, names.get(option - 1),
                    date, time, 60)
                    ? "Schedule " + id + " created."
                    : "Could not save schedule. Check availability and session time.");
        } catch (DateTimeParseException | NumberFormatException ex) {
            System.out.println("Enter a valid option, date and time.");
        }
    }

    public void viewSchedule() {
        for (ClassSchedule schedule : listSchedules(instructorId)) {
            System.out.println(schedule.getClassId() + " | "
                    + schedule.getClassName() + " | " + schedule.getDate()
                    + " " + schedule.getStartTime() + " | " + schedule.getStatus());
        }
    }

    public boolean reportIssue(String issueId, String description) {
        if (issueId == null || issueId.trim().isEmpty()
                || description == null || description.trim().isEmpty()
                || issueId.contains(",") || description.contains(",")
                || description.contains("\n") || description.contains("\r")) {
            return false;
        }
        String reporter = instructorId.isEmpty() ? "Instructor"
                : new DropdownService().getInstructorName(instructorId);
        return new FacilitiesService().addIssue(issueId, description,
                "Other", "Medium", reporter, LocalDate.now(), "");
    }

    public void reportIssue() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Issue ID: ");
        String issueId = scanner.nextLine();
        System.out.print("Issue Description: ");
        String description = scanner.nextLine();
        System.out.println(reportIssue(issueId, description)
                ? "Issue Reported Successfully!" : "Could not save issue.");
    }

    public void viewRatings() {
        new RatingService().printRatings(instructorId);
    }
}
