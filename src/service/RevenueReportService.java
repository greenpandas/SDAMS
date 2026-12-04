package service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.RevenueReport;
import model.SessionContext;

public final class RevenueReportService {

    private static final Path PAYMENTS = DataPaths.file("payments.txt");
    private static final Path CLASSES = DataPaths.file("classes.txt");
    private static final Path BOOKINGS = DataPaths.file("bookings.txt");

    public RevenueReport createReport(SessionContext session, String period,
            int month, int year) {
        requireManager(session);
        Period selected = Period.create(period, month, year);
        List<String[]> validPayments = new ArrayList<>();
        BigDecimal revenue = BigDecimal.ZERO;
        int malformed = 0;
        try {
            if (Files.exists(PAYMENTS)) {
                for (String line : Files.readAllLines(PAYMENTS,
                        StandardCharsets.UTF_8)) {
                    String[] fields = line.split(",", -1);
                    PaymentRow payment = parsePayment(fields);
                    if (payment == null) {
                        malformed++;
                    } else if (selected.contains(payment.date)) {
                        revenue = revenue.add(payment.amount);
                        validPayments.add(fields);
                    }
                }
            }
            int registrations = countRegistrations(selected);
            BigDecimal average = validPayments.isEmpty()
                    ? BigDecimal.ZERO
                    : revenue.divide(BigDecimal.valueOf(validPayments.size()),
                            2, java.math.RoundingMode.HALF_UP);
            return new RevenueReport(selected.label, validPayments.size(),
                    registrations, revenue.setScale(2,
                            java.math.RoundingMode.HALF_UP),
                    average, malformed);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Revenue report data could not be read.", ex);
        }
    }

    public Path exportCsv(SessionContext session, String period,
            int month, int year) {
        requireManager(session);
        Period selected = Period.create(period, month, year);
        List<String> rows = new ArrayList<>();
        rows.add("Payment ID,Student ID,Purpose,Class ID,Amount,Date,Method,Reference");
        try {
            if (Files.exists(PAYMENTS)) {
                for (String line : Files.readAllLines(PAYMENTS,
                        StandardCharsets.UTF_8)) {
                    String[] fields = line.split(",", -1);
                    PaymentRow payment = parsePayment(fields);
                    if (payment != null && selected.contains(payment.date)) {
                        rows.add(toCsv(fields));
                    }
                }
            }
            Path directory = DataPaths.dataDirectory().resolve("reports");
            Files.createDirectories(directory);
            Path output = directory.resolve(selected.fileName);
            AtomicFileWriter.replaceLines(output, rows);
            return output.toAbsolutePath();
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "The filtered revenue CSV could not be written.", ex);
        }
    }

    private int countRegistrations(Period period) throws IOException {
        Map<String, ClassPeriod> classesById = new HashMap<>();
        if (Files.exists(CLASSES)) {
            for (String line : Files.readAllLines(CLASSES,
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length < 7) {
                    continue;
                }
                try {
                    classesById.put(fields[0].trim().toUpperCase(
                            java.util.Locale.ROOT), new ClassPeriod(
                                    LocalDate.parse(fields[2].trim()),
                                    fields[6].trim()));
                } catch (DateTimeParseException ignored) {
                }
            }
        }

        int count = 0;
        if (Files.exists(BOOKINGS)) {
            for (String line : Files.readAllLines(BOOKINGS,
                    StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length < 3) {
                    continue;
                }
                ClassPeriod classPeriod = classesById.get(fields[1].trim()
                        .toUpperCase(java.util.Locale.ROOT));
                String bookingStatus = fields[2].trim();
                if (classPeriod != null
                        && ("Booked".equalsIgnoreCase(bookingStatus)
                        || "Completed".equalsIgnoreCase(bookingStatus))
                        && ("Scheduled".equalsIgnoreCase(classPeriod.status)
                        || "Completed".equalsIgnoreCase(classPeriod.status))
                        && period.contains(classPeriod.date)) {
                    // Count booked registrations, including completed classes; cancelled and rescheduled history is excluded.
                    count++;
                }
            }
        }
        return count;
    }

    private PaymentRow parsePayment(String[] fields) {
        if (fields.length != 8 || fields[0].trim().isEmpty()
                || fields[1].trim().isEmpty()) {
            return null;
        }
        try {
            BigDecimal amount = new BigDecimal(fields[4].trim());
            LocalDate date = LocalDate.parse(fields[5].trim());
            if (amount.compareTo(BigDecimal.ZERO) <= 0
                    || amount.stripTrailingZeros().scale() > 2) {
                return null;
            }
            return new PaymentRow(amount, date);
        } catch (NumberFormatException | DateTimeParseException ex) {
            return null;
        }
    }

    private String toCsv(String[] fields) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                row.append(',');
            }
            row.append('"').append(fields[i].replace("\"", "\"\""))
                    .append('"');
        }
        return row.toString();
    }

    private void requireManager(SessionContext session) {
        if (session == null || !session.hasRole("Manager")
                || session.getUserId().isEmpty()) {
            throw new IllegalArgumentException(
                    "You are not authorised to access Manager reports.");
        }
        boolean valid = new filehandling.FileManager().readUsers().stream()
                .anyMatch(user -> "Manager".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
        if (!valid) {
            throw new IllegalArgumentException(
                    "You are not authorised to access Manager reports.");
        }
    }

    private static final class PaymentRow {

        private final BigDecimal amount;
        private final LocalDate date;

        private PaymentRow(BigDecimal amount, LocalDate date) {
            this.amount = amount;
            this.date = date;
        }
    }

    private static final class ClassPeriod {

        private final LocalDate date;
        private final String status;

        private ClassPeriod(LocalDate date, String status) {
            this.date = date;
            this.status = status;
        }
    }

    private static final class Period {

        private final LocalDate start;
        private final LocalDate end;
        private final String label;
        private final String fileName;

        private Period(LocalDate start, LocalDate end, String label,
                String fileName) {
            this.start = start;
            this.end = end;
            this.label = label;
            this.fileName = fileName;
        }

        private boolean contains(LocalDate date) {
            return (start == null || !date.isBefore(start))
                    && (end == null || !date.isAfter(end));
        }

        private static Period create(String period, int month, int year) {
            if ("Monthly".equalsIgnoreCase(period)) {
                if (month < 1 || month > 12 || year < 1) {
                    throw new IllegalArgumentException(
                            "Select a valid report month and year.");
                }
                YearMonth selected = YearMonth.of(year, month);
                String token = String.format(java.util.Locale.ROOT,
                        "%04d_%02d", year, month);
                return new Period(selected.atDay(1),
                        selected.atEndOfMonth(), selected.toString(),
                        "payments_report_" + token + ".csv");
            }
            if ("Yearly".equalsIgnoreCase(period)) {
                if (year < 1) {
                    throw new IllegalArgumentException(
                            "Select a valid report year.");
                }
                return new Period(LocalDate.of(year, 1, 1),
                        LocalDate.of(year, 12, 31), String.valueOf(year),
                        "payments_report_" + year + ".csv");
            }
            if ("All Time".equalsIgnoreCase(period)) {
                return new Period(null, null, "All Time",
                        "payments_report_all_time.csv");
            }
            throw new IllegalArgumentException("Select a valid report period.");
        }
    }
}
