package service;

import filehandling.FileManager;
import gui.ComboItem;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import model.Attendance;
import model.ClassSchedule;

public class AttendanceService {

    private static final Path FILE = Paths.get("data", "attendance.txt");

    public boolean recordAttendance(String studentId, String classId,
            String date, String status) {
        if (!validStatus(status) || blank(studentId) || blank(classId) || blank(date)) {
            return false;
        }
        LocalDate sessionDate;
        try {
            sessionDate = LocalDate.parse(date.trim());
            ClassSchedule schedule = new DropdownService()
                    .getClassSchedule(classId.trim());
            if (schedule == null
                    || ClassSchedule.CANCELLED.equals(schedule.getStatus())
                    || !schedule.getDate().equals(sessionDate)) {
                return false;
            }
            boolean eligible = new DropdownService()
                    .getBookedStudentOptions(classId.trim()).stream()
                    .anyMatch(item -> item.getId().equalsIgnoreCase(studentId.trim()));
            if (!eligible) {
                return false;
            }
        } catch (DateTimeParseException | IllegalArgumentException
                | IllegalStateException ex) {
            return false;
        }
        if (hasRecord(studentId, classId, sessionDate)) {
            return false;
        }
        return append(studentId.trim(), classId.trim(), sessionDate, status.trim());
    }

    public boolean correctAttendance(String studentId, String classId,
            String date, String status) {
        if (!validStatus(status) || blank(studentId) || blank(classId) || blank(date)) {
            return false;
        }
        try {
            LocalDate sessionDate = LocalDate.parse(date.trim());
            List<String> rows = Files.readAllLines(FILE, StandardCharsets.UTF_8);
            boolean found = false;
            List<String> changed = new ArrayList<>();
            for (String line : rows) {
                String[] fields = line.split(",", -1);
                boolean exactMatch = fields.length >= 4
                        && fields[0].trim().equalsIgnoreCase(studentId.trim())
                        && fields[1].trim().equalsIgnoreCase(classId.trim())
                        && fields[2].trim().equals(sessionDate.toString());
                if (exactMatch && !found) {
                    changed.add(studentId.trim() + "," + classId.trim() + ","
                            + sessionDate + "," + status.trim() + ","
                            + LocalDateTime.now());
                    found = true;
                } else {
                    changed.add(line);
                }
            }
            return found && writeRows(changed);
        } catch (IOException | DateTimeParseException ex) {
            throw new IllegalStateException("Could not correct attendance.", ex);
        }
    }

    public List<Attendance> getAttendance(String studentId, String classId,
            LocalDate from, LocalDate through) {
        List<Attendance> entries = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length < 3) {
                    continue;
                }
                String storedClass = fields.length >= 4 ? fields[1].trim() : "";
                String dateField = fields.length >= 4 ? fields[2].trim() : fields[1].trim();
                String status = fields.length >= 4 ? fields[3].trim() : fields[2].trim();
                try {
                    LocalDate date = LocalDate.parse(dateField);
                    if ((blank(studentId) || fields[0].trim()
                            .equalsIgnoreCase(studentId.trim()))
                            && (blank(classId) || storedClass
                            .equalsIgnoreCase(classId.trim()))
                            && (from == null || !date.isBefore(from))
                            && (through == null || !date.isAfter(through))) {
                        entries.add(new Attendance(fields[0].trim(), storedClass,
                                date, status));
                    }
                } catch (DateTimeParseException ignored) {
                    // Skip malformed rows in read-only views.
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read attendance.", ex);
        }
        entries.sort((first, second) -> second.getDate().compareTo(first.getDate()));
        return entries;
    }

    public double attendancePercentage(String studentId, LocalDate from,
            LocalDate through) {
        List<Attendance> entries = getAttendance(studentId, null, from, through);
        if (entries.isEmpty()) {
            return 0;
        }
        long attended = entries.stream().filter(entry ->
                "Present".equalsIgnoreCase(entry.getStatus())
                || "Late".equalsIgnoreCase(entry.getStatus())).count();
        return attended * 100.0 / entries.size();
    }

    public double weeklyPercentage(String studentId, LocalDate referenceDate) {
        LocalDate date = referenceDate == null ? LocalDate.now() : referenceDate;
        return attendancePercentage(studentId,
                date.with(DayOfWeek.MONDAY), date);
    }

    public double monthlyPercentage(String studentId, YearMonth month) {
        YearMonth value = month == null ? YearMonth.now() : month;
        return attendancePercentage(studentId, value.atDay(1), value.atEndOfMonth());
    }

    public boolean isEligibleForClass(String studentId, String classId) {
        try {
            List<ComboItem> eligible =
                    new DropdownService().getBookedStudentOptions(classId);
            return eligible.stream().anyMatch(item ->
                    item.getId().equalsIgnoreCase(studentId));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return false;
        }
    }

    private boolean hasRecord(String studentId, String classId, LocalDate date) {
        boolean hasUnresolvedLegacy = false;
        for (Attendance entry : getAttendance(studentId, null, date, date)) {
            if (entry.getClassId().equalsIgnoreCase(classId)) {
                return true;
            }
            hasUnresolvedLegacy |= entry.getClassId().isEmpty();
        }
        if (hasUnresolvedLegacy) {
            String resolvedClass = null;
            try {
                DropdownService lookups = new DropdownService();
                for (ComboItem option : lookups.getAttendanceClassOptions()) {
                    if (!date.toString().equals(
                            lookups.getClassDate(option.getId()))) {
                        continue;
                    }
                    boolean booked = lookups.getBookedStudentOptions(option.getId())
                            .stream().anyMatch(student -> student.getId()
                                    .equalsIgnoreCase(studentId));
                    if (!booked) {
                        continue;
                    }
                    if (resolvedClass != null
                            && !resolvedClass.equalsIgnoreCase(option.getId())) {
                        return false;
                    }
                    resolvedClass = option.getId();
                }
            } catch (IllegalArgumentException | IllegalStateException ex) {
                return false;
            }
            return classId.equalsIgnoreCase(resolvedClass);
        }
        return false;
    }

    private boolean append(String studentId, String classId,
            LocalDate date, String status) {
        String record = studentId + "," + classId + "," + date + ","
                + status + "," + LocalDateTime.now();
        if (!new FileManager().saveAttendance(record)) {
            return false;
        }
        return true;
    }

    private boolean writeRows(List<String> rows) throws IOException {
        Path temporary = Paths.get("data", "attendance.txt.tmp");
        Files.write(temporary, rows, StandardCharsets.UTF_8);
        try {
            Files.move(temporary, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
            Files.move(temporary, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        return true;
    }

    private boolean validStatus(String status) {
        return "Present".equals(status) || "Absent".equals(status)
                || "Late".equals(status);
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public void recordAttendance() {
        System.out.println("Use the attendance officer dashboard to record attendance.");
    }

    public void viewAttendance() {
        for (Attendance entry : getAttendance(null, null, null, null)) {
            System.out.println(entry.getStudentId() + " | " + entry.getClassId()
                    + " | " + entry.getDate() + " | " + entry.getStatus());
        }
    }
}
