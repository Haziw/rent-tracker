package my.um.wix1002.rentTracker;

/**
 * Manages rental properties and monthly payment records using plain Java arrays.
 */
public class RentalManager {
<<<<<<< Updated upstream
    
}
=======
    // Medan (Fields)
    private Property[] properties;
    private int propertyCount;
    private PaymentRecord[] payments;
    private int paymentCount;

    // Constructor (Langkah 2) - Initialize semua medan
    public RentalManager(int maxUnits, int maxPayments) {
        this.properties = new Property[maxUnits];
        this.propertyCount = 0;
        this.payments = new PaymentRecord[maxPayments];
        this.paymentCount = 0;
    }
    
    // Pastikan kod ni ada dalam RentalManager.java
    public int getPropertyCount() {
        return propertyCount;
}

    // Constructor Default
    public RentalManager() {
        this(50, 100); // Default saiz
    }

    // --- Langkah 3 & 4: Carian & Tambah Unit ---
    public Property findPropertyById(String unitId) {
        for (int i = 0; i < propertyCount; i++) {
            if (properties[i] != null && properties[i].getUnitId().equalsIgnoreCase(unitId)) {
                return properties[i];
            }
        }
        return null;
    }

    public void addUnit(Property newProperty) throws DuplicateUnitException, StorageFullException {
        if (propertyCount >= properties.length) {
            throw new StorageFullException("Storage is full.");
        }
        if (findPropertyById(newProperty.getUnitId()) != null) {
            throw new DuplicateUnitException("Unit ID already exists: " + newProperty.getUnitId());
        }
        properties[propertyCount++] = newProperty;
    }

    // --- Langkah 5: Padam Unit ---
    public boolean removeUnit(String unitId) {
        for (int i = 0; i < propertyCount; i++) {
            if (properties[i].getUnitId().equalsIgnoreCase(unitId)) {
                for (int j = i; j < propertyCount - 1; j++) {
                    properties[j] = properties[j + 1];
                }
                properties[--propertyCount] = null;
                return true;
            }
        }
        return false;
    }

    // --- Langkah 7: Bayaran (Submit & Verify) ---
    public void submitPayment(String unitId, int month, double amount, String note, String imgPath) throws InvalidPaymentException {
        Property unit = findPropertyById(unitId);
        if (unit == null || month < 1 || month > 12 || amount <= 0 || note == null || note.trim().isEmpty()) {
            throw new InvalidPaymentException("Invalid payment details provided.");
        }
        if (paymentCount >= payments.length) {
            throw new InvalidPaymentException("Payment storage is full.");
        }

        String path = (imgPath == null || imgPath.trim().isEmpty()) ? "NONE" : imgPath.trim();
        payments[paymentCount++] = new PaymentRecord(unitId, String.valueOf(month), amount, "PENDING", path);
    }

    public void verifyPayment(String unitId, int month) throws InvalidPaymentException {
        boolean found = false;
        String m = String.valueOf(month);
        for (int i = 0; i < paymentCount; i++) {
            if (payments[i].getUnitId().equalsIgnoreCase(unitId) && payments[i].getMonth().equals(m)) {
                payments[i].setStatus("VERIFIED");
                found = true;
                break;
            }
        }
        if (!found) throw new InvalidPaymentException("Payment record not found.");
    }

    // --- Langkah 8: Ringkasan ---
    public double getTotalVerifiedCollection() {
        double total = 0;
        for (int i = 0; i < paymentCount; i++) {
            if ("VERIFIED".equalsIgnoreCase(payments[i].getStatus())) {
                total += payments[i].getAmount();
            }
        }
        return total;
    }

    public String buildStatusReport() {
        String report = "Status Report:\n";
        for (int i = 0; i < propertyCount; i++) {
            report += "Unit: " + properties[i].getUnitId() + "\n";
            // Tambah logik status di sini
        }
        return report;
    }
}


>>>>>>> Stashed changes
