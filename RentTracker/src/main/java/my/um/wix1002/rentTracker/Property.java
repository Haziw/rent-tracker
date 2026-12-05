package my.um.wix1002.rentTracker;

public abstract class Property {

    private static final int MAX_PAYMENTS = 100;

    private String unitId;
    private String password;
    private double monthlyRent;
    private String tenantName;

    private final PaymentRecord[] payments = new PaymentRecord[MAX_PAYMENTS];
    private int paymentCount = 0;

    public Property(String unitId, String password, double monthlyRent, String tenantName) {
        this.unitId = unitId;
        this.password = password;
        this.monthlyRent = monthlyRent;
        this.tenantName = (tenantName == null || tenantName.trim().isEmpty()) ? "Vacant" : tenantName.trim();
    }

    public String getUnitId() {
        return unitId;
    }

    public void setUnitId(String unitId) {
        this.unitId = unitId;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public double getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(double monthlyRent) {
        this.monthlyRent = monthlyRent;
    }

    public String getTenantName() {
        return tenantName;
    }

    public void setTenantName(String tenantName) {
        this.tenantName = (tenantName == null || tenantName.trim().isEmpty()) ? "Vacant" : tenantName.trim();
    }

    public boolean addPayment(PaymentRecord record) {
        if (record == null || paymentCount >= payments.length) {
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
        if (index < 0 || index >= paymentCount) {
            return null;
        }
        return payments[index];
    }

    public PaymentRecord[] getPayments() {
        return payments;
    }

    public boolean matchesPassword(String inputPassword) {
        if (inputPassword == null || this.password == null) {
            return false;
        }
        return this.password.equals(inputPassword.trim());
    }
    
    public boolean authenticate(String inputUnitId, String inputPassword) {
        if (inputUnitId == null || inputPassword == null) {
            return false;
        }
        return this.unitId.equalsIgnoreCase(inputUnitId.trim())
                && this.password.equals(inputPassword.trim());
    }

    public abstract String getPropertyType();

    public double getExtraCharge() {
        return 0.0;
    }

    public double getTotalMonthlyCharge() {
        return monthlyRent + getExtraCharge();
    }

    public String getSummary() {
        return String.format("[%s] Unit %s | Tenant: %s | Base Rent: RM%.2f | Extra: RM%.2f | Total: RM%.2f",
                getPropertyType(),
                unitId,
                tenantName,
                monthlyRent,
                getExtraCharge(),
                getTotalMonthlyCharge());
    }
}