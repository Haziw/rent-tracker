package my.um.wix1002.rentTracker;

public class Office extends Property {

    private int workstations;
    private double buildingMaintenanceFee;

    public Office(String unitId, String password, double monthlyRent, String tenantName) {
        this(unitId, password, monthlyRent, tenantName, 10, 200.0);
    }

    public Office(String unitId, String password, double monthlyRent, String tenantName,
                  int workstations, double buildingMaintenanceFee) {
        super(unitId, password, monthlyRent, tenantName);
        this.workstations = Math.max(0, workstations);
        this.buildingMaintenanceFee = Math.max(0.0, buildingMaintenanceFee);
    }

    public int getWorkstations() {
        return workstations;
    }

    public void setWorkstations(int workstations) {
        this.workstations = Math.max(0, workstations);
    }

    public double getBuildingMaintenanceFee() {
        return buildingMaintenanceFee;
    }

    public void setBuildingMaintenanceFee(double buildingMaintenanceFee) {
        this.buildingMaintenanceFee = Math.max(0.0, buildingMaintenanceFee);
    }

    @Override
    public String getPropertyType() {
        return "Office";
    }

    @Override
    public double getExtraCharge() {
        return buildingMaintenanceFee;
    }

    @Override
    public String getSummary() {
        return super.getSummary() + String.format(" | Workstations: %d", workstations);
    }
}