package my.um.wix1002.rentTracker;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class FileStorage {
    private static final String DATA_FILE = "rent_data.txt";
    private static final String RECEIPTS_DIR = "receipts";

    private final File dataFile = new File(DATA_FILE);
    private final File receiptsDir = new File(RECEIPTS_DIR);

    public FileStorage() {
        receiptsDir.mkdirs();
    }

    public void save(RentalManager manager) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(dataFile.toPath(), StandardCharsets.UTF_8)) {
            for (int i = 0; i < manager.getUnitCount(); i++) {
                Property unit = manager.getUnitAt(i);
                writer.write("UNIT|" + clean(unit.getPropertyType()) + "|" + clean(unit.getUnitId()) + "|" + clean(unit.getPassword())
                        + "|" + unit.getMonthlyRent() + "|" + clean(unit.getTenantName()));
                writer.newLine();
                for (int j = 0; j < unit.getPaymentCount(); j++) {
                    PaymentRecord record = unit.getPaymentAt(j);
                    writer.write("PAYMENT|" + clean(record.getBillingMonth()) + "|" + record.getAmount() + "|" + clean(record.getStatus())
                            + "|" + clean(record.getReceiptPath()) + "|" + clean(record.getNote()));
                    writer.newLine();
                }
            }
        }
    }

    public void load(RentalManager manager) throws IOException {
        if (!dataFile.isFile()) {
            return;
        }
        Property current = null;
        try (BufferedReader reader = Files.newBufferedReader(dataFile.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split("\\|", -1);
                if (parts.length < 6) {
                    continue;
                }
                if (parts[0].equals("UNIT")) {
                    current = readUnit(manager, parts);
                } else if (parts[0].equals("PAYMENT") && current != null) {
                    readPayment(current, parts);
                }
            }
        }
    }

    public String saveReceipt(File source, String unitId) throws IOException {
        receiptsDir.mkdirs();
        String name = ("unit_" + unitId + "_" + System.currentTimeMillis() + "_" + source.getName()).replaceAll("[^A-Za-z0-9._-]", "_");
        Files.copy(source.toPath(), new File(receiptsDir, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
        return RECEIPTS_DIR + "/" + name;
    }

    public File findReceipt(String receiptPath) {
        return new File(receiptPath);
    }

    private Property readUnit(RentalManager manager, String[] parts) {
        try {
            Property unit = RentalManager.createUnit(parts[1], parts[2], parts[3], Double.parseDouble(parts[4]), parts[5]);
            manager.addUnit(unit);
            return unit;
        } catch (NumberFormatException | DuplicateUnitException | StorageFullException ex) {
            return null;
        }
    }

    private void readPayment(Property unit, String[] parts) {
        try {
            unit.addPayment(new PaymentRecord(parts[1], Double.parseDouble(parts[2]), parts[3], parts[4], parts[5]));
        } catch (IllegalArgumentException ex) {
            // malformed payment line is skipped
        }
    }

    private String clean(String value) {
        return value == null ? "" : value.replace("|", "/").replace("\r", " ").replace("\n", " ").trim();
    }
}