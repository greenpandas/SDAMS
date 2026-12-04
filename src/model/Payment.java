package model;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class Payment {

    private final String paymentId;
    private final String studentId;
    private final String purpose;
    private final String classId;
    private final BigDecimal amount;
    private final LocalDate paymentDate;
    private final String method;
    private final String reference;

    public Payment(String paymentId, String studentId, String purpose,
            String classId, BigDecimal amount, LocalDate paymentDate,
            String method, String reference) {
        this.paymentId = paymentId;
        this.studentId = studentId;
        this.purpose = purpose;
        this.classId = classId;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.method = method;
        this.reference = reference;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getPurpose() {
        return purpose;
    }

    public String getClassId() {
        return classId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public String getMethod() {
        return method;
    }

    public String getReference() {
        return reference;
    }
}
