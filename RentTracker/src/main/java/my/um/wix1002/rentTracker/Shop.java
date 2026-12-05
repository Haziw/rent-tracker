package my.um.wix1002.rentTracker;

public class Shop extends Property {

    private double lotSizeSqFt;
    private double serviceCharge;

    public Shop(String unitId, String password, double monthlyRent, String tenantName) {
        this(unitId, password, monthlyRent, tenantName, 1200.0, 150.0);
    }

    public Shop(String unitId, String password, double monthlyRent, String tenantName,
                double lotSizeSqFt, double serviceCharge) {
        super(unitId, password, monthlyRent, tenantName);
        this.lotSizeSqFt = Math.max(0.0, lotSizeSqFt);
        this.serviceCharge = Math.max(0.0, serviceCharge);
    }

    public double getLotSizeSqFt() {
        return lotSizeSqFt;
    }

    public void setLotSizeSqFt(double lotSizeSqFt) {
        this.lotSizeSqFt = Math.max(0.0, lotSizeSqFt);
    }

    public double getServiceCharge() {
        return serviceCharge;
    }

    public void setServiceCharge(double serviceCharge) {
        this.serviceCharge = Math.max(0.0, serviceCharge);
    }

    @Override
    public String getPropertyType() {
        return "Shop";
    }

    @Override
    public double getExtraCharge() {
        return serviceCharge;
    }

    @Override
    public String getSummary() {
        return super.getSummary() + String.format(" | Lot Size: %.0f sq.ft", lotSizeSqFt);
    }
}