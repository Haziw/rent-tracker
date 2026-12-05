package my.um.wix1002.rentTracker;

/**
 * Residential landed house subclass of Property.
 */
public class House extends Property {

    public House(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName, DEFAULT_MAX_PAYMENTS);
    }

    @Override
    public String getPropertyType() {
        return "House";
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | Type: Landed Residence";
    }
}