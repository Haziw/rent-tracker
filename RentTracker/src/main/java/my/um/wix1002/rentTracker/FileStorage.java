package my.um.wix1002.rentTracker;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;

/**
 * Handles saving and loading property units and payment records using plain text (.txt) files,
 * as well as exporting text summary reports without using Java collections.
 */
public class FileStorage {
    private static final String DEFAULT_FILE_NAME = "rent_tracker_data.txt";
    private static final String DEFAULT_REPORT_FILE = "rent_tracker_report.txt";

    private final File storageFile;

    /**
     * Creates FileStorage using the default data file name.
     */
    public FileStorage() {
        this(DEFAULT_FILE_NAME);
    }

    /**
     * Creates FileStorage pointing to a specific .txt file path.
     */
    public FileStorage(String filePath) {
        String path = (filePath == null || filePath.trim().isEmpty()) ? DEFAULT_FILE_NAME : filePath.trim();
        this.storageFile = new File(path);
    }

    /**
     * Saves all non-null Property units and their payment records into a .txt file.
     * Format:
     * UNIT|type|unitId|password|monthlyRent|tenantName
     * PAYMENT|billingMonth|amount|status|receiptImagePath|note
     */
    public void saveUnits(Property[] units) throws IOException {
        if (units == null) {
            units = new Property[0];
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(storageFile, false))) {
            for (int i = 0; i < units.length; i++) {
                Property unit = units[i];
                if (unit == null) {
                    continue;
                }

                writer.write("UNIT|"
                        + sanitize(unit.getPropertyType()) + "|"
                        + sanitize(unit.getUnitId()) + "|"
                        + sanitize(unit.getPassword()) + "|"
                        + unit.getMonthlyRent() + "|"
                        + sanitize(unit.getTenantName()));
                writer.newLine();

                PaymentRecord[] payments = unit.getPayments();
                int pCount = unit.getPaymentCount();
                for (int j = 0; j < pCount; j++) {
                    PaymentRecord rec = payments[j];
                    if (rec == null) {
                        continue;
                    }
                    writer.write("PAYMENT|"
                            + sanitize(rec.getBillingMonth()) + "|"
                            + rec.getAmount() + "|"
                            + sanitize(rec.getStatus()) + "|"
                            + sanitize(rec.getReceiptImagePath()) + "|"
                            + sanitize(rec.getNote()));
                    writer.newLine();
                }
            }
        }
    }

    /**
     * Loads Property units and payment records from the .txt file into a plain Property[] array.
     * Skips malformed lines safely without crashing.
     */
    public Property[] loadUnits() throws IOException {
        Property[] loaded = new Property[RentalManager.DEFAULT_MAX_UNITS];
        int count = 0;

        if (!storageFile.exists() || !storageFile.isFile()) {
            return loaded;
        }

        Property currentUnit = null;

        try (BufferedReader reader = new BufferedReader(new FileReader(storageFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                String[] parts = trimmed.split("\\|", -1);
                if ("UNIT".equals(parts[0]) && parts.length >= 6) {
                    if (count >= loaded.length) {
                        break;
                    }
                    String type = parts[1].trim();
                    String unitId = parts[2].trim();
                    String password = parts[3].trim();
                    double rent;
                    try {
                        rent = Double.parseDouble(parts[4].trim());
                    } catch (NumberFormatException ex) {
                        currentUnit = null;
                        continue;
                    }
                    String tenantName = parts[5].trim();

                    try {
                        currentUnit = createPropertyByType(type, unitId, password, rent, tenantName);
                        loaded[count] = currentUnit;
                        count++;
                    } catch (IllegalArgumentException ex) {
                        currentUnit = null;
                    }
                } else if ("PAYMENT".equals(parts[0]) && parts.length >= 6 && currentUnit != null) {
                    String month = parts[1].trim();
                    double amount;
                    try {
                        amount = Double.parseDouble(parts[2].trim());
                    } catch (NumberFormatException ex) {
                        continue;
                    }
                    String status = parts[3].trim();
                    String receiptPath = parts[4].trim();
                    String note = parts[5].trim();

                    try {
                        PaymentRecord record = new PaymentRecord(month, amount, note, status, receiptPath);
                        currentUnit.addPayment(record);
                    } catch (IllegalArgumentException ignored) {
                        // Skip invalid payment record cleanly
                    }
                }
            }
        }

        return loaded;
    }

    /**
     * Generates a human-readable summary report of all units and payments to a .txt file.
     */
    public void saveReport(Property[] units, int unitCount, String reportFileName) throws IOException {
        String targetName = (reportFileName == null || reportFileName.trim().isEmpty())
                ? DEFAULT_REPORT_FILE : reportFileName.trim();
        File reportFile = new File(targetName);

        int safeCount = (units == null) ? 0 : Math.min(unitCount, units.length);
        double totalMonthlyRent = 0.0;

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(reportFile, false))) {
            writer.write("=== RENT TRACKER SUMMARY REPORT ===");
            writer.newLine();
            writer.write("Generated: " + LocalDateTime.now());
            writer.newLine();
            writer.write("Total Units: " + safeCount);
            writer.newLine();
            writer.write("-----------------------------------");
            writer.newLine();

            for (int i = 0; i < safeCount; i++) {
                Property unit = units[i];
                if (unit == null) {
                    continue;
                }
                totalMonthlyRent += unit.getMonthlyRent();
                writer.write((i + 1) + ". " + unit.getSummary());
                writer.newLine();

                PaymentRecord[] payments = unit.getPayments();
                int pCount = unit.getPaymentCount();
                for (int j = 0; j < pCount; j++) {
                    PaymentRecord rec = payments[j];
                    if (rec != null) {
                        writer.write("   - " + rec.getBillingMonth()
                                + " | RM " + String.format("%.2f", rec.getAmount())
                                + " | " + rec.getStatus());
                        writer.newLine();
                    }
                }
            }

            writer.write("-----------------------------------");
            writer.newLine();
            writer.write("Total Monthly Rent Expected: RM " + String.format("%.2f", totalMonthlyRent));
            writer.newLine();
        }
    }

    private Property createPropertyByType(String type, String unitId, String password, double rent, String tenantName) {
        if ("Shop".equalsIgnoreCase(type)) {
            return new Shop(unitId, password, rent, tenantName);
        }
        if ("Office".equalsIgnoreCase(type)) {
            return new Office(unitId, password, rent, tenantName);
        }
        return new House(unitId, password, rent, tenantName);
    }
    
    private String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\r", " ").replace("\n", " ").trim();
    }
}