package my.um.wix1002.rentTracker;
/**
 * Represents a single rental payment record for a property unit.
 */
public class PaymentRecord {
    public static final String STATUS_UNPAID = "UNPAID";
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_VERIFIED = "VERIFIED";

    private String billingMonth;
    private double amount;
    private String note;
    private String status;
    private String receiptImagePath;

    /**
     * Creates a new payment record with validation and safe defaults.
     */
    public PaymentRecord(String billingMonth, double amount, String note, String status, String receiptImagePath) {
        setBillingMonth(billingMonth);
        setAmount(amount);
        setNote(note);
        setStatus(status);
        setReceiptImagePath(receiptImagePath);
    }

    public String getBillingMonth() {
        return billingMonth;
    }

    public void setBillingMonth(String billingMonth) {
        if (billingMonth == null || billingMonth.trim().isEmpty())
            throw new IllegalArgumentException("Billing month cannot be empty.");
        this.billingMonth = billingMonth.trim();
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        if (amount < 0)
            throw new IllegalArgumentException("Payment amount cannot be negative.");
        this.amount = amount;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = (note == null) ? "" : note.trim();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            this.status = STATUS_UNPAID;
            return;
        }
        String normalized = status.trim().toUpperCase();
        if (!normalized.equals(STATUS_UNPAID) && !normalized.equals(STATUS_PENDING) && !normalized.equals(STATUS_VERIFIED)) {
            throw new IllegalArgumentException("Invalid payment status: " + status);
        }
        this.status = normalized;
    }

    public String getReceiptImagePath() {
        return receiptImagePath;
    }

    public void setReceiptImagePath(String receiptImagePath) {
        this.receiptImagePath = (receiptImagePath == null) ? "" : receiptImagePath.trim();
    }

    public boolean hasReceiptImage() {
        return receiptImagePath != null && !receiptImagePath.isEmpty();
    }

    public void markVerified() {
        this.status = STATUS_VERIFIED;
    }
    
    private String referenceNote;
    private String imagePath;

    public PaymentRecord(String month, double amount, String referenceNote, String imagePath) {
        this.month = month;
        this.amount = amount;
        this.referenceNote = referenceNote;
        this.imagePath = imagePath;
        this.status = "PENDING"; // Default status
    }
}
