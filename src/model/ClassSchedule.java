package model;

import java.time.LocalDate;
import java.time.LocalTime;

public final class ClassSchedule {

    public static final String SCHEDULED = "Scheduled";
    public static final String COMPLETED = "Completed";
    public static final String CANCELLED = "Cancelled";

    private final String classId;
    private final String className;
    private final LocalDate date;
    private final LocalTime startTime;
    private final String instructorId;
    private final int durationMinutes;
    private final int capacity;
    private final String location;
    private final String status;

    public ClassSchedule(String classId, String className, LocalDate date,
            LocalTime startTime, String instructorId, int durationMinutes,
            String status) {
        this(classId, className, date, startTime, instructorId,
                durationMinutes, 20, "Main Training Hall", status);
    }

    public ClassSchedule(String classId, String className, LocalDate date,
            LocalTime startTime, String instructorId, int durationMinutes,
            int capacity, String location, String status) {
        this.classId = classId;
        this.className = className;
        this.date = date;
        this.startTime = startTime;
        this.instructorId = instructorId;
        this.durationMinutes = durationMinutes;
        this.capacity = capacity;
        this.location = location;
        this.status = status;
    }

    public String getClassId() { return classId; }
    public String getClassName() { return className; }
    public LocalDate getDate() { return date; }
    public LocalTime getStartTime() { return startTime; }
    public String getInstructorId() { return instructorId; }
    public int getDurationMinutes() { return durationMinutes; }
    public int getCapacity() { return capacity; }
    public String getLocation() { return location; }
    public String getStatus() { return status; }
    public LocalTime getEndTime() { return startTime.plusMinutes(durationMinutes); }

    public String toRecord() {
        return String.join(",", classId, className, date.toString(),
                startTime.toString(), instructorId,
                Integer.toString(durationMinutes), status,
                Integer.toString(capacity), location);
    }
}
