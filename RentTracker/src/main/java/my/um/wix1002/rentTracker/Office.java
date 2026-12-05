package my.um.wix1002.rentTracker;

public class Office extends Property {
    private static final int WORKSTATIONS = 10;

    public Office(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName);
    }

    @Override
    public String getPropertyType() {
        return "Office";
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | Workstations: " + WORKSTATIONS;
    }
}