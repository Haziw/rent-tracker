package my.um.wix1002.rentTracker;

public class House extends Property {

    private int parkingSlots;
    private double securityOrYardFee;

    public House(String unitId, String password, double monthlyRent, String tenantName) {
        this(unitId, password, monthlyRent, tenantName, 2, 50.0);
    }

    public House(String unitId, String password, double monthlyRent, String tenantName,
                 int parkingSlots, double securityOrYardFee) {
        super(unitId, password, monthlyRent, tenantName);
        this.parkingSlots = Math.max(0, parkingSlots);
        this.securityOrYardFee = Math.max(0.0, securityOrYardFee);
    }

    public int getParkingSlots() {
        return parkingSlots;
    }

    public void setParkingSlots(int parkingSlots) {
        this.parkingSlots = Math.max(0, parkingSlots);
    }

    public double getSecurityOrYardFee() {
        return securityOrYardFee;
    }

    public void setSecurityOrYardFee(double securityOrYardFee) {
        this.securityOrYardFee = Math.max(0.0, securityOrYardFee);
    }

    @Override
    public String getPropertyType() {
        return "House";
    }

    @Override
    public double getExtraCharge() {
        return securityOrYardFee;
    }

    @Override
    public String getSummary() {
        return super.getSummary() + String.format(" | Parking: %d slot(s)", parkingSlots);
    }
}