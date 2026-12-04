package service;

import filehandling.FileManager;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import model.Payment;
import model.SessionContext;
import model.User;

public class PaymentService {

    private static final Path PAYMENTS_FILE = Paths.get("data", "payments.txt");
    private static final String[] PURPOSES = {
        "Membership", "Class Fee", "Equipment Fee", "Other"
    };
    private static final String[] METHODS = {
        "Cash", "Card", "Bank Transfer", "E-Wallet"
    };
    private static final Object PAYMENT_LOCK = new Object();

    public boolean addStudentPayment(SessionContext session, String purpose,
            String classId, String amount, String date, String method,
            String reference) {
        if (!isAuthenticatedStudent(session)) {
            return false;
        }
        String normalizedPurpose = matchingOption(purpose, PURPOSES);
        String normalizedMethod = matchingOption(method, METHODS);
        String normalizedClassId = emptyToBlank(classId);
        String normalizedReference = emptyToBlank(reference);
        BigDecimal value = parseAmount(amount);
        LocalDate paymentDate = parseDate(date);
        if (normalizedPurpose == null || normalizedMethod == null
                || value == null || paymentDate == null
                || containsDelimiter(normalizedClassId)
                || containsDelimiter(normalizedReference)
                || (!normalizedClassId.isEmpty()
                && !classExists(normalizedClassId))
                || ("Class Fee".equals(normalizedPurpose)
                && normalizedClassId.isEmpty())) {
            return false;
        }

        return writeNewPayment(session.getUserId(), normalizedPurpose,
                normalizedClassId, value, paymentDate, normalizedMethod,
                normalizedReference);
    }

    public boolean addAdminPayment(SessionContext session, String studentId,
            String amount, String date) {
        if (!isAuthenticatedManagerOrAdmin(session)
                || studentId == null || studentId.trim().isEmpty()) {
            return false;
        }
        boolean studentExists = new FileManager().readUsers().stream()
                .anyMatch(user -> "Student".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(studentId.trim()));
        BigDecimal value = parseAmount(amount);
        LocalDate paymentDate = parseDate(date);
        return studentExists && value != null && paymentDate != null
                && writeNewPayment(studentId.trim(), "Other", "", value,
                        paymentDate, "Cash", "");
    }

    @Deprecated
    public boolean addPayment(String studentId, String amount, String date) {
        return false;
    }

    public List<Payment> getAdminPayments(SessionContext session) {
        requireManagerOrAdministrator(session);
        return readPaymentRecords();
    }

    public List<Payment> getStudentPayments(SessionContext session) {
        if (!isAuthenticatedStudent(session)) {
            throw new IllegalArgumentException(
                    "You are not authorised to view these payment records.");
        }
        List<Payment> payments = new ArrayList<>();
        for (Payment payment : readPaymentRecords()) {
            if (payment.getStudentId().equalsIgnoreCase(session.getUserId())) {
                payments.add(payment);
            }
        }
        return payments;
    }

    @Deprecated
    public ArrayList<String[]> readPayments() {
        return new ArrayList<>();
    }

