package service;

import java.util.Scanner;
import java.util.ArrayList;

import filehandling.FileManager;
import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;
import java.util.List;
import model.SessionContext;
import model.User;

public class StudentService {

    public boolean submitRating(String studentId, String instructorId,
            String rating) {
        return false;
    }

    public boolean submitRating(String studentId, String instructorId,
            String classId, String rating) {
        return false;
    }

    public boolean submitRating(SessionContext session, String instructorId,
            String classId, String rating) {
        if (!isAuthenticatedStudent(session)
                || instructorId == null || instructorId.trim().isEmpty()
                || rating == null || rating.trim().isEmpty()) {
            return false;
        }
        String studentId = session.getUserId();

        int value;
        try {
            value = Integer.parseInt(rating.trim());
        } catch (NumberFormatException ex) {
            return false;
        }
        if (value < 1 || value > 5) {
            return false;
        }

        FileManager fileManager = new FileManager();
        ArrayList<User> users = fileManager.readUsers();
        boolean studentExists = users.stream().anyMatch(user ->
                "Student".equalsIgnoreCase(user.getRole())
                && user.getUserId().equalsIgnoreCase(studentId.trim()));
        boolean instructorExists = users.stream().anyMatch(user ->
                "Instructor".equalsIgnoreCase(user.getRole())
                && user.getUserId().equalsIgnoreCase(instructorId.trim()));
        if (!studentExists || !instructorExists) {
            return false;
        }

        String normalizedClassId = classId == null ? "" : classId.trim();
        if (normalizedClassId.isEmpty()) {
            try {
                for (gui.ComboItem option : new DropdownService()
                        .getEligibleRatingOptions(session)) {
                    if (new DropdownService().getClassInstructorId(option.getId())
                            .equalsIgnoreCase(instructorId.trim())) {
                        normalizedClassId = option.getId();
                        break;
                    }
                }
            } catch (IllegalArgumentException | IllegalStateException ex) {
                return false;
            }
        }
        if (!normalizedClassId.isEmpty()) {
            boolean eligible = false;
            for (gui.ComboItem option : new DropdownService()
                    .getEligibleRatingOptions(session)) {
                if (option.getId().equalsIgnoreCase(normalizedClassId)) {
                    eligible = true;
                    break;
                }
            }
            if (!eligible) {
                return false;
            }
            try {
                if (!new DropdownService().getClassInstructorId(normalizedClassId)
                        .equalsIgnoreCase(instructorId.trim())) {
                    return false;
                }
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        try (BufferedReader reader = new BufferedReader(
                new FileReader(DataPaths.file("ratings.txt").toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 3
                        && data[0].trim().equalsIgnoreCase(studentId.trim())
                        && data[1].trim().equalsIgnoreCase(instructorId.trim())) {
                    if (data.length < 5
                            || data[2].trim().isEmpty()
                            || data[2].trim().equalsIgnoreCase(normalizedClassId)) {
                        return false;
                    }
                }
            }
        } catch (Exception ex) {
            return false;
        }

        return fileManager.saveRating(studentId.trim() + ","
                + instructorId.trim() + "," + normalizedClassId + "," + value
                + "," + java.time.LocalDateTime.now());
    }

    private boolean isAuthenticatedStudent(SessionContext session) {
        if (session == null || !session.hasRole("Student")
                || session.getUserId().trim().isEmpty()) {
            return false;
        }
        return new FileManager().readUsers().stream()
                .anyMatch(user -> "Student".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
    }

    public boolean addStudent(String studentId, String name,
            String username, String password) {
        return false;
    }

    public boolean addStudent(SessionContext session, String studentId,
            String name, String username, String password) {
        if (!isAuthenticatedAdministrator(session)) {
            return false;
        }

        if (studentId == null || studentId.trim().isEmpty()
                || name == null || name.trim().isEmpty()
                || username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()) {
            return false;
        }

        FileManager fileManager = new FileManager();
        ArrayList<User> users = fileManager.readUsers();
        for (User user : users) {
            if (user.getUserId().equalsIgnoreCase(studentId.trim())
                    || user.getUsername().equalsIgnoreCase(username.trim())) {
                return false;
            }
        }

        if (hasRecordDelimiter(studentId) || hasRecordDelimiter(name)
                || hasRecordDelimiter(username) || hasRecordDelimiter(password)) {
            return false;
        }

        String record =
                studentId.trim() + "," +
                username.trim() + "," +
                password + "," +
                name.trim() + "," +
                "Student";

        IdGenerator.commitId("S", studentId.trim());
        return fileManager.saveUser(record);
    }

    public boolean updateStudent(String studentId, String name,
            String username, String password) {
        return false;
    }

    public boolean updateStudent(SessionContext session, String studentId,
            String name, String username, String password) {
        if (!isAuthenticatedAdministrator(session)) {
            return false;
        }

        if (studentId == null || studentId.trim().isEmpty()
                || name == null || name.trim().isEmpty()
                || username == null || username.trim().isEmpty()
                || password == null) {
            return false;
        }
        if (hasRecordDelimiter(studentId) || hasRecordDelimiter(name)
                || hasRecordDelimiter(username) || hasRecordDelimiter(password)) {
            return false;
        }

        FileManager fileManager = new FileManager();
        ArrayList<User> users = fileManager.readUsers();
        boolean found = false;

        for (User user : users) {
            if (!user.getUserId().equalsIgnoreCase(studentId.trim())
                    && user.getUsername().equalsIgnoreCase(username.trim())) {
                return false;
            }
            if ("Student".equalsIgnoreCase(user.getRole())
                    && user.getUserId().equalsIgnoreCase(studentId.trim())) {
                user.setName(name);
                user.setUsername(username);
                if (!password.isEmpty()) {
                    user.setPassword(password);
                }
                found = true;
                break;
            }
        }

        return found && fileManager.overwriteUsers(users);
    }

    public boolean deleteStudent(String studentId) {
        return false;
    }

    public boolean deleteStudent(SessionContext session, String studentId) {
        if (!isAuthenticatedAdministrator(session)) {
            return false;
        }

        if (studentId == null || studentId.trim().isEmpty()) {
            return false;
        }
        String restriction = deletionRestriction(session, studentId);
        if (restriction != null) {
            throw new IllegalStateException(restriction);
        }

        FileManager fileManager = new FileManager();
        ArrayList<User> users = fileManager.readUsers();
        boolean removed = users.removeIf(user
                -> "Student".equalsIgnoreCase(user.getRole())
                && user.getUserId().equalsIgnoreCase(studentId.trim()));

        return removed && fileManager.overwriteUsers(users);
    }

    public List<User> getStudents(SessionContext session) {
        requireAdministrator(session);
        return new FileManager().readUsers().stream()
                .filter(user -> "Student".equalsIgnoreCase(user.getRole()))
                .collect(java.util.stream.Collectors.toList());
    }

    public String deletionRestriction(SessionContext session, String studentId) {
        requireAdministrator(session);
        if (studentId == null || studentId.trim().isEmpty()) {
            return "Select a Student account.";
        }
        if (hasReference(DataPaths.file("bookings.txt"), 0, studentId)
                || hasReference(DataPaths.file("payments.txt"),
                        -1, studentId)
                || hasReference(DataPaths.file("attendance.txt"), 0, studentId)
                || hasReference(DataPaths.file("ratings.txt"), 0, studentId)) {
            return "This Student has operational history (bookings, payments, "
                    + "attendance or ratings) and cannot be deleted.";
        }
        return null;
    }

    private boolean hasReference(Path file, int fixedColumn, String studentId) {
        if (!Files.exists(file)) {
            return false;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                int column = fixedColumn;
                if (column < 0) {
                    column = fields.length == 3 ? 0 : 1;
                }
                if (fields.length > column
                        && fields[column].trim()
                                .equalsIgnoreCase(studentId.trim())) {
                    return true;
                }
            }
            return false;
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not verify Student record references.", ex);
        }
    }

    private boolean isAuthenticatedAdministrator(SessionContext session) {
        if (session == null || !session.hasRole("Administrator")
                || session.getUserId().trim().isEmpty()) {
            return false;
        }
        return new FileManager().readUsers().stream()
                .anyMatch(user -> "Administrator".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
    }

    private void requireAdministrator(SessionContext session) {
        if (!isAuthenticatedAdministrator(session)) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage Student accounts.");
        }
    }

    private boolean hasRecordDelimiter(String value) {
        return value.contains(",") || value.contains("\n")
                || value.contains("\r");
    }

    @Deprecated
    public void addStudent() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void viewStudents() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void searchStudent() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void updateStudent() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void deleteStudent() {
        throw legacyConsoleDisabled();
    }
    @Deprecated
    public void viewClasses() {
        throw legacyConsoleDisabled();
    }
    @Deprecated
    public void bookClass() {
        System.out.println("Unauthenticated console booking is disabled.");
}
    @Deprecated
    public void submitRating() {
    System.out.println("Unauthenticated console rating submission is disabled.");
}
    @Deprecated
    public void viewBookings() {
    System.out.println("Unauthenticated console booking history is disabled.");
}
    @Deprecated
    public void viewPayments() {
    System.out.println("Unauthenticated console payment history is disabled.");
}


    private UnsupportedOperationException legacyConsoleDisabled() {
        return new UnsupportedOperationException(
                "The legacy console workflow is disabled. "
                + "Start SDAMS with gui.LoginForm.");
    }
}