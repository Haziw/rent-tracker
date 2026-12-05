package my.um.wix1002.rentTracker;

public class Office extends Property {

    public Office(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName);
    }

    @Override
    public String getPropertyType() {
        return "Office";
    }
}