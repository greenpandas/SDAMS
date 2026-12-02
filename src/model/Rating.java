package model;

import java.time.LocalDateTime;

public final class Rating {

    private final String studentId;
    private final String instructorId;
    private final String classId;
    private final int value;
    private final LocalDateTime ratedAt;

    public Rating(String studentId, String instructorId, String classId,
            int value, LocalDateTime ratedAt) {
        this.studentId = studentId;
        this.instructorId = instructorId;
        this.classId = classId;
        this.value = value;
        this.ratedAt = ratedAt;
    }

    public String getStudentId() { return studentId; }
    public String getInstructorId() { return instructorId; }
    public String getClassId() { return classId; }
    public int getValue() { return value; }
    public LocalDateTime getRatedAt() { return ratedAt; }
}
