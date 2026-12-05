package my.um.wix1002.rentTracker;

/**
 * Manages rental property units and monthly payment operations using plain arrays
 * and an explicit unit counter without Java collection classes.
 */
public class RentalManager {
    public static final int DEFAULT_MAX_UNITS = 100;

    private Property[] units;
    private int unitCount;

    /**
     * Initializes RentalManager with default capacity.
     */
    public RentalManager() {
        this(DEFAULT_MAX_UNITS);
    }

    /**
     * Initializes RentalManager with a specified maximum unit capacity.
     */
    public RentalManager(int maxUnits) {
        int capacity = (maxUnits <= 0) ? DEFAULT_MAX_UNITS : maxUnits;
        this.units = new Property[capacity];
        this.unitCount = 0;
    }

    /**
     * Returns the underlying plain array of Property units.
     */
    public Property[] getUnits() {
        return units;
    }

    /**
     * Returns the number of active units stored in the array.
     */
    public int getUnitCount() {
        return unitCount;
    }

    /**
     * Replaces current units with non-null units from a loaded array.
     */
    public void setUnits(Property[] loadedUnits) {
        clearUnits();
        if (loadedUnits == null) {
            return;
        }
        for (int i = 0; i < loadedUnits.length; i++) {
            Property unit = loadedUnits[i];
            if (unit != null && unitCount < units.length) {
                units[unitCount] = unit;
                unitCount++;
            }
        }
    }

    /**
     * Clears all units and resets the unit counter.
     */
    public void clearUnits() {
        for (int i = 0; i < units.length; i++) {
            units[i] = null;
        }
        unitCount = 0;
    }

    /**
     * Finds a Property by unit ID using linear array search.
     */
    public Property findUnitById(String unitId) {
        if (unitId == null || unitId.trim().isEmpty()) {
            return null;
        }
        String target = unitId.trim();
        for (int i = 0; i < unitCount; i++) {
            if (units[i] != null && units[i].getUnitId().equalsIgnoreCase(target)) {
                return units[i];
            }
        }
        return null;
    }

    /**
     * Adds a new Property unit after checking capacity and duplicate unit IDs.
     */
    public void addUnit(Property unit) throws DuplicateUnitException, StorageFullException {
        if (unit == null) {
            throw new IllegalArgumentException("Property unit cannot be null.");
        }
        if (unitCount >= units.length) {
            throw new StorageFullException("Maximum unit storage capacity (" + units.length + ") reached.");
        }
        if (findUnitById(unit.getUnitId()) != null) {
            throw new DuplicateUnitException("Unit " + unit.getUnitId() + " already exists.");
        }
        units[unitCount] = unit;
        unitCount++;
    }

    /**
     * Removes a unit by ID and shifts remaining elements left to keep the array compact.
     */
    public boolean removeUnit(String unitId) {
        if (unitId == null || unitId.trim().isEmpty()) {
            return false;
        }
        String target = unitId.trim();
        int foundIndex = -1;

        for (int i = 0; i < unitCount; i++) {
            if (units[i] != null && units[i].getUnitId().equalsIgnoreCase(target)) {
                foundIndex = i;
                break;
            }
        }

        if (foundIndex == -1) {
            return false;
        }

        for (int i = foundIndex; i < unitCount - 1; i++) {
            units[i] = units[i + 1];
        }
        units[unitCount - 1] = null;
        unitCount--;
        return true;
    }

    /**
     * Authenticates a tenant using unit ID and password.
     */
    public Property authenticateTenant(String unitId, String password) throws IllegalArgumentException {
        Property unit = findUnitById(unitId);
        if (unit == null) {
            throw new IllegalArgumentException("Unit not found: " + unitId);
        }
        if (!unit.matchesPassword(password)) {
            throw new IllegalArgumentException("Invalid unit number or password.");
        }
        return unit;
    }

    /**
     * Finds a payment record for a given billing month (YYYY-MM) within a Property.
     */
    public PaymentRecord findPaymentForMonth(Property unit, String billingMonth) {
        if (unit == null || billingMonth == null || billingMonth.trim().isEmpty()) {
            return null;
        }
        String targetMonth = billingMonth.trim();
        int count = unit.getPaymentCount();
        PaymentRecord[] records = unit.getPayments();

        for (int i = 0; i < count; i++) {
            PaymentRecord rec = records[i];
            if (rec != null && rec.getBillingMonth().equals(targetMonth)) {
                return rec;
            }
        }
        return null;
    }

    /**
     * Submits a new PENDING payment record for a unit and billing month.
     */
    public void submitPayment(String unitId, String billingMonth, double amount, String receiptPath)
            throws InvalidPaymentException, StorageFullException {
        Property unit = findUnitById(unitId);
        if (unit == null) {
            throw new InvalidPaymentException("Unit not found: " + unitId);
        }
        if (billingMonth == null || !billingMonth.trim().matches("\\d{4}-\\d{2}")) {
            throw new InvalidPaymentException("Billing month must follow YYYY-MM format.");
        }
        if (amount <= 0) {
            throw new InvalidPaymentException("Payment amount must be greater than RM 0.00.");
        }

        String normalizedMonth = billingMonth.trim();
        PaymentRecord existing = findPaymentForMonth(unit, normalizedMonth);
        if (existing != null) {
            throw new InvalidPaymentException("A payment record for " + normalizedMonth + " already exists for Unit " + unit.getUnitId() + ".");
        }

        PaymentRecord record = new PaymentRecord(
                normalizedMonth,
                amount,
                "Submitted via Rent Tracker",
                PaymentRecord.STATUS_PENDING,
                receiptPath
        );

        boolean added = unit.addPayment(record);
        if (!added) {
            throw new StorageFullException("Payment record limit reached for Unit " + unit.getUnitId() + ".");
        }
    }

    /**
     * Marks a unit's payment for the specified billing month as VERIFIED.
     */
    public void verifyPayment(String unitId, String billingMonth) throws InvalidPaymentException {
        Property unit = findUnitById(unitId);
        if (unit == null) {
            throw new InvalidPaymentException("Unit not found: " + unitId);
        }
        PaymentRecord record = findPaymentForMonth(unit, billingMonth);
        if (record == null) {
            throw new InvalidPaymentException("No payment record found for " + billingMonth + " in Unit " + unit.getUnitId() + ".");
        }
        record.markVerified();
    }
}