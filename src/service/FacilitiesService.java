package service;

import filehandling.FileManager;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import model.FacilityIssue;

public class FacilitiesService {

    private static final Path ISSUES_FILE = Paths.get("data", "issues.txt");
    private static final List<String> CATEGORIES = Arrays.asList(
            "Facility", "Equipment", "Safety", "Cleanliness", "Other");
    private static final List<String> PRIORITIES = Arrays.asList(
            "Low", "Medium", "High", "Urgent");

    public boolean addIssue(String issueId, String description) {
        return addIssue(issueId, description, "Other", "Medium",
                "Unknown", LocalDate.now(), "");
    }

    public boolean addIssue(String issueId, String description, String category,
            String priority, String reportedBy, LocalDate reportedDate,
            String relatedEquipmentId) {
        if (blank(issueId) || blank(description) || blank(category)
                || blank(priority) || blank(reportedBy) || reportedDate == null
                || reportedDate.isAfter(LocalDate.now())
                || containsDelimiter(issueId) || containsDelimiter(description)
                || containsDelimiter(category) || containsDelimiter(priority)
                || containsDelimiter(reportedBy)
                || containsDelimiter(relatedEquipmentId)
                || !CATEGORIES.contains(category.trim())
                || !PRIORITIES.contains(priority.trim())) {
            return false;
        }
        if (!blank(relatedEquipmentId)
                && new DropdownService().getEquipmentOptions().stream()
                        .noneMatch(item -> item.getId().equalsIgnoreCase(
                                relatedEquipmentId.trim()))) {
            return false;
        }
        try {
            for (String line : Files.readAllLines(ISSUES_FILE, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length > 0
                        && fields[0].trim().equalsIgnoreCase(issueId.trim())) {
                    return false;
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read facility issues.", ex);
        }
        IdGenerator.commitId("I", issueId.trim());
        return new FileManager().saveIssue(String.join(",", issueId.trim(),
                description.trim(), category.trim(), priority.trim(),
                reportedBy.trim(), reportedDate.toString(),
                relatedEquipmentId == null ? "" : relatedEquipmentId.trim(),
                FacilityIssue.OPEN, "", ""));
    }

    public boolean addEquipment(String equipmentId, String equipmentName) {
        if (blank(equipmentId) || blank(equipmentName)
                || containsDelimiter(equipmentId) || containsDelimiter(equipmentName)) {
            return false;
        }
        try (BufferedReader reader = new BufferedReader(
                new FileReader("data/equipment.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] data = line.split(",", -1);
                if (data.length > 0
                        && data[0].trim().equalsIgnoreCase(equipmentId.trim())) {
                    return false;
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read equipment.", ex);
        }
        IdGenerator.commitId("E", equipmentId.trim());
        return new FileManager().saveEquipment(equipmentId.trim()
                + "," + equipmentName.trim());
    }

    public List<FacilityIssue> getIssues(String status, String query) {
        return getIssues(status, null, null, query);
    }

    public List<FacilityIssue> getIssues(String status, String category,
            String priority, String query) {
        List<FacilityIssue> issues = new ArrayList<>();
        String filter = query == null ? "" : query.trim().toLowerCase();
        try {
            for (String line : Files.readAllLines(ISSUES_FILE, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length < 2) {
                    continue;
                }
                String issueCategory = fields.length >= 10
                        ? fields[2].trim() : "General";
                String issuePriority = fields.length >= 10
                        ? fields[3].trim() : "Medium";
                String reportedBy = fields.length >= 10
                        ? fields[4].trim() : "Legacy";
                String reportedDateText = fields.length >= 10
                        ? fields[5].trim() : "";
                String equipmentId = fields.length >= 10
                        ? fields[6].trim() : "";
                String issueStatus = fields.length >= 10
                        ? (fields[7].trim().isEmpty()
                            ? FacilityIssue.OPEN : fields[7].trim())
                        : fields.length > 2 && !fields[2].trim().isEmpty()
                            ? fields[2].trim() : FacilityIssue.OPEN;
                LocalDate resolvedDate = null;
                String resolvedDateText = fields.length >= 10
                        ? fields[8].trim()
                        : fields.length > 3 ? fields[3].trim() : "";
                if (!resolvedDateText.isEmpty()) {
                    try {
                        resolvedDate = LocalDate.parse(resolvedDateText);
                    } catch (DateTimeParseException ignored) {
                    }
                }
                LocalDate reportedDate = null;
                if (!reportedDateText.isEmpty()) {
                    try {
                        reportedDate = LocalDate.parse(reportedDateText);
                    } catch (DateTimeParseException ignored) {
                    }
                }
                String notes = fields.length >= 10 ? fields[9].trim()
                        : fields.length > 4 ? fields[4].trim() : "";
                FacilityIssue issue = new FacilityIssue(fields[0].trim(),
                        fields[1].trim(), issueCategory, issuePriority,
                        reportedBy, reportedDate, equipmentId, issueStatus,
                        resolvedDate, notes);
                if ((blank(status) || issueStatus.equalsIgnoreCase(status.trim()))
                        && (blank(category) || issueCategory.equalsIgnoreCase(
                                category.trim()))
                        && (blank(priority) || issuePriority.equalsIgnoreCase(
                                priority.trim()))
                        && (filter.isEmpty()
                        || issue.getIssueId().toLowerCase().contains(filter)
                        || issue.getDescription().toLowerCase().contains(filter)
                        || issueCategory.toLowerCase().contains(filter)
                        || issuePriority.toLowerCase().contains(filter)
                        || reportedBy.toLowerCase().contains(filter)
                        || reportedDateText.toLowerCase().contains(filter)
                        || equipmentId.toLowerCase().contains(filter)
                        || issueStatus.toLowerCase().contains(filter)
                        || resolvedDateText.toLowerCase().contains(filter)
                        || notes.toLowerCase().contains(filter))) {
                    issues.add(issue);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read facility issues.", ex);
        }
        return issues;
    }

    public boolean updateIssueStatus(String issueId, String status,
            String resolutionNotes, LocalDate resolvedDate) {
        if (blank(issueId) || !(FacilityIssue.OPEN.equals(status)
                || FacilityIssue.IN_PROGRESS.equals(status)
                || FacilityIssue.RESOLVED.equals(status))) {
            return false;
        }
        if (FacilityIssue.RESOLVED.equals(status)
                && (blank(resolutionNotes) || resolvedDate == null
                || resolvedDate.isAfter(LocalDate.now())
                || containsDelimiter(resolutionNotes))) {
            return false;
        }
        List<String> rows = new ArrayList<>();
        boolean found = false;
        try {
            for (String line : Files.readAllLines(ISSUES_FILE, StandardCharsets.UTF_8)) {
                String[] fields = line.split(",", -1);
                if (fields.length >= 2 && fields[0].trim()
                        .equalsIgnoreCase(issueId.trim())) {
                    String[] canonical = canonicalFields(fields);
                    String date = FacilityIssue.RESOLVED.equals(status)
                            ? resolvedDate.toString() : canonical[8];
                    String notes = FacilityIssue.RESOLVED.equals(status)
                            ? resolutionNotes.trim() : canonical[9];
                    canonical[7] = status;
                    canonical[8] = date;
                    canonical[9] = notes;
                    rows.add(String.join(",", canonical));
                    found = true;
                } else {
                    rows.add(line);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not update facility issue.", ex);
        }
        return found && writeIssues(rows);
    }

    private boolean writeIssues(List<String> rows) {
        Path temporary = Paths.get("data", "issues.txt.tmp");
        try {
            Files.write(temporary, rows, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, ISSUES_FILE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                Files.move(temporary, ISSUES_FILE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save facility issue.", ex);
        } finally {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
            }
        }
    }

    public void addEquipment() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Equipment ID: ");
        String equipmentId = scanner.nextLine();
        System.out.print("Equipment Name: ");
        String equipmentName = scanner.nextLine();
        System.out.println(addEquipment(equipmentId, equipmentName)
                ? "Equipment Added Successfully!" : "Could not add equipment.");
    }

    public void viewEquipment() {
        try (BufferedReader reader = new BufferedReader(
                new FileReader("data/equipment.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException ex) {
            System.out.println("Error reading equipment.");
        }
    }

    public void viewIssues() {
        for (FacilityIssue issue : getIssues(null, null)) {
            System.out.println(issue.getIssueId() + " | "
                    + issue.getDescription() + " | " + issue.getStatus());
        }
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean containsDelimiter(String value) {
        return value != null && (value.contains(",")
                || value.contains("\n") || value.contains("\r"));
    }

    private String[] canonicalFields(String[] fields) {
        if (fields.length >= 10) {
            return Arrays.copyOf(fields, 10);
        }
        return new String[]{fields[0].trim(), fields[1].trim(),
            "General", "Medium", "Legacy", "",
            "", fields.length > 2 && !fields[2].trim().isEmpty()
                    ? fields[2].trim() : FacilityIssue.OPEN,
            fields.length > 3 ? fields[3].trim() : "",
            fields.length > 4 ? fields[4].trim() : ""};
    }
}
