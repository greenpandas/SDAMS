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

    public void addAdministrator() {
        

        Scanner scanner = new Scanner(System.in);

        System.out.println("\n===== ADD ADMINISTRATOR =====");

        System.out.print("Admin ID: ");
        String adminId = scanner.nextLine();

        System.out.print("Name: ");
        String name = scanner.nextLine();

        System.out.print("Username: ");
        String username = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        FileManager fileManager = new FileManager();

        String record =
                adminId + "," +
                username + "," +
                password + "," +
                name + "," +
                "Administrator";

        fileManager.saveUser(record);

        System.out.println("\nAdministrator Added Successfully!");
    }

    public void viewAdministrators() {

    FileManager fileManager = new FileManager();

    ArrayList<User> users = fileManager.readUsers();

    System.out.println("\n===== ADMINISTRATOR LIST =====");

    for (User user : users) {

        if (user.getRole().equals("Administrator")) {

            System.out.println(
                    user.getUserId()
                    + " | "
                    + user.getName()
                    + " | "
                    + user.getUsername()
            );
        }
    }
}

    public void searchAdministrator() {

    Scanner scanner = new Scanner(System.in);

    System.out.print("\nEnter Admin ID: ");

    String searchId = scanner.nextLine();

    FileManager fileManager = new FileManager();

    ArrayList<User> users = fileManager.readUsers();

    boolean found = false;

    for (User user : users) {

        if (user.getRole().equals("Administrator")
                && user.getUserId().equals(searchId)) {

            System.out.println("\nAdministrator Found:");
            System.out.println(
                    user.getUserId()
                    + " | "
                    + user.getName()
                    + " | "
                    + user.getUsername()
            );

            found = true;
        }
    }

    if (!found) {

        System.out.println("Administrator not found.");
    }
}

    public void updateAdministrator() {

    Scanner scanner = new Scanner(System.in);

    System.out.print("\nEnter Admin ID to update: ");
    String adminId = scanner.nextLine();

    FileManager fileManager = new FileManager();

    ArrayList<User> users = fileManager.readUsers();

    boolean found = false;

    for (User user : users) {

        if (user.getRole().equals("Administrator")
                && user.getUserId().equals(adminId)) {

            System.out.print("New Name: ");
            String newName = scanner.nextLine();

            System.out.print("New Username: ");
            String newUsername = scanner.nextLine();

            System.out.print("New Password: ");
            String newPassword = scanner.nextLine();

            user.setName(newName);
            user.setUsername(newUsername);
            user.setPassword(newPassword);

            found = true;

            break;
        }
    }

    if (found) {

        fileManager.overwriteUsers(users);

        System.out.println(
                "Administrator updated successfully."
        );

    } else {

        System.out.println(
                "Administrator not found."
        );
    }
}

    public void deleteAdministrator() {

    Scanner scanner = new Scanner(System.in);

    System.out.print("\nEnter Admin ID to delete: ");

    String adminId = scanner.nextLine();

    FileManager fileManager = new FileManager();

    ArrayList<User> users =
            fileManager.readUsers();

    boolean removed = false;

    for (int i = 0; i < users.size(); i++) {

        User user = users.get(i);

        if (user.getRole().equals("Administrator")
                && user.getUserId().equals(adminId)) {

            users.remove(i);

            removed = true;

            break;
        }
    }

    if (removed) {

        fileManager.overwriteUsers(users);

        System.out.println(
                "Administrator deleted successfully."
        );

    } else {

        System.out.println(
                "Administrator not found."
        );
    }
}

    public void manageAdministrators() {

    Scanner scanner = new Scanner(System.in);

    boolean running = true;

    while (running) {

        System.out.println("\n===== ADMINISTRATOR MANAGEMENT =====");

        System.out.println("1. Add Administrator");
        System.out.println("2. View Administrators");
        System.out.println("3. Search Administrator");
        System.out.println("4. Update Administrator");
        System.out.println("5. Delete Administrator");
        System.out.println("6. Back");

        System.out.print("\nEnter choice: ");

        int choice = scanner.nextInt();
        scanner.nextLine();

        switch (choice) {

            case 1:
                addAdministrator();
                break;

            case 2:
                viewAdministrators();
                break;

            case 3:
                searchAdministrator();
                break;

            case 4:
                updateAdministrator();
                break;

            case 5:
                deleteAdministrator();
                break;

            case 6:
                running = false;
                break;

            default:
                System.out.println("Invalid choice.");
        }
    }
}

    public void viewStaff() {

    FileManager fileManager = new FileManager();

    ArrayList<User> users = fileManager.readUsers();

    System.out.println("\n===== STAFF LIST =====");

    for(User user : users) {

        System.out.println(
                user.getUserId()
                + " | "
                + user.getName()
                + " | "
                + user.getRole()
        );
    }
}

    public void generateStaffReport() {

    FileManager fileManager = new FileManager();

    ArrayList<User> users = fileManager.readUsers();

    int managerCount = 0;
    int adminCount = 0;
    int instructorCount = 0;
    int studentCount = 0;

    for(User user : users) {

        switch(user.getRole()) {

            case "Manager":
                managerCount++;
                break;

            case "Administrator":
                adminCount++;
                break;

            case "Instructor":
                instructorCount++;
                break;

            case "Student":
                studentCount++;
                break;
        }
    }

    System.out.println("\n===== STAFF REPORT =====");

    System.out.println("Managers: " + managerCount);
    System.out.println("Administrators: " + adminCount);
    System.out.println("Instructors: " + instructorCount);
    System.out.println("Students: " + studentCount);

    System.out.println(
            "\nTotal Users: "
            + users.size()
    );
}

    public void generateRevenueReport() {

    try {

        BufferedReader br =
                new BufferedReader(
                new FileReader("data/payments.txt"));

        String line;

        double totalRevenue = 0;

        int paymentCount = 0;

        while ((line = br.readLine()) != null) {

            String[] data = line.split(",");

            totalRevenue +=
                    Double.parseDouble(data[1]);

            paymentCount++;
        }

        br.close();

        double average = 0;

        if(paymentCount > 0) {

            average =
                    totalRevenue / paymentCount;
        }

        System.out.println(
                "\n===== REVENUE REPORT ====="
        );

        System.out.println(
                "Total Revenue: RM "
                + totalRevenue
        );

        System.out.println(
                "Payments Recorded: "
                + paymentCount
        );

        System.out.println(
                "Average Payment: RM "
                + average
        );

    } catch (Exception e) {

        System.out.println(
                "Error generating revenue report."
        );
    }
}
}