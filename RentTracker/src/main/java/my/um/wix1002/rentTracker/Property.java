package my.um.wix1002.rentTracker;
/**
 * Base class representing a rental property unit, its access credentials, and payment records.
 */
public class Property {
    public static final int DEFAULT_MAX_PAYMENTS = 50;
    private String unitId;
    private String password;
    private double monthlyRent;
    private String tenantName;
    private PaymentRecord[] payments;
    private int paymentCount;

    //Creates a property unit with a default capacity for payment records.
    public Property(String unitId, String password, double monthlyRent, String tenantName) {
        this(unitId, password, monthlyRent, tenantName, DEFAULT_MAX_PAYMENTS);
    }

    //Creates a property unit with a custom maximum capacity for payment records.
    public Property(String unitId, String password, double monthlyRent, String tenantName, int maxPayments) {
        setUnitId(unitId);
        setPassword(password);
        setMonthlyRent(monthlyRent);
        setTenantName(tenantName);

        int capacity = (maxPayments <= 0) ? DEFAULT_MAX_PAYMENTS : maxPayments;
        this.payments = new PaymentRecord[capacity];
        this.paymentCount = 0;
    }

    public String getPropertyType() {
        return "Property";
    }
    
    public String getUnitId() {
        return unitId;
    }

    public void setUnitId(String unitId) {
        if (unitId == null || unitId.trim().isEmpty())
            throw new IllegalArgumentException("Unit number cannot be empty.");
        this.unitId = unitId.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        if (password == null || password.trim().isEmpty())
            throw new IllegalArgumentException("Unit password cannot be empty.");
        this.password = password.trim();
    }

    public double getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(double monthlyRent) {
        if (monthlyRent < 0)
            throw new IllegalArgumentException("Monthly rent cannot be negative.");
        this.monthlyRent = monthlyRent;
    }

<<<<<<< Updated upstream
    public String getTenantName() {
        return tenantName;
    }

    public void setTenantName(String tenantName) {
        this.tenantName = (tenantName == null) ? "" : tenantName.trim();
    }

    public PaymentRecord[] getPayments() {
        return payments;
    }

    public int getPaymentCount() {
        return paymentCount;
    }

    public boolean matchesPassword(String inputPassword) {
        if (inputPassword == null)
            return false;
        return this.password.equals(inputPassword.trim());
    }

    public boolean addPayment(PaymentRecord record) {
        if (record == null)
            throw new IllegalArgumentException("Payment record cannot be null.");
        if (paymentCount >= payments.length)
            return false;
        payments[paymentCount] = record;
        paymentCount++;
        return true;
    }

    public PaymentRecord getPaymentAt(int index) {  // Retrieves a payment record at the given index
        if (index < 0 || index >= paymentCount)
            throw new IndexOutOfBoundsException("Invalid payment index: " + index);
        return payments[index];
    }

    public PaymentRecord getLatestPayment() {
        if (paymentCount == 0)
            return null;
        return payments[paymentCount - 1];
    }

    public String getLatestPaymentStatus() {
        PaymentRecord latest = getLatestPayment();
        if (latest == null)
            return PaymentRecord.STATUS_UNPAID;
        return latest.getStatus();
    }

    public String getSummary() {
        return "Unit " + unitId + " - " + getPropertyType() + " | Tenant: " + (tenantName.isEmpty() ? "-" : tenantName) +
               " | Rent: RM " + String.format("%.2f", monthlyRent) + " | Status: " + getLatestPaymentStatus();
=======
    public abstract String getUnitSummary();
    
    private PaymentRecord[] payments; // Plain array untuk rekod bayaran
    private int paymentCount;

    public Property(String unitId, String password) {
        this.unitId = unitId;
        this.password = password;
        this.payments = new PaymentRecord[12]; // Contoh: 12 bulan
        this.paymentCount = 0;
    }

    // Method untuk tambah rekod bayaran
    public void addPayment(PaymentRecord record) {
        if (paymentCount < payments.length) {
            payments[paymentCount] = record;
            paymentCount++;
        }
    }

    // Method untuk kira jumlah bayaran yang dah VERIFIED
    public double calculateTotalPaid() {
        double total = 0;
        for (int i = 0; i < paymentCount; i++) {
            if (payments[i].getStatus().equals("VERIFIED")) {
                total += payments[i].getAmount();
            }
        }
        return total;
>>>>>>> Stashed changes
    }
}