package model;

import java.time.LocalDate;

public final class FacilityIssue {

    public static final String OPEN = "Open";
    public static final String IN_PROGRESS = "In Progress";
    public static final String RESOLVED = "Resolved";

    private final String issueId;
    private final String description;
    private final String category;
    private final String priority;
    private final String reportedBy;
    private final LocalDate reportedDate;
    private final String relatedEquipmentId;
    private final String status;
    private final LocalDate resolvedDate;
    private final String resolutionNotes;

    public FacilityIssue(String issueId, String description, String category,
            String priority, String reportedBy, LocalDate reportedDate,
            String relatedEquipmentId, String status, LocalDate resolvedDate,
            String resolutionNotes) {
        this.issueId = issueId;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.reportedBy = reportedBy;
        this.reportedDate = reportedDate;
        this.relatedEquipmentId = relatedEquipmentId;
        this.status = status;
        this.resolvedDate = resolvedDate;
        this.resolutionNotes = resolutionNotes;
    }

    public String getIssueId() { return issueId; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public String getReportedBy() { return reportedBy; }
    public LocalDate getReportedDate() { return reportedDate; }
    public String getRelatedEquipmentId() { return relatedEquipmentId; }
    public String getStatus() { return status; }
    public LocalDate getResolvedDate() { return resolvedDate; }
    public String getResolutionNotes() { return resolutionNotes; }
}