    List<Payment> readPaymentRecords() {
        List<Payment> payments = new ArrayList<>();
        if (!Files.exists(PAYMENTS_FILE)) {
            return payments;
        }
        try {
            for (String line : Files.readAllLines(PAYMENTS_FILE,
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                Payment payment = parsePayment(fields);
                if (payment != null) {
                    payments.add(payment);
                }
            }
            return payments;
        } catch (IOException ex) {
            throw new IllegalStateException("Payment records could not be read.", ex);
        }
    }

    public boolean deletePayment(SessionContext session, String paymentId) {
        if (!isAuthenticatedManagerOrAdmin(session) || paymentId == null
                || paymentId.trim().isEmpty()) {
            return false;
        }
        synchronized (PAYMENT_LOCK) {
            try {
                List<String> rows = Files.readAllLines(PAYMENTS_FILE,
                        StandardCharsets.UTF_8);
                List<String> remaining = new ArrayList<>();
                boolean removed = false;
                for (String line : rows) {
                    Payment payment = parsePayment(line.split(",", -1));
                    if (!removed && payment != null
                            && payment.getPaymentId().equalsIgnoreCase(
                                    paymentId.trim())) {
                        removed = true;
                    } else {
                        remaining.add(line);
                    }
                }
                if (!removed) {
                    return false;
                }
                AtomicFileWriter.replaceLines(PAYMENTS_FILE, remaining);
                return true;
            } catch (IOException ex) {
                return false;
            }
        }
    }

    @Deprecated
    public boolean deletePayment(String studentId, String amount, String date) {
        return false;
    }

    @Deprecated
    public boolean exportPaymentsCsv() {
        return false;
    }

    @Deprecated
    public boolean exportPaymentsCsv(String outputPath) {
        return false;
    }

    private boolean writeNewPayment(String studentId, String purpose,
            String classId, BigDecimal amount, LocalDate date, String method,
            String reference) {
        synchronized (PAYMENT_LOCK) {
            String paymentId;
            try {
                paymentId = IdGenerator.nextId("PAY");
            IdGenerator.commitId("PAY", paymentId);
                List<String> rows = Files.readAllLines(PAYMENTS_FILE,
                        StandardCharsets.UTF_8);
                rows.add(String.join(",", paymentId, studentId, purpose,
                        classId, amount.setScale(2).toPlainString(),
                        date.toString(), method, reference));
                AtomicFileWriter.replaceLines(PAYMENTS_FILE, rows);
                return true;
            } catch (IOException | RuntimeException ex) {
                java.util.logging.Logger.getLogger(PaymentService.class.getName())
                        .log(java.util.logging.Level.SEVERE,
                                "Could not save payment record.", ex);
                return false;
            }
        }
    }

    private boolean isAuthenticatedStudent(SessionContext session) {
        if (session == null || !session.hasRole("Student")
                || session.getUserId().isEmpty()) {
            return false;
        }
        return new FileManager().readUsers().stream()
                .anyMatch(user -> "Student".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
    }

    private boolean isAuthenticatedManagerOrAdmin(SessionContext session) {
        if (session == null
                || !(session.hasRole("Manager")
                || session.hasRole("Administrator"))
                || session.getUserId().isEmpty()) {
            return false;
        }
        return new FileManager().readUsers().stream()
                .anyMatch(user -> user.getRole().equalsIgnoreCase(session.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
    }

    private void requireManagerOrAdministrator(SessionContext session) {
        if (!isAuthenticatedManagerOrAdmin(session)) {
            throw new IllegalArgumentException(
                    "You are not authorised to access payment records.");
        }
    }

    private boolean classExists(String classId) {
        try {
            for (String line : Files.readAllLines(Paths.get("data", "classes.txt"),
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length >= 4
                        && fields[0].trim().equalsIgnoreCase(classId)) {
                    return true;
                }
            }
            return false;
        } catch (IOException ex) {
            return false;
        }
    }

    private Payment parsePayment(String[] fields) {
        try {
            if (fields.length == 8) {
                BigDecimal amount = parseAmount(fields[4]);
                LocalDate date = parseDate(fields[5]);
                if (amount == null || date == null || fields[0].trim().isEmpty()
                        || fields[1].trim().isEmpty()) {
                    return null;
                }
                return new Payment(fields[0].trim(), fields[1].trim(),
                        fields[2].trim(), fields[3].trim(), amount, date,
                        fields[6].trim(), fields[7].trim());
            }
            if (fields.length == 3) {
                BigDecimal amount = parseAmount(fields[1]);
                LocalDate date = parseDate(fields[2]);
                if (amount != null && date != null
                        && !fields[0].trim().isEmpty()) {
                    return new Payment("", fields[0].trim(), "Other", "",
                            amount, date, "Cash", "Legacy payment");
                }
            }
            return null;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private BigDecimal parseAmount(String amount) {
        if (amount == null || amount.trim().isEmpty()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(amount.trim());
            return value.compareTo(BigDecimal.ZERO) > 0
                    && value.stripTrailingZeros().scale() <= 2 ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDate parseDate(String date) {
        try {
            return date == null || date.trim().isEmpty()
                    ? null : LocalDate.parse(date.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private String matchingOption(String value, String[] choices) {
        if (value == null) {
            return null;
        }
        for (String choice : choices) {
            if (choice.equalsIgnoreCase(value.trim())) {
                return choice;
            }
        }
        return null;
    }

    private String emptyToBlank(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean containsDelimiter(String value) {
        return value.contains(",") || value.contains("\n")
                || value.contains("\r");
    }

    @Deprecated
    public void addPayment() {
        System.out.println("Unauthenticated console payment entry is disabled.");
    }

    @Deprecated
    public void viewPayments() {
        System.out.println("Unauthenticated console payment viewing is disabled.");
    }
}
