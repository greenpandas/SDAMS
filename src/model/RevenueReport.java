package model;

import java.math.BigDecimal;

public final class RevenueReport {

    private final String period;
    private final int paymentCount;
    private final int registrationCount;
    private final BigDecimal totalRevenue;
    private final BigDecimal averagePayment;
    private final int malformedPaymentCount;

    public RevenueReport(String period, int paymentCount, int registrationCount,
            BigDecimal totalRevenue, BigDecimal averagePayment,
            int malformedPaymentCount) {
        this.period = period;
        this.paymentCount = paymentCount;
        this.registrationCount = registrationCount;
        this.totalRevenue = totalRevenue;
        this.averagePayment = averagePayment;
        this.malformedPaymentCount = malformedPaymentCount;
    }

    public String getPeriod() {
        return period;
    }

    public int getPaymentCount() {
        return paymentCount;
    }

    public int getRegistrationCount() {
        return registrationCount;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public BigDecimal getAveragePayment() {
        return averagePayment;
    }

    public int getMalformedPaymentCount() {
        return malformedPaymentCount;
    }
}
