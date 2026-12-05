package my.um.wix1002.rentTracker;

public class House extends Property {

    public House(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName);
    }

    @Override
    public String getPropertyType() {
        return "House";
    }
}