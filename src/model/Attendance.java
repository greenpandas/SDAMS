package model;

import java.time.LocalDate;

public final class Attendance {

    private final String studentId;
    private final String classId;
    private final LocalDate date;
    private final String status;

    public Attendance(String studentId, String classId, LocalDate date,
            String status) {
        this.studentId = studentId;
        this.classId = classId;
        this.date = date;
        this.status = status;
    }

    public String getStudentId() { return studentId; }
    public String getClassId() { return classId; }
    public LocalDate getDate() { return date; }
    public String getStatus() { return status; }
}
