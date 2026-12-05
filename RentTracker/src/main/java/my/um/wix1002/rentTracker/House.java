package my.um.wix1002.rentTracker;

public class House extends Property {
    private static final int PARKING_SLOTS = 2;

    public House(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName);
    }

    @Override
    public String getPropertyType() {
        return "House";
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | Parking: " + PARKING_SLOTS + " slot(s)";
    }
}