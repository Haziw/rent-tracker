package my.um.wix1002.rentTracker;

public abstract class Property {
    private static final int MAX_PAYMENTS = 100;

    private final String unitId;
    private final String password;
    private final double monthlyRent;
    private final String tenantName;
    private final PaymentRecord[] payments = new PaymentRecord[MAX_PAYMENTS];
    private int paymentCount = 0;

    public Property(String unitId, String password, double monthlyRent, String tenantName) {
        this.unitId = clean(unitId);
        this.password = clean(password);
        this.monthlyRent = monthlyRent;
        this.tenantName = clean(tenantName).isEmpty() ? "Vacant" : clean(tenantName);
    }

    public abstract String getPropertyType();

    public String getUnitId() {
        return unitId;
    }

    public String getPassword() {
        return password;
    }

    public double getMonthlyRent() {
        return monthlyRent;
    }

    public String getTenantName() {
        return tenantName;
    }

    public boolean matchesPassword(String input) {
        return input != null && password.equals(input.trim());
    }

    public boolean addPayment(PaymentRecord record) {
        if (record == null || paymentCount >= MAX_PAYMENTS) {
            return false;
        }
        payments[paymentCount] = record;
        paymentCount++;
        return true;
    }

    public int getPaymentCount() {
        return paymentCount;
    }

    public PaymentRecord getPaymentAt(int index) {
        return (index < 0 || index >= paymentCount) ? null : payments[index];
    }

    public String getSummary() {
        return String.format("[%s] Unit %s | Tenant: %s | Monthly Rent: RM%.2f", getPropertyType(), unitId, tenantName, monthlyRent);
    }

    public String getReport() {
        StringBuilder report = new StringBuilder(getSummary());
        for (int i = 0; i < paymentCount; i++) {
            PaymentRecord record = payments[i];
            report.append(String.format("%n- %s: RM%.2f (%s)", record.getBillingMonth(), record.getAmount(), record.getStatus()));
        }
        return report.toString();
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}