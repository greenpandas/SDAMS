package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Collections;
import model.SessionContext;
import model.User;

public final class StaffManagementService {

    private static final Path USERS_FILE = Paths.get("data", "users.txt");
    private static final Path PROFILES_FILE =
            Paths.get("data", "instructor-profiles.txt");
    private static final Path CLASSES_FILE = Paths.get("data", "classes.txt");
    private static final Path RATINGS_FILE = Paths.get("data", "ratings.txt");
    private static final Path ISSUES_FILE = Paths.get("data", "issues.txt");
    private static final List<String> STAFF_ROLES =
            Arrays.asList("Instructor", "Facilities Officer");

    public List<User> getStaff() {
        return Collections.emptyList();
    }

    public List<User> getStaff(SessionContext session) {
        requireAdministrator(session);
        List<User> staff = new ArrayList<>();
        for (User user : readUsers()) {
            if (isStaffRole(user.getRole())) {
                staff.add(user);
            }
        }
        return staff;
    }

    public User add(String role, String name, String username, String password,
            String specialisation) {
        throw new IllegalStateException(
                "Authenticated Administrator context is required.");
    }

    public User add(SessionContext session, String role, String name,
            String username, String password, String specialisation) {
        requireAdministrator(session);
        String normalizedRole = normalizeRole(role);
        validate(name, username, password, normalizedRole, specialisation);
        List<User> users = readUsers();
        ensureUnique(users, null, username);
        String prefix = "Instructor".equals(normalizedRole) ? "INS" : "FAC";
        String id = IdGenerator.nextId(prefix);
        IdGenerator.commitId(prefix, id);
        User added = new User(id, username.trim(), password, name.trim(),
                normalizedRole);
        users.add(added);
        List<String> profiles = readProfiles();
        if ("Instructor".equals(normalizedRole)) {
            upsertProfile(profiles, id, specialisation.trim());
        }
        writeStaffData(users, profiles);
        return added;
    }

    public boolean update(String staffId, String name, String username,
            String password, String specialisation) {
        return false;
    }

    public boolean update(SessionContext session, String staffId, String name,
            String username, String password, String specialisation) {
        if (!isAuthenticatedAdministrator(session)) {
            return false;
        }
        if (blank(staffId)) {
            return false;
        }
        List<User> users = readUsers();
        User existing = null;
        for (User user : users) {
            if (isStaffRole(user.getRole())
                    && user.getUserId().equalsIgnoreCase(staffId.trim())) {
                existing = user;
                break;
            }
        }
        if (existing == null) {
            return false;
        }
        String normalizedRole = normalizeRole(existing.getRole());
        validate(name, username,
                blank(password) ? existing.getPassword() : password,
                normalizedRole, specialisation);
        ensureUnique(users, existing.getUserId(), username);
        String storedPassword = blank(password)
                ? existing.getPassword() : password;
        User updated = new User(existing.getUserId(), username.trim(),
                storedPassword, name.trim(), normalizedRole);
        for (int index = 0; index < users.size(); index++) {
            if (users.get(index).getUserId()
                    .equalsIgnoreCase(existing.getUserId())) {
                users.set(index, updated);
                break;
            }
        }
        List<String> profiles = readProfiles();
        if ("Instructor".equals(normalizedRole)) {
            upsertProfile(profiles, existing.getUserId(),
                    specialisation.trim());
        }
        writeStaffData(users, profiles);
        return true;
    }

    public boolean delete(String staffId) {
        return false;
    }

    public boolean delete(SessionContext session, String staffId) {
        requireAdministrator(session);
        if (blank(staffId)) {
            return false;
        }
        String restriction = deletionRestriction(session, staffId);
        if (restriction != null) {
            throw new IllegalStateException(restriction);
        }
        List<User> users = readUsers();
        boolean removed = users.removeIf(user -> isStaffRole(user.getRole())
                && user.getUserId().equalsIgnoreCase(staffId.trim()));
        if (!removed) {
            return false;
        }
        List<String> profiles = readProfiles();
        profiles.removeIf(row -> row.split(",", -1).length >= 2
                && row.split(",", -1)[0].trim()
                        .equalsIgnoreCase(staffId.trim()));
        writeStaffData(users, profiles);
        return true;
    }

    public String deletionRestriction(String staffId) {
        return "Authenticated Administrator context is required.";
    }

    public String deletionRestriction(SessionContext session, String staffId) {
        requireAdministrator(session);
        User staff = getStaff(session).stream()
                .filter(user -> user.getUserId().equalsIgnoreCase(
                        staffId == null ? "" : staffId.trim()))
                .findFirst().orElse(null);
        if (staff == null) {
            return "The selected staff record no longer exists.";
        }
        String role = normalizeRole(staff.getRole());
        if ("Instructor".equals(role)) {
            if (referencesId(CLASSES_FILE, 4, staffId)) {
                return "This instructor is referenced by class schedules. "
                        + "Cancel or reassign those schedules before deletion.";
            }
            if (referencesId(RATINGS_FILE, 1, staffId)) {
                return "This instructor has rating history and cannot be deleted.";
            }
            if (referencesId(ISSUES_FILE, 1, staffId)) {
                return "This instructor has facility issue history and cannot be deleted.";
            }
        } else if (hasUnresolvedAssignment(staffId)) {
            return "This Facilities Officer is assigned to unresolved issues. "
                    + "Reassign those issues before deletion.";
        }
        return null;
    }

    private boolean isAuthenticatedAdministrator(SessionContext session) {
        if (session == null || !session.hasRole("Administrator")
                || blank(session.getUserId())) {
            return false;
        }
        return readUsers().stream()
                .anyMatch(user -> "Administrator".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
    }

    private void requireAdministrator(SessionContext session) {
        if (!isAuthenticatedAdministrator(session)) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage staff accounts.");
        }
    }

    private boolean hasUnresolvedAssignment(String staffId) {
        List<String> rows = readRows(ISSUES_FILE, "facility issues");
        for (String line : rows) {
            String[] fields = line.split(",", -1);
            if (fields.length >= 13
                    && fields[10].trim().equalsIgnoreCase(staffId.trim())
                    && ("Open".equalsIgnoreCase(fields[9].trim())
                    || "In Progress".equalsIgnoreCase(fields[9].trim()))) {
                return true;
            }
        }
        return false;
    }

    private boolean referencesId(Path file, int column, String id) {
        for (String line : readRows(file, file.getFileName().toString())) {
            String[] fields = line.split(",", -1);
            if (fields.length > column
                    && fields[column].trim().equalsIgnoreCase(id.trim())) {
                return true;
            }
        }
        return false;
    }

    private List<User> readUsers() {
        List<String> rows = readRows(USERS_FILE, "user accounts");
        List<User> users = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            String[] fields = rows.get(index).split(",", -1);
            if (fields.length < 5) {
                throw new IllegalStateException(
                        "users.txt contains a malformed account on row "
                        + (index + 1) + ".");
            }
            users.add(new User(fields[0], fields[1], fields[2], fields[3],
                    fields[4]));
        }
        return users;
    }

    private List<String> readProfiles() {
        if (!Files.exists(PROFILES_FILE)) {
            return new ArrayList<>();
        }
        List<String> profiles = readRows(PROFILES_FILE, "instructor profiles");
        for (int index = 0; index < profiles.size(); index++) {
            if (profiles.get(index).split(",", -1).length < 2) {
                throw new IllegalStateException(
                        "instructor-profiles.txt contains a malformed row "
                        + (index + 1) + ".");
            }
        }
        return profiles;
    }

    private List<String> readRows(Path file, String displayName) {
        if (!Files.exists(file)) {
            throw new IllegalStateException(
                    "Could not read " + displayName + ": file is missing.");
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read " + displayName + ".", ex);
        }
    }

    private void writeStaffData(List<User> users, List<String> profiles) {
        List<String> userRows = new ArrayList<>();
        for (User user : users) {
            userRows.add(user.getUserId() + "," + user.getUsername() + ","
                    + user.getPassword() + "," + user.getName() + ","
                    + user.getRole());
        }
        String previousUsers = readText(USERS_FILE);
        boolean profilesExisted = Files.exists(PROFILES_FILE);
        String previousProfiles = profilesExisted ? readText(PROFILES_FILE) : "";
        try {
            AtomicFileWriter.replaceLines(USERS_FILE, userRows);
            AtomicFileWriter.replaceLines(PROFILES_FILE, profiles);
        } catch (IOException ex) {
            restore(USERS_FILE, previousUsers, ex);
            if (profilesExisted) {
                restore(PROFILES_FILE, previousProfiles, ex);
            } else {
                try {
                    Files.deleteIfExists(PROFILES_FILE);
                } catch (IOException rollback) {
                    ex.addSuppressed(rollback);
                }
            }
            throw new IllegalStateException(
                    "Could not save staff records and instructor profiles.", ex);
        }
    }

    private String readText(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not preserve existing staff data before writing.", ex);
        }
    }

    private void restore(Path path, String content, IOException cause) {
        try {
            AtomicFileWriter.replaceText(path, content);
        } catch (IOException rollback) {
            cause.addSuppressed(rollback);
        }
    }

    private void upsertProfile(List<String> profiles, String staffId,
            String specialisation) {
        boolean found = false;
        for (int index = 0; index < profiles.size(); index++) {
            String[] fields = profiles.get(index).split(",", -1);
            if (fields.length >= 2
                    && fields[0].trim().equalsIgnoreCase(staffId.trim())) {
                profiles.set(index, staffId.trim() + "," + specialisation);
                found = true;
                break;
            }
        }
        if (!found) {
            profiles.add(staffId.trim() + "," + specialisation);
        }
    }

    private void ensureUnique(List<User> users, String existingId,
            String username) {
        for (User user : users) {
            if (!user.getUserId().equalsIgnoreCase(
                    existingId == null ? "" : existingId.trim())
                    && user.getUsername().trim().equalsIgnoreCase(username.trim())) {
                throw new IllegalArgumentException("Username is already in use.");
            }
        }
    }

    private void validate(String name, String username, String password,
            String role, String specialisation) {
        if (blank(name) || blank(username) || blank(password)
                || containsDelimiter(name) || containsDelimiter(username)
                || containsDelimiter(password) || !isStaffRole(role)
                || ("Instructor".equals(role) && (blank(specialisation)
                || containsDelimiter(specialisation)))) {
            throw new IllegalArgumentException("Staff details are invalid.");
        }
    }

    private String normalizeRole(String role) {
        if ("Instructor".equalsIgnoreCase(role == null ? "" : role.trim())) {
            return "Instructor";
        }
        if ("Facilities Officer".equalsIgnoreCase(role == null
                ? "" : role.trim())
                || "FacilitiesOfficer".equalsIgnoreCase(role == null
                        ? "" : role.trim())) {
            return "Facilities Officer";
        }
        throw new IllegalArgumentException("Select Instructor or Facilities Officer.");
    }

    private boolean isStaffRole(String role) {
        return STAFF_ROLES.stream().anyMatch(value ->
                value.equalsIgnoreCase(role == null ? "" : role.trim()))
                || "FacilitiesOfficer".equalsIgnoreCase(
                        role == null ? "" : role.trim());
    }

    private boolean containsDelimiter(String value) {
        return value != null && (value.contains(",")
                || value.contains("\n") || value.contains("\r"));
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
