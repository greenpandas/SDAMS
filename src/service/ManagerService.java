package service;

import java.util.Scanner;
import filehandling.FileManager;
import model.User;
import model.SessionContext;
import java.util.ArrayList;
import java.io.BufferedReader;
import java.io.FileReader;

public class ManagerService {
    public boolean addAdministrator(
        String adminId,
        String name,
        String username,
        String password) {
    return false;
}

    public boolean addAdministrator(SessionContext session, String adminId,
        String name, String username, String password) {
    if (!isAuthenticatedManager(session)) {
        return false;
    }
    if (adminId == null || name == null || username == null || password == null
            || adminId.trim().isEmpty() || name.trim().isEmpty()
            || username.trim().isEmpty() || password.isEmpty()
            || hasRecordDelimiter(adminId) || hasRecordDelimiter(name)
            || hasRecordDelimiter(username) || hasRecordDelimiter(password)) {
        return false;
    }
    ArrayList<User> users = new FileManager().readUsers();
    for (User user : users) {
        if (user.getUserId().equalsIgnoreCase(adminId.trim())
                || user.getUsername().equalsIgnoreCase(username.trim())) {
            return false;
        }
    }

    String record =
            adminId.trim() + "," +
            username.trim() + "," +
            password + "," +
            name.trim() + "," +
            "Administrator";

    IdGenerator.commitId("ADM", adminId.trim());
    return new FileManager().saveUser(record);
    
}
    
    public boolean updateAdministrator(
        String adminId,
        String name,
        String username,
        String password) {
    return false;
}

    public boolean updateAdministrator(SessionContext session, String adminId,
        String name, String username, String password) {
    if (!isAuthenticatedManager(session)) {
        return false;
    }
    if (adminId == null || name == null || username == null || password == null
            || adminId.trim().isEmpty() || name.trim().isEmpty()
            || username.trim().isEmpty() || hasRecordDelimiter(adminId)
            || hasRecordDelimiter(name) || hasRecordDelimiter(username)
            || hasRecordDelimiter(password)) {
        return false;
    }

    ArrayList<User> users =
            new FileManager().readUsers();
    boolean found = false;

    for(User user : users) {
        if (!user.getUserId().equalsIgnoreCase(adminId.trim())
                && user.getUsername().equalsIgnoreCase(username.trim())) {
            return false;
        }

        if("Administrator".equalsIgnoreCase(user.getRole())

                &&

                user.getUserId()
                .equalsIgnoreCase(adminId.trim())) {

            user.setName(name.trim());
            user.setUsername(username.trim());
            if (!password.isEmpty()) {
                user.setPassword(password);
            }
            found = true;
        }
    }

    return found && new FileManager().overwriteUsers(users);
}
    public boolean deleteAdministrator(
        String adminId) {
    return false;
}

    public boolean deleteAdministrator(SessionContext session, String adminId) {
    if (!isAuthenticatedManager(session)) {
        return false;
    }

    FileManager fileManager =
            new FileManager();

    ArrayList<User> users =
            fileManager.readUsers();

    boolean removed = users.removeIf(user ->

            "Administrator".equalsIgnoreCase(user.getRole())

            &&

            user.getUserId()
                    .equals(adminId)

    );

    return removed && fileManager.overwriteUsers(users);
}

    private boolean hasRecordDelimiter(String value) {
        return value.contains(",") || value.contains("\n")
                || value.contains("\r");
    }

    private boolean isAuthenticatedManager(SessionContext session) {
        if (session == null || !session.hasRole("Manager")
                || session.getUserId().trim().isEmpty()) {
            return false;
        }
        return new FileManager().readUsers().stream()
                .anyMatch(user -> "Manager".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
    }

    @Deprecated
    public void addAdministrator() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void viewAdministrators() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void searchAdministrator() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void updateAdministrator() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void deleteAdministrator() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void manageAdministrators() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void viewStaff() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void generateStaffReport() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void generateRevenueReport() {
        throw legacyConsoleDisabled();
    }

    private UnsupportedOperationException legacyConsoleDisabled() {
        return new UnsupportedOperationException(
                "The legacy console workflow is disabled. "
                + "Start SDAMS with gui.LoginForm.");
    }
}