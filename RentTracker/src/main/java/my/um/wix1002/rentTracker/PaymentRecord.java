package my.um.wix1002.rentTracker;

public class PaymentRecord {
    public static final String STATUS_UNPAID = "UNPAID";
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_VERIFIED = "VERIFIED";

    private final String billingMonth;
    private final double amount;
    private final String receiptPath;
    private final String note;
    private String status;

    public PaymentRecord(String billingMonth, double amount, String status, String receiptPath, String note) {
        if (billingMonth == null || billingMonth.trim().isEmpty()) {
            throw new IllegalArgumentException("Billing month is required.");
        }
        if (amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative.");
        }
        this.billingMonth = billingMonth.trim();
        this.amount = amount;
        this.status = normalizeStatus(status);
        this.receiptPath = receiptPath == null ? "" : receiptPath.trim();
        this.note = note == null ? "" : note.trim();
    }

    public String getBillingMonth() {
        return billingMonth;
    }

    public double getAmount() {
        return amount;
    }

    public String getStatus() {
        return status;
    }

    public String getReceiptPath() {
        return receiptPath;
    }

    public String getNote() {
        return note;
    }

    public boolean hasReceipt() {
        return !receiptPath.isEmpty();
    }

    public void markVerified() {
        status = STATUS_VERIFIED;
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return STATUS_UNPAID;
        }
        String normalized = status.trim().toUpperCase();
        if (!normalized.equals(STATUS_UNPAID) && !normalized.equals(STATUS_PENDING) && !normalized.equals(STATUS_VERIFIED)) {
            throw new IllegalArgumentException("Invalid status: " + status);
        }
        return normalized;
    }
}