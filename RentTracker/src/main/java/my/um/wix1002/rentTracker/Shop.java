package my.um.wix1002.rentTracker;

public class Shop extends Property {
    private static final int LOT_SIZE_SQ_FT = 1200;

    public Shop(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName);
    }

    @Override
    public String getPropertyType() {
        return "Shop";
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | Lot Size: " + LOT_SIZE_SQ_FT + " sq.ft";
    }
}