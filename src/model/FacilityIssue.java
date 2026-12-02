package model;

import java.time.LocalDate;

public final class FacilityIssue {

    public static final String OPEN = "Open";
    public static final String IN_PROGRESS = "In Progress";
    public static final String RESOLVED = "Resolved";

    private final String issueId;
    private final String reporterId;
    private final String reportedBy;
    private final String category;
    private final String description;
    private final String relatedEquipmentId;
    private final String location;
    private final String priority;
    private final LocalDate reportedDate;
    private final String status;
    private final String assignedTo;
    private final String resolutionNotes;
    private final LocalDate resolvedDate;

    public FacilityIssue(String issueId, String description, String category,
            String priority, String reportedBy, LocalDate reportedDate,
            String relatedEquipmentId, String status, LocalDate resolvedDate,
            String resolutionNotes) {
        this(issueId, "", reportedBy, category, description, relatedEquipmentId,
                "Not specified", priority, reportedDate, status, "", resolutionNotes,
                resolvedDate);
    }

    public FacilityIssue(String issueId, String reporterId, String reportedBy,
            String category, String description, String relatedEquipmentId,
            String location, String priority, LocalDate reportedDate,
            String status, String assignedTo, String resolutionNotes,
            LocalDate resolvedDate) {
        this.issueId = issueId;
        this.reporterId = reporterId;
        this.reportedBy = reportedBy;
        this.category = category;
        this.description = description;
        this.relatedEquipmentId = relatedEquipmentId;
        this.location = location;
        this.priority = priority;
        this.reportedDate = reportedDate;
        this.status = status;
        this.assignedTo = assignedTo;
        this.resolutionNotes = resolutionNotes;
        this.resolvedDate = resolvedDate;
    }

    public String getIssueId() { return issueId; }
    public String getReporterId() { return reporterId; }
    public String getReporterName() { return reportedBy; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public String getReportedBy() { return reportedBy; }
    public LocalDate getReportedDate() { return reportedDate; }
    public String getRelatedEquipmentId() { return relatedEquipmentId; }
    public String getLocation() { return location; }
    public String getStatus() { return status; }
    public String getAssignedTo() { return assignedTo; }
    public LocalDate getResolvedDate() { return resolvedDate; }
    public String getResolutionNotes() { return resolutionNotes; }
}
