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
import model.SessionContext;
import model.User;

public class FacilitiesService {

    private static final Path ISSUES_FILE = Paths.get("data", "issues.txt");
    private static final List<String> CATEGORIES = Arrays.asList(
            "Equipment", "Safety", "Cleaning", "Electrical", "Plumbing",
            "Structural", "Other");
    private static final List<String> PRIORITIES = Arrays.asList(
            "Low", "Medium", "High", "Critical");

    public boolean addIssue(String issueId, String description) {
        throw sessionRequired();
    }

    public boolean addIssue(String issueId, String description, String category,
            String priority, String reportedBy, LocalDate reportedDate,
            String relatedEquipmentId) {
        throw sessionRequired();
    }

    public boolean addIssue(String issueId, String reporterId, String reportedBy,
            String category, String description, String relatedEquipmentId,
            String location, String priority, LocalDate reportedDate,
            String status, String assignedTo, String resolutionNotes,
            LocalDate resolvedDate) {
        throw sessionRequired();
    }

    public boolean addIssue(SessionContext session, String issueId,
            String reporterId, String reportedBy, String category,
            String description, String relatedEquipmentId, String location,
            String priority, LocalDate reportedDate, String status,
            String assignedTo, String resolutionNotes, LocalDate resolvedDate) {
        requireFacilitiesOfficer(session);
        return addIssueInternal(issueId, reporterId, reportedBy, category,
                description, relatedEquipmentId, location, priority,
                reportedDate, status, assignedTo, resolutionNotes, resolvedDate);
    }

    private boolean addIssueInternal(String issueId, String reporterId,
            String reportedBy, String category, String description,
            String relatedEquipmentId, String location, String priority,
            LocalDate reportedDate, String status, String assignedTo,
            String resolutionNotes, LocalDate resolvedDate) {
        if (blank(issueId) || blank(description) || blank(category)
                || blank(priority) || blank(reportedBy) || blank(status)
                || reportedDate == null || reportedDate.isAfter(LocalDate.now())
                || containsDelimiter(issueId) || containsDelimiter(reporterId)
                || containsDelimiter(description) || containsDelimiter(category)
                || containsDelimiter(priority) || containsDelimiter(reportedBy)
                || containsDelimiter(relatedEquipmentId) || containsDelimiter(location)
                || containsDelimiter(status) || containsDelimiter(assignedTo)
                || containsDelimiter(resolutionNotes)
                || !CATEGORIES.contains(category.trim())
                || !PRIORITIES.contains(priority.trim())
                || !isValidStatus(status)
                || !validateResolution(status, reportedDate, resolutionNotes,
                        resolvedDate)) {
            return false;
        }
        if (!blank(relatedEquipmentId)
                && new DropdownService().getEquipmentOptions().stream()
                        .noneMatch(item -> item.getId().equalsIgnoreCase(
                                relatedEquipmentId.trim()))) {
            return false;
        }
        if (!isFacilitiesOfficer(assignedTo)) {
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
        FacilityIssue issue = new FacilityIssue(issueId.trim(),
                normalize(reporterId), reportedBy.trim(), category.trim(),
                description.trim(), normalize(relatedEquipmentId),
                normalizeLocation(location), priority.trim(), reportedDate,
                status.trim(), normalize(assignedTo), normalize(resolutionNotes),
                resolvedDate);
        return new FileManager().saveIssue(toRecord(issue));
    }

    public List<FacilityIssue> getInstructorIssues(
            SessionContext session, String query) {
        requireInstructor(session);
        String instructorId = session.getUserId();
        return readIssues(null, null, null, query).stream()
                .filter(issue -> instructorId.equalsIgnoreCase(issue.getReporterId()))
                .collect(java.util.stream.Collectors.toList());
    }

    public boolean createInstructorIssue(SessionContext session, String category,
            String description, String equipmentId, String location,
            String priority) {
        requireInstructor(session);
        return createInstructorIssue(session, IdGenerator.nextId("I"), category,
                description, equipmentId, location, priority);
    }

    public boolean createInstructorIssue(SessionContext session, String issueId,
            String category, String description, String equipmentId,
            String location, String priority) {
        requireInstructor(session);
        if (blank(category) || blank(description) || blank(priority)) {
            return false;
        }
        return addIssueInternal(issueId, session.getUserId(), session.getFullName(),
                category, description, equipmentId, location, priority,
                LocalDate.now(), FacilityIssue.OPEN, "", "", null);
    }

    public boolean updateInstructorIssue(SessionContext session,
            String issueId, String category, String description,
            String equipmentId, String location, String priority) {
        requireInstructor(session);
        FacilityIssue existing = getInstructorIssues(session, "").stream()
                .filter(issue -> issue.getIssueId().equalsIgnoreCase(
                        issueId == null ? "" : issueId.trim()))
                .findFirst().orElse(null);
        if (existing == null || !FacilityIssue.OPEN.equals(existing.getStatus())
                || !blank(existing.getAssignedTo())) {
            return false;
        }
        FacilityIssue updated = new FacilityIssue(existing.getIssueId(),
                existing.getReporterId(), existing.getReportedBy(), category,
                description, equipmentId, location, priority,
                existing.getReportedDate(), existing.getStatus(),
                existing.getAssignedTo(), existing.getResolutionNotes(),
                existing.getResolvedDate());
        return updateIssueInternal(updated);
    }

    public boolean withdrawInstructorIssue(SessionContext session, String issueId) {
        requireInstructor(session);
        FacilityIssue existing = getInstructorIssues(session, "").stream()
                .filter(issue -> issue.getIssueId().equalsIgnoreCase(
                        issueId == null ? "" : issueId.trim()))
                .findFirst().orElse(null);
        return existing != null
                && FacilityIssue.OPEN.equals(existing.getStatus())
                && blank(existing.getAssignedTo())
                && deleteIssueInternal(existing.getIssueId());
    }

    public boolean addEquipment(String equipmentId, String equipmentName) {
        throw sessionRequired();
    }

    public boolean addEquipment(SessionContext session, String equipmentId,
            String equipmentName) {
        requireFacilitiesOfficer(session);
        if (blank(equipmentId) || blank(equipmentName)) {
            return false;
        }
        try {
            new EquipmentService().addWithId(session, equipmentId,
                    equipmentName, "Other", 0, "Good", "Not specified", 0, true);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public List<FacilityIssue> getIssues(String status, String query) {
        throw sessionRequired();
    }

    public List<FacilityIssue> getIssues(String status, String category,
            String priority, String query) {
        throw sessionRequired();
    }

    public List<FacilityIssue> getIssues(SessionContext session, String status,
            String category, String priority, String query) {
        requireFacilitiesOfficer(session);
        return readIssues(status, category, priority, query);
    }

    private List<FacilityIssue> readIssues(String status, String category,
            String priority, String query) {
        List<FacilityIssue> issues = new ArrayList<>();
        String filter = query == null ? "" : query.trim().toLowerCase();
        try {
            for (String line : Files.readAllLines(ISSUES_FILE, StandardCharsets.UTF_8)) {
                FacilityIssue issue = parseIssue(line);
                if (issue == null) {
                    continue;
                }
                if ((blank(status) || issue.getStatus().equalsIgnoreCase(status.trim()))
                        && (blank(category) || issue.getCategory().equalsIgnoreCase(
                                category.trim()))
                        && (blank(priority) || issue.getPriority().equalsIgnoreCase(
                                priority.trim()))
                        && (filter.isEmpty()
                        || issue.getIssueId().toLowerCase().contains(filter)
                        || issue.getDescription().toLowerCase().contains(filter)
                        || issue.getReporterId().toLowerCase().contains(filter)
                        || issue.getReportedBy().toLowerCase().contains(filter)
                        || issue.getCategory().toLowerCase().contains(filter)
                        || issue.getPriority().toLowerCase().contains(filter)
                        || issue.getLocation().toLowerCase().contains(filter)
                        || issue.getAssignedTo().toLowerCase().contains(filter)
                        || issue.getStatus().toLowerCase().contains(filter)
                        || issue.getRelatedEquipmentId().toLowerCase().contains(filter)
                        || issue.getResolutionNotes().toLowerCase().contains(filter))) {
                    issues.add(issue);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read facility issues.", ex);
        }
        return issues;
    }

    public boolean updateIssue(FacilityIssue updated) {
        throw sessionRequired();
    }

    public boolean updateIssue(SessionContext session, FacilityIssue updated) {
        requireFacilitiesOfficer(session);
        return updateIssueInternal(updated);
    }

    private boolean updateIssueInternal(FacilityIssue updated) {
        if (updated == null || blank(updated.getIssueId())
                || blank(updated.getDescription())
                || !CATEGORIES.contains(updated.getCategory())
                || !PRIORITIES.contains(updated.getPriority())
                || !isValidStatus(updated.getStatus())
                || containsDelimiter(updated.getDescription())
                || containsDelimiter(updated.getLocation())
                || containsDelimiter(updated.getAssignedTo())
                || containsDelimiter(updated.getResolutionNotes())) {
            return false;
        }
        FacilityIssue existing = readIssues(null, null, null, "").stream()
                .filter(issue -> issue.getIssueId()
                        .equalsIgnoreCase(updated.getIssueId()))
                .findFirst().orElse(null);
        if (existing == null) {
            return false;
        }
        if (!blank(updated.getRelatedEquipmentId())
                && new DropdownService().getEquipmentOptions().stream()
                        .noneMatch(item -> item.getId().equalsIgnoreCase(
                                updated.getRelatedEquipmentId().trim()))) {
            return false;
        }
        if (!isFacilitiesOfficer(updated.getAssignedTo())) {
            return false;
        }
        String resolutionNotes = updated.getResolutionNotes();
        LocalDate resolvedDate = updated.getResolvedDate();
        if (!FacilityIssue.RESOLVED.equals(updated.getStatus())) {
            resolutionNotes = existing.getResolutionNotes();
            resolvedDate = existing.getResolvedDate();
        }
        if (!validateResolution(updated.getStatus(), existing.getReportedDate(),
                resolutionNotes, resolvedDate)) {
            return false;
        }
        FacilityIssue persisted = new FacilityIssue(existing.getIssueId(),
                existing.getReporterId(), existing.getReportedBy(),
                updated.getCategory(), updated.getDescription(),
                normalize(updated.getRelatedEquipmentId()),
                normalizeLocation(updated.getLocation()), updated.getPriority(),
                existing.getReportedDate(), updated.getStatus(),
                normalize(updated.getAssignedTo()), normalize(resolutionNotes),
                resolvedDate);
        List<String> rows = new ArrayList<>();
        boolean found = false;
        try {
            for (String line : Files.readAllLines(ISSUES_FILE, StandardCharsets.UTF_8)) {
                FacilityIssue issue = parseIssue(line);
                if (issue != null && issue.getIssueId().equalsIgnoreCase(
                        existing.getIssueId())) {
                    rows.add(toRecord(persisted));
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

    public boolean deleteIssue(String issueId) {
        throw sessionRequired();
    }

    public boolean deleteIssue(SessionContext session, String issueId) {
        requireFacilitiesOfficer(session);
        return deleteIssueInternal(issueId);
    }

    private boolean deleteIssueInternal(String issueId) {
        if (blank(issueId)) {
            return false;
        }
        List<String> rows = new ArrayList<>();
        boolean found = false;
        try {
            for (String line : Files.readAllLines(ISSUES_FILE, StandardCharsets.UTF_8)) {
                FacilityIssue issue = parseIssue(line);
                if (issue != null && issue.getIssueId()
                        .equalsIgnoreCase(issueId.trim())) {
                    found = true;
                } else {
                    rows.add(line);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not delete facility issue.", ex);
        }
        return found && writeIssues(rows);
    }

    public boolean updateIssueStatus(String issueId, String status,
            String resolutionNotes, LocalDate resolvedDate) {
        throw sessionRequired();
    }

    public boolean updateIssueStatus(SessionContext session, String issueId,
            String status, String resolutionNotes, LocalDate resolvedDate) {
        requireFacilitiesOfficer(session);
        FacilityIssue existing = readIssues(null, null, null, "").stream()
                .filter(issue -> issue.getIssueId()
                        .equalsIgnoreCase(issueId == null ? "" : issueId.trim()))
                .findFirst().orElse(null);
        if (existing == null) {
            return false;
        }
        return updateIssueInternal(new FacilityIssue(existing.getIssueId(),
                existing.getReporterId(), existing.getReportedBy(),
                existing.getCategory(), existing.getDescription(),
                existing.getRelatedEquipmentId(), existing.getLocation(),
                existing.getPriority(), existing.getReportedDate(), status,
                existing.getAssignedTo(), resolutionNotes, resolvedDate));
    }

    private boolean writeIssues(List<String> rows) {
        try {
            AtomicFileWriter.replaceLines(ISSUES_FILE, rows);
            return true;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save facility issue.", ex);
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
        System.out.println("Use the Facilities Officer dashboard to view issues.");
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean isFacilitiesOfficer(String officerId) {
        return blank(officerId) || new DropdownService()
                .getFacilitiesOfficerOptions().stream()
                .anyMatch(item -> item.getId().equalsIgnoreCase(officerId.trim()));
    }

    private void requireFacilitiesOfficer(SessionContext session) {
        if (session == null || !(session.hasRole("Facilities Officer")
                || session.hasRole("FacilitiesOfficer"))
                || blank(session.getUserId())) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage facility issues.");
        }

        boolean authenticated = new FileManager().readUsers().stream()
                .anyMatch(user -> ("Facilities Officer".equalsIgnoreCase(user.getRole())
                        || "FacilitiesOfficer".equalsIgnoreCase(user.getRole()))
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
        if (!authenticated) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage facility issues.");
        }
    }

    private IllegalArgumentException sessionRequired() {
        return new IllegalArgumentException(
                "An authenticated session is required for Facilities operations.");
    }

    private void requireInstructor(SessionContext session) {
        if (session == null || !session.hasRole("Instructor")
                || blank(session.getUserId())) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage facility issues.");
        }
        boolean authenticated = new FileManager().readUsers().stream()
                .anyMatch(user -> "Instructor".equalsIgnoreCase(user.getRole())
                        && user.getUserId().equalsIgnoreCase(session.getUserId())
                        && user.getName().equals(session.getFullName()));
        if (!authenticated) {
            throw new IllegalArgumentException(
                    "You are not authorised to manage facility issues.");
        }
    }

    private boolean containsDelimiter(String value) {
        return value != null && (value.contains(",")
                || value.contains("\n") || value.contains("\r"));
    }

    private FacilityIssue parseIssue(String line) {
        String[] fields = line.split(",", -1);
        if (fields.length < 2) {
            return null;
        }
        String reporterId;
        String reportedBy;
        String category;
        String description;
        String equipmentId;
        String location;
        String priority;
        String reportedDateText;
        String status;
        String assignedTo;
        String resolutionNotes;
        String resolvedDateText;
        if (fields.length >= 13) {
            reporterId = fields[1].trim();
            reportedBy = fields[2].trim();
            category = fields[3].trim();
            description = fields[4].trim();
            equipmentId = fields[5].trim();
            location = fields[6].trim();
            priority = fields[7].trim();
            reportedDateText = fields[8].trim();
            status = fields[9].trim();
            assignedTo = fields[10].trim();
            resolutionNotes = fields[11].trim();
            resolvedDateText = fields[12].trim();
        } else if (fields.length >= 10) {
            reporterId = "";
            description = fields[1].trim();
            category = fields[2].trim();
            priority = fields[3].trim();
            reportedBy = fields[4].trim();
            reportedDateText = fields[5].trim();
            equipmentId = fields[6].trim();
            status = fields[7].trim();
            resolvedDateText = fields[8].trim();
            resolutionNotes = fields[9].trim();
            location = "Not specified";
            assignedTo = "";
        } else {
            reporterId = "";
            reportedBy = "Legacy";
            description = fields[1].trim();
            category = "Other";
            equipmentId = "";
            location = "Not specified";
            priority = "Medium";
            reportedDateText = "";
            status = fields.length > 2 && !fields[2].trim().isEmpty()
                    ? fields[2].trim() : FacilityIssue.OPEN;
            assignedTo = "";
            resolutionNotes = fields.length > 4 ? fields[4].trim() : "";
            resolvedDateText = fields.length > 3 ? fields[3].trim() : "";
        }
        if (category.equalsIgnoreCase("General")
                || category.equalsIgnoreCase("Facility")
                || category.equalsIgnoreCase("Cleanliness")) {
            category = category.equalsIgnoreCase("Cleanliness") ? "Cleaning" : "Other";
        }
        if (priority.equalsIgnoreCase("Urgent")) {
            priority = "Critical";
        }
        if (!CATEGORIES.contains(category)) {
            category = "Other";
        }
        if (!PRIORITIES.contains(priority)) {
            priority = "Medium";
        }
        if (!isValidStatus(status)) {
            status = FacilityIssue.OPEN;
        }
        return new FacilityIssue(fields[0].trim(), reporterId, reportedBy,
                category, description, equipmentId, location, priority,
                parseDate(reportedDateText), status, assignedTo, resolutionNotes,
                parseDate(resolvedDateText));
    }

    private String toRecord(FacilityIssue issue) {
        return String.join(",", issue.getIssueId(), normalize(issue.getReporterId()),
                normalize(issue.getReportedBy()), normalize(issue.getCategory()),
                normalize(issue.getDescription()),
                normalize(issue.getRelatedEquipmentId()),
                normalizeLocation(issue.getLocation()),
                normalize(issue.getPriority()),
                issue.getReportedDate() == null ? "" : issue.getReportedDate().toString(),
                normalize(issue.getStatus()), normalize(issue.getAssignedTo()),
                normalize(issue.getResolutionNotes()),
                issue.getResolvedDate() == null ? "" : issue.getResolvedDate().toString());
    }

    private LocalDate parseDate(String value) {
        if (blank(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private boolean validateResolution(String status, LocalDate reportedDate,
            String notes, LocalDate resolvedDate) {
        return !FacilityIssue.RESOLVED.equals(status)
                || (!blank(notes) && resolvedDate != null
                && (reportedDate == null || !resolvedDate.isBefore(reportedDate)));
    }

    private boolean isValidStatus(String status) {
        return FacilityIssue.OPEN.equals(status)
                || FacilityIssue.IN_PROGRESS.equals(status)
                || FacilityIssue.RESOLVED.equals(status);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String normalizeLocation(String value) {
        return blank(value) ? "Not specified" : value.trim();
    }
}
