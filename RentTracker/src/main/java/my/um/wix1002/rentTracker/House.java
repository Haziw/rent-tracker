package my.um.wix1002.rentTracker;

public class House extends Property {

    public House(String unitId, String password, double monthlyRent, String tenantName) {
        super(unitId, password, monthlyRent, tenantName, DEFAULT_MAX_PAYMENTS);
    }

    public House(String unitId, String password, double monthlyRent, String tenantName, int maxPayments) {
        super(unitId, password, monthlyRent, tenantName, maxPayments);
    }
}