package my.um.wix1002.rentTracker;

/**
 * High-rise apartment unit subclass of Property.
 */
public class Apartment extends Property {

    public Apartment(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName, DEFAULT_MAX_PAYMENTS);
    }

    @Override
    public String getPropertyType() {
        return "Apartment";
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | Type: Strata Unit";
    }
}