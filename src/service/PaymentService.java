package service;

import java.util.Scanner;
import java.util.ArrayList;
import java.io.BufferedReader;
import java.io.FileReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import filehandling.FileManager;

public class PaymentService {

    private static final String PAYMENTS_FILE = "data/payments.txt";

    public boolean addPayment(String studentId, String amount, String date) {
        if (studentId == null || studentId.trim().isEmpty()
                || amount == null || amount.trim().isEmpty()
                || date == null || date.trim().isEmpty()) {
            return false;
        }

        try {
            BigDecimal value = new BigDecimal(amount.trim());
            if (value.compareTo(BigDecimal.ZERO) <= 0) {
                return false;
            }
            if (value.scale() > 2 && value.stripTrailingZeros().scale() > 2) {
                return false;
            }
        } catch (NumberFormatException ex) {
            return false;
        }
        try {
            LocalDate.parse(date.trim());
        } catch (DateTimeParseException ex) {
            return false;
        }
        boolean studentExists = new FileManager().readUsers().stream()
                .anyMatch(user -> "Student".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(studentId.trim()));
        if (!studentExists) {
            return false;
        }

        return new FileManager().savePayment(
                studentId.trim() + "," + amount.trim() + "," + date.trim());
    }

    public ArrayList<String[]> readPayments() {
        ArrayList<String[]> payments = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new FileReader(PAYMENTS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length >= 3) {
                    payments.add(new String[]{
                        data[0].trim(), data[1].trim(), data[2].trim()
                    });
                }
            }
        } catch (Exception ex) {
            return payments;
        }

        return payments;
    }

    public boolean exportPaymentsCsv() {
        return exportPaymentsCsv("reports/payments_report.csv");
    }

    public boolean exportPaymentsCsv(String outputPath) {
        if (outputPath == null || outputPath.trim().isEmpty()) {
            return false;
        }

        ArrayList<String[]> payments = readPayments();
        if (payments.isEmpty()) {
            return false;
        }

        for (String[] payment : payments) {
            if (payment == null || payment.length < 3
                    || payment[0].trim().isEmpty()
                    || payment[1].trim().isEmpty()
                    || payment[2].trim().isEmpty()) {
                return false;
            }
        }

        return new FileManager().writePaymentsCsv(payments, outputPath.trim());
    }

    public boolean deletePayment(String studentId, String amount, String date) {
        if (studentId == null || amount == null || date == null
                || studentId.trim().isEmpty() || amount.trim().isEmpty()
                || date.trim().isEmpty()) {
            return false;
        }

        java.nio.file.Path source = java.nio.file.Paths.get(PAYMENTS_FILE);
        java.nio.file.Path temporary = null;
        try {
            java.util.List<String> lines = java.nio.file.Files.readAllLines(
                    source, java.nio.charset.StandardCharsets.UTF_8);
            boolean removed = false;
            java.util.List<String> remaining = new ArrayList<>();
            for (String line : lines) {
                String[] payment = line.split(",", -1);
                if (!removed && payment.length >= 3
                        && payment[0].trim().equals(studentId.trim())
                        && payment[1].trim().equals(amount.trim())
                        && payment[2].trim().equals(date.trim())) {
                    removed = true;
                } else {
                    remaining.add(line);
                }
            }

            if (!removed) {
                return false;
            }

            java.nio.file.Path parent = source.toAbsolutePath().getParent();
            temporary = java.nio.file.Files.createTempFile(
                    parent, "payments-", ".tmp");
            java.nio.file.Files.write(temporary, remaining,
                    java.nio.charset.StandardCharsets.UTF_8);
            try {
                java.nio.file.Files.move(temporary, source,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                java.nio.file.Files.move(temporary, source,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (Exception ex) {
            System.err.println("Error deleting payment record.");
            ex.printStackTrace();
            return false;
        } finally {
            if (temporary != null) {
                try {
                    java.nio.file.Files.deleteIfExists(temporary);
                } catch (java.io.IOException ex) {
                    System.err.println("Could not remove temporary payment file.");
                    ex.printStackTrace();
                }
            }
        }
    }

    public void addPayment() {

        Scanner scanner = new Scanner(System.in);

        System.out.println("\n===== ADD PAYMENT =====");

        System.out.print("Student ID: ");
        String studentId = scanner.nextLine();

        System.out.print("Amount: ");
        String amount = scanner.nextLine();
        
        System.out.print("Date: ");
        String date = scanner.nextLine();

        String record =
        studentId + "," +
        amount + "," +
        date;

        FileManager fileManager =
                new FileManager();

        if (fileManager.savePayment(record)) {
            System.out.println("\nPayment Added Successfully!");
        } else {
            System.out.println("\nPayment could not be saved.");
        }
    }

    public void viewPayments() {

        try {

            BufferedReader br =
                    new BufferedReader(
                    new FileReader("data/payments.txt"));

            String line;

            System.out.println(
                    "\n===== PAYMENT RECORDS ====="
            );

            while ((line = br.readLine()) != null) {

                System.out.println(line);
            }

            br.close();

        } catch (Exception e) {

            System.out.println(
                    "Error reading payments."
            );
        }
    }
}