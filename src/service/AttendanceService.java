package service;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Scanner;
import java.util.List;
import filehandling.FileManager;
import gui.ComboItem;



public class AttendanceService {

    public boolean recordAttendance(String studentId, String classId,
            String date, String status) {
        if (studentId == null || classId == null || date == null || status == null
                || studentId.trim().isEmpty() || classId.trim().isEmpty()
                || date.trim().isEmpty()
                || !("Present".equals(status) || "Absent".equals(status)
                || "Late".equals(status))) {
            return false;
        }

        DropdownService dropdownService = new DropdownService();
        String normalizedStudentId = studentId.trim();
        String normalizedClassId = classId.trim();
        if (!dropdownService.getClassDate(normalizedClassId)
                .equals(date.trim())) {
            return false;
        }
        List<ComboItem> eligibleStudents =
                dropdownService.getBookedStudentOptions(normalizedClassId);
        boolean eligible = eligibleStudents.stream().anyMatch(item
                -> item.getId().equalsIgnoreCase(normalizedStudentId));
        if (!eligible) {
            return false;
        }

        try {
            for (String line : Files.readAllLines(
                    Paths.get("data", "attendance.txt"),
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length == 3
                        && fields[0].trim().equalsIgnoreCase(normalizedStudentId)
                        && fields[1].trim().equals(date.trim())) {
                    return false;
                }
                if (fields.length >= 4
                        && fields[0].trim().equalsIgnoreCase(normalizedStudentId)
                        && fields[1].trim().equalsIgnoreCase(normalizedClassId)
                        && fields[2].trim().equals(date.trim())) {
                    return false;
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not read data/attendance.txt.", ex);
        }

        return new FileManager().saveAttendance(normalizedStudentId + ","
                + normalizedClassId + "," + date.trim() + "," + status);
    }

    public void recordAttendance() {

    Scanner scanner = new Scanner(System.in);

    System.out.println("\n===== RECORD ATTENDANCE =====");

    System.out.print("Student ID: ");
    String studentId = scanner.nextLine();

    System.out.print("Date: ");
    String date = scanner.nextLine();

    System.out.print("Status (Present/Absent): ");
    String status = scanner.nextLine();

    String record =
            studentId + "," +
            date + "," +
            status;

    FileManager fileManager =
            new FileManager();

    fileManager.saveAttendance(record);

    System.out.println(
            "\nAttendance Recorded Successfully!"
    );
}

    public void viewAttendance() {

    try {

        BufferedReader br =
                new BufferedReader(
                new FileReader("data/attendance.txt"));

        String line;

        System.out.println(
                "\n===== ATTENDANCE RECORDS ====="
        );

        while ((line = br.readLine()) != null) {

            String[] data = line.split(",", -1);

            if (data.length >= 4) {
                System.out.println("Student: " + data[0]
                        + " | Class: " + data[1]
                        + " | Date: " + data[2]
                        + " | Status: " + data[3]);
            } else if (data.length >= 3) {
                System.out.println("Student: " + data[0]
                        + " | Class: (legacy record)"
                        + " | Date: " + data[1]
                        + " | Status: " + data[2]);
            }
        }

        br.close();

    } catch (Exception e) {

        System.out.println(
                "Error reading attendance."
        );
    }
}
}