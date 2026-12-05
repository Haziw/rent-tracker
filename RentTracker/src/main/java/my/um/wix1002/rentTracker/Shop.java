package my.um.wix1002.rentTracker;

public class Shop extends Property {

    public Shop(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName);
    }

    @Override
    public String getPropertyType() {
        return "Shop";
    }
}