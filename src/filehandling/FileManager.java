package filehandling;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.io.PrintWriter;

import model.User;
import service.DataPaths;

public class FileManager {

    public ArrayList<User> readUsers() {
        ArrayList<User> users = new ArrayList<>();
        Path usersFile = DataPaths.file("users.txt");
        try {
            List<String> rows = Files.readAllLines(usersFile,
                    StandardCharsets.UTF_8);
            for (int index = 0; index < rows.size(); index++) {
                String[] data = rows.get(index).split(",", -1);
                if (data.length != 5) {
                    throw new IllegalStateException(
                            "users.txt contains a malformed account on row "
                            + (index + 1) + ".");
                }
                users.add(new User(data[0], data[1], data[2], data[3], data[4]));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read users.txt.", ex);
        }
        return users;
    }
    public boolean saveUser(String record) {
        return appendRecord("users.txt", record, "user");
    }
    


    public boolean overwriteUsers(ArrayList<User> users) {
        if (users == null) {
            return false;
        }
        ArrayList<String> records = new ArrayList<>();
        for (User user : users) {
            records.add(user.getUserId() + "," + user.getUsername() + ","
                    + user.getPassword() + "," + user.getName() + ","
                    + user.getRole());
        }
        try {
            service.AtomicFileWriter.replaceLines(
                    DataPaths.file("users.txt"), records);
            return true;
        } catch (Exception ex) {
            System.err.println("Error updating users file.");
            ex.printStackTrace();
            return false;
        }
    }
    public boolean saveClass(String record) {
        return appendRecord("classes.txt", record, "class");
    }

    public boolean saveAttendance(String record) {
        return appendRecord("attendance.txt", record, "attendance");
    }

    public boolean saveEquipment(String record) {
        return appendRecord("equipment.txt", record, "equipment");
    }

    public boolean saveBooking(String record) {
        return appendRecord("bookings.txt", record, "booking");
    }
    public boolean updateBookingStatus(String studentId, String classId,
            String status) {
        if (studentId == null || studentId.trim().isEmpty()
                || classId == null || classId.trim().isEmpty()
                || status == null || status.trim().isEmpty()) {
            return false;
        }

        Path source = DataPaths.file("bookings.txt");
        ArrayList<String> updatedLines = new ArrayList<>();
        boolean updated = false;

        try (BufferedReader reader = new BufferedReader(
                new java.io.FileReader(source.toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 3
                        && data[0].trim().equalsIgnoreCase(studentId.trim())
                        && data[1].trim().equalsIgnoreCase(classId.trim())
                        && "Booked".equalsIgnoreCase(data[2].trim())) {
                    updatedLines.add(studentId.trim() + "," + classId.trim()
                            + "," + status.trim());
                    updated = true;
                } else {
                    updatedLines.add(line);
                }
            }
        } catch (Exception ex) {
            return false;
        }

        if (!updated) {
            return false;
        }

        try {
            service.AtomicFileWriter.replaceLines(
                    source, updatedLines);
            return true;
        } catch (Exception ex) {
            System.err.println("Error updating booking file.");
            ex.printStackTrace();
            return false;
        }
    }
    public boolean writePaymentsCsv(ArrayList<String[]> payments,
            String outputPath) {
        if (payments == null || outputPath == null
                || outputPath.trim().isEmpty()) {
            return false;
        }

        java.io.File outputFile = new java.io.File(outputPath);
        java.io.File parent = outputFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false;
        }

        try (PrintWriter writer = new PrintWriter(
                new java.io.OutputStreamWriter(
                        new java.io.FileOutputStream(outputFile),
                        java.nio.charset.StandardCharsets.UTF_8))) {
            writer.println("Payment ID,Student ID,Purpose,Class ID,Amount,Date,Method,Reference");
            for (String[] payment : payments) {
                if (payment == null || payment.length < 8) {
                    return false;
                }
                for (int column = 0; column < payment.length; column++) {
                    if (column > 0) {
                        writer.print(",");
                    }
                    writer.print(payment[column].replace(",", " "));
                }
                writer.println();
            }
            return !writer.checkError();
        } catch (Exception ex) {
            return false;
        }
    }
    public boolean saveRating(String record) {
        return appendRecord("ratings.txt", record, "rating");
    }
    public boolean saveIssue(String record) {
        return appendRecord("issues.txt", record, "issue");
    }

    public boolean savePayment(String record) {
        return appendRecord("payments.txt", record, "payment");
    }

    private boolean appendRecord(String fileName, String record, String kind) {
        if (record == null || record.contains("\n") || record.contains("\r")) {
            return false;
        }
        try {
            service.AtomicFileWriter.appendLine(
                    DataPaths.file(fileName), record);
            return true;
        } catch (java.io.IOException ex) {
            System.err.println("Error saving " + kind + " record.");
            ex.printStackTrace();
            return false;
        }
    }
}
