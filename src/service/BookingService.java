package service;

import filehandling.FileManager;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.logging.Level;
import java.util.logging.Logger;
import model.SessionContext;
import model.User;

public class BookingService {

    private static final Logger LOGGER =
            Logger.getLogger(BookingService.class.getName());
    private static final Path USERS_FILE = Paths.get("data", "users.txt");
    private static final Path CLASSES_FILE = Paths.get("data", "classes.txt");
    private static final Path BOOKINGS_FILE = Paths.get("data", "bookings.txt");
    private static final Object BOOKING_LOCK = new Object();

    @Deprecated
    public boolean cancelBooking(String studentId, String classId) {
        return false;
    }

    public boolean cancelBooking(SessionContext session, String classId) {
        synchronized (BOOKING_LOCK) {
            if (!isAuthenticatedStudent(session) || blank(classId)) {
                return false;
            }
            return new FileManager().updateBookingStatus(
                    session.getUserId(), classId.trim(), "Cancelled");
        }
    }

    @Deprecated
    public boolean bookClass(String studentId, String classId) {
        return false;
    }

    public boolean bookClass(SessionContext session, String classId) {
        synchronized (BOOKING_LOCK) {
            if (!isAuthenticatedStudent(session) || blank(classId)) {
                return false;
            }

            try {
                ClassRecord target = findClass(classId.trim());
                if (!isBookable(target) || hasActiveBooking(session.getUserId(),
                        target.id) || remainingPlaces(target) <= 0) {
                    return false;
                }
                return new FileManager().saveBooking(
                        session.getUserId() + "," + target.id + ",Booked");
            } catch (IOException | RuntimeException ex) {
                LOGGER.log(Level.SEVERE, "Could not book class.", ex);
                return false;
            }
        }
    }

    @Deprecated
    public boolean rescheduleBooking(String studentId,
            String currentClassId, String replacementClassId) {
        return false;
    }

    public boolean rescheduleBooking(SessionContext session,
            String currentClassId, String replacementClassId) {
        synchronized (BOOKING_LOCK) {
            if (!isAuthenticatedStudent(session) || blank(currentClassId)
                    || blank(replacementClassId)
                    || currentClassId.trim().equalsIgnoreCase(
                            replacementClassId.trim())) {
                return false;
            }

            try {
                ClassRecord current = findClass(currentClassId.trim());
                ClassRecord replacement = findClass(replacementClassId.trim());
                if (current == null || !isBookable(replacement)
                        || hasActiveBooking(session.getUserId(), replacement.id)
                        || remainingPlaces(replacement) <= 0
                        || conflictsWithOtherBooking(session.getUserId(),
                                current.id, replacement)) {
                    return false;
                }

                List<String> rows = Files.readAllLines(BOOKINGS_FILE,
                        StandardCharsets.UTF_8);
                boolean markedOldBooking = false;
                List<String> updated = new ArrayList<>();
                for (String line : rows) {
                    String[] fields = line.split(",", -1);
                    if (fields.length >= 3
                            && fields[0].trim().equalsIgnoreCase(session.getUserId())
                            && fields[1].trim().equalsIgnoreCase(current.id)
                            && "Booked".equalsIgnoreCase(fields[2].trim())) {
                        updated.add(fields[0].trim() + "," + fields[1].trim()
                                + ",Rescheduled");
                        markedOldBooking = true;
                    } else {
                        updated.add(line);
                    }
                }
                if (!markedOldBooking) {
                    return false;
                }
                updated.add(session.getUserId() + "," + replacement.id + ",Booked");
                AtomicFileWriter.replaceLines(BOOKINGS_FILE, updated);
                return true;
            } catch (IOException | RuntimeException ex) {
                LOGGER.log(Level.SEVERE, "Could not reschedule booking.", ex);
                return false;
            }
        }
    }

    public synchronized int getRemainingPlaces(String classId) {
        if (blank(classId)) {
            return -1;
        }
        try {
            ClassRecord classRecord = findClass(classId.trim());
            return classRecord == null ? -1 : remainingPlaces(classRecord);
        } catch (IOException | RuntimeException ex) {
            LOGGER.log(Level.SEVERE, "Could not determine class capacity.", ex);
            return -1;
        }
    }

    @Deprecated
    public synchronized Set<String> getReschedulableClassIds(
            String studentId, String currentClassId) {
        return java.util.Collections.emptySet();
    }

    public synchronized Set<String> getReschedulableClassIds(
            SessionContext session, String currentClassId) {
        if (!isAuthenticatedStudent(session) || blank(currentClassId)) {
            return java.util.Collections.emptySet();
        }
        try {
            ClassRecord current = findClass(currentClassId.trim());
            if (current == null || !isBookable(current)
                    || !hasActiveBooking(session.getUserId(), current.id)) {
                return java.util.Collections.emptySet();
            }
            Set<String> eligible = new LinkedHashSet<>();
            for (String line : Files.readAllLines(CLASSES_FILE,
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length < 4) {
                    continue;
                }
                ClassRecord candidate = findClass(fields[0].trim());
                if (candidate != null && isBookable(candidate)
                        && !candidate.id.equalsIgnoreCase(current.id)
                        && !hasActiveBooking(session.getUserId(), candidate.id)
                        && remainingPlaces(candidate) > 0
                        && !conflictsWithOtherBooking(session.getUserId(),
                                current.id, candidate)) {
                    eligible.add(candidate.id.toUpperCase(Locale.ROOT));
                }
            }
            return eligible;
        } catch (IOException | RuntimeException ex) {
            LOGGER.log(Level.SEVERE,
                    "Could not load eligible rescheduling classes.", ex);
            return java.util.Collections.emptySet();
        }
    }

    private boolean isAuthenticatedStudent(SessionContext session) {
        if (session == null || !session.hasRole("Student")
                || blank(session.getUserId())) {
            return false;
        }
        try {
            return Files.readAllLines(USERS_FILE, StandardCharsets.UTF_8).stream()
                    .map(line -> line.split(",", -1))
                    .anyMatch(fields -> fields.length >= 5
                            && "Student".equalsIgnoreCase(fields[4].trim())
                            && fields[0].trim().equalsIgnoreCase(session.getUserId())
                            && fields[3].trim().equals(session.getFullName()));
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "Could not verify student session.", ex);
            return false;
        }
    }

    private ClassRecord findClass(String classId) throws IOException {
        for (String line : Files.readAllLines(CLASSES_FILE,
                StandardCharsets.UTF_8)) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 4
                    && fields[0].trim().equalsIgnoreCase(classId)) {
                try {
                    int duration = fields.length > 5 && !fields[5].trim().isEmpty()
                            ? Integer.parseInt(fields[5].trim()) : 60;
                    int capacity = fields.length > 7 && !fields[7].trim().isEmpty()
                            ? Integer.parseInt(fields[7].trim()) : 20;
                    return new ClassRecord(fields[0].trim(),
                            LocalDateTime.of(LocalDate.parse(fields[2].trim()),
                                    LocalTime.parse(fields[3].trim())),
                            fields.length > 4 ? fields[4].trim() : "",
                            fields.length > 6 && !fields[6].trim().isEmpty()
                                    ? fields[6].trim() : "Scheduled",
                            duration, capacity);
                } catch (DateTimeParseException | NumberFormatException ex) {
                    throw new IllegalStateException(
                            "Class data contains an invalid date, time or capacity.", ex);
                }
            }
        }
        return null;
    }

    private boolean isBookable(ClassRecord classRecord) throws IOException {
        if (classRecord == null
                || !"Scheduled".equalsIgnoreCase(classRecord.status)
                || !classRecord.dateTime.isAfter(LocalDateTime.now())
                || classRecord.capacity <= 0 || blank(classRecord.instructorId)) {
            return false;
        }
        for (String line : Files.readAllLines(USERS_FILE,
                StandardCharsets.UTF_8)) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 5
                    && fields[0].trim().equalsIgnoreCase(classRecord.instructorId)
                    && "Instructor".equalsIgnoreCase(fields[4].trim())) {
                return true;
            }
        }
        return false;
    }

    private int remainingPlaces(ClassRecord classRecord) throws IOException {
        Map<String, String> latestStatusByStudent = new LinkedHashMap<>();
        for (String line : Files.readAllLines(BOOKINGS_FILE,
                StandardCharsets.UTF_8)) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 3
                    && fields[1].trim().equalsIgnoreCase(classRecord.id)) {
                latestStatusByStudent.put(fields[0].trim().toUpperCase(Locale.ROOT),
                        fields[2].trim());
            }
        }
        int booked = 0;
        for (String status : latestStatusByStudent.values()) {
            if ("Booked".equalsIgnoreCase(status)) {
                booked++;
            }
        }
        return Math.max(0, classRecord.capacity - booked);
    }

    private boolean hasActiveBooking(String studentId, String classId)
            throws IOException {
        String latestStatus = null;
        for (String line : Files.readAllLines(BOOKINGS_FILE,
                StandardCharsets.UTF_8)) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 3
                    && fields[0].trim().equalsIgnoreCase(studentId)
                    && fields[1].trim().equalsIgnoreCase(classId)) {
                latestStatus = fields[2].trim();
            }
        }
        return "Booked".equalsIgnoreCase(latestStatus);
    }

    private boolean conflictsWithOtherBooking(String studentId,
            String currentClassId, ClassRecord replacement) throws IOException {
        Map<String, String> latestStatusByClass = new LinkedHashMap<>();
        for (String line : Files.readAllLines(BOOKINGS_FILE,
                StandardCharsets.UTF_8)) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 3
                    && fields[0].trim().equalsIgnoreCase(studentId)) {
                latestStatusByClass.put(fields[1].trim().toUpperCase(Locale.ROOT),
                        fields[2].trim());
            }
        }
        for (Map.Entry<String, String> booking : latestStatusByClass.entrySet()) {
            if (!"Booked".equalsIgnoreCase(booking.getValue())
                    || booking.getKey().equalsIgnoreCase(currentClassId)) {
                continue;
            }
            ClassRecord other = findClass(booking.getKey());
            if (other != null && overlaps(other, replacement)) {
                return true;
            }
        }
        return false;
    }

    private boolean overlaps(ClassRecord first, ClassRecord second) {
        LocalDateTime firstEnd = first.dateTime.plusMinutes(first.durationMinutes);
        LocalDateTime secondEnd = second.dateTime.plusMinutes(second.durationMinutes);
        return first.dateTime.isBefore(secondEnd)
                && second.dateTime.isBefore(firstEnd);
    }

    private static boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static final class ClassRecord {

        private final String id;
        private final LocalDateTime dateTime;
        private final String instructorId;
        private final String status;
        private final int durationMinutes;
        private final int capacity;

        private ClassRecord(String id, LocalDateTime dateTime,
                String instructorId, String status, int durationMinutes,
                int capacity) {
            this.id = id;
            this.dateTime = dateTime;
            this.instructorId = instructorId;
            this.status = status;
            this.durationMinutes = durationMinutes;
            this.capacity = capacity;
        }
    }
}
