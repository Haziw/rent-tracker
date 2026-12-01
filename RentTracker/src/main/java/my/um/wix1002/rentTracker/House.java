package my.um.wix1002.rentTracker;

/**
 * Subclass of Property representing a house rental unit.
 */
public class House extends Property {
    private int bedrooms;
    private boolean furnished;

    /**
     * Creates a house rental unit with default bedroom count and unfurnished state.
     */
    public House(String unitId, String password, double monthlyRent, String tenantName) {
        this(unitId, password, monthlyRent, tenantName, 1, false, DEFAULT_MAX_PAYMENTS);
    }

    /**
     * Creates a house rental unit with specified room and furnishing details.
     */
    public House(
            String unitId,
            String password,
            double monthlyRent,
            String tenantName,
            int bedrooms,
            boolean furnished
    ) {
        this(unitId, password, monthlyRent, tenantName, bedrooms, furnished, DEFAULT_MAX_PAYMENTS);
    }

    /**
     * Creates a house rental unit with room details, furnishing state, and payment capacity.
     */
    public House(
            String unitId,
            String password,
            double monthlyRent,
            String tenantName,
            int bedrooms,
            boolean furnished,
            int maxPayments
    ) {
        super(unitId, password, monthlyRent, tenantName, maxPayments);
        setBedrooms(bedrooms);
        setFurnished(furnished);
    }

    public int getBedrooms() {
        return bedrooms;
    }

    public void setBedrooms(int bedrooms) {
        if (bedrooms < 0) {
            throw new IllegalArgumentException("Bedroom count cannot be negative.");
        }
        this.bedrooms = bedrooms;
    }

    public boolean isFurnished() {
        return furnished;
    }

    public void setFurnished(boolean furnished) {
        this.furnished = furnished;
    }

    /**
     * Overrides the base property type label to identify this unit as a House.
     */
    @Override
    public String getPropertyType() {
        return "House";
    }

    /**
     * Overrides the base summary to include bedroom count and furnishing status.
     */
    @Override
    public String getSummary() {
        String tenantDisplay = getTenantName().isEmpty() ? "-" : getTenantName();
        String furnishingLabel = furnished ? "Furnished" : "Unfurnished";
        return "Unit " + getUnitId() + " (" + getPropertyType() + ", "
                + bedrooms + " BR, " + furnishingLabel + ")"
                + " | Tenant: " + tenantDisplay
                + " | Rent: RM " + String.format("%.2f", getMonthlyRent())
                + " | Status: " + getLatestPaymentStatus();
    }
}