package my.um.wix1002.rentTracker;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

public class RentalManager {
    public static final int MAX_UNITS = 100;

    private final Property[] units = new Property[MAX_UNITS];
    private int unitCount = 0;

    public static Property createUnit(String type, String unitId, String password, double monthlyRent, String tenantName) {
        if ("Shop".equalsIgnoreCase(type)) {
            return new Shop(unitId, password, monthlyRent, tenantName);
        }
        if ("Office".equalsIgnoreCase(type)) {
            return new Office(unitId, password, monthlyRent, tenantName);
        }
        return new House(unitId, password, monthlyRent, tenantName);
    }

    public int getUnitCount() {
        return unitCount;
    }

    public Property getUnitAt(int index) {
        return (index < 0 || index >= unitCount) ? null : units[index];
    }

    public Property findUnit(String unitId) {
        if (unitId == null) {
            return null;
        }
        String target = unitId.trim();
        for (int i = 0; i < unitCount; i++) {
            if (units[i].getUnitId().equalsIgnoreCase(target)) {
                return units[i];
            }
        }
        return null;
    }

    public void addUnit(Property unit) throws DuplicateUnitException, StorageFullException {
        if (findUnit(unit.getUnitId()) != null) {
            throw new DuplicateUnitException(unit.getUnitId());
        }
        if (unitCount >= MAX_UNITS) {
            throw new StorageFullException("rental units");
        }
        units[unitCount] = unit;
        unitCount++;
    }

    public boolean removeUnit(String unitId) {
        Property unit = findUnit(unitId);
        if (unit == null) {
            return false;
        }
        int index = 0;
        while (units[index] != unit) {
            index++;
        }
        for (int i = index; i < unitCount - 1; i++) {
            units[i] = units[i + 1];
        }
        unitCount--;
        units[unitCount] = null;
        return true;
    }

    public Property login(String unitId, String password) {
        Property unit = findUnit(unitId);
        return (unit != null && unit.matchesPassword(password)) ? unit : null;
    }

    public PaymentRecord findPayment(Property unit, String billingMonth) {
        if (unit == null || billingMonth == null) {
            return null;
        }
        String target = billingMonth.trim();
        for (int i = 0; i < unit.getPaymentCount(); i++) {
            PaymentRecord record = unit.getPaymentAt(i);
            if (record.getBillingMonth().equals(target)) {
                return record;
            }
        }
        return null;
    }

    public String[] findUnpaidMonths(Property unit) {
        if (unit == null) {
            return new String[0];
        }
        YearMonth current = YearMonth.now();
        YearMonth start = current;
        for (int i = 0; i < unit.getPaymentCount(); i++) {
            try {
                YearMonth month = YearMonth.parse(unit.getPaymentAt(i).getBillingMonth());
                if (month.isBefore(start)) {
                    start = month;
                }
            } catch (DateTimeParseException ex) {
                continue;
            }
        }
        int span = (int) ChronoUnit.MONTHS.between(start, current) + 1;
        String[] found = new String[span];
        int count = 0;
        for (int i = 0; i < span; i++) {
            String month = start.plusMonths(i).toString();
            if (findPayment(unit, month) == null) {
                found[count] = month;
                count++;
            }
        }
        return trim(found, count);
    }

    public String[] findPendingMonths(Property unit) {
        if (unit == null) {
            return new String[0];
        }
        String[] found = new String[unit.getPaymentCount()];
        int count = 0;
        for (int i = 0; i < unit.getPaymentCount(); i++) {
            PaymentRecord record = unit.getPaymentAt(i);
            if (PaymentRecord.STATUS_PENDING.equals(record.getStatus())) {
                found[count] = record.getBillingMonth();
                count++;
            }
        }
        return trim(found, count);
    }

    private String[] trim(String[] items, int count) {
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = items[i];
        }
        return result;
    }

    public void submitPayment(String unitId, String billingMonth, double amount, String receiptPath) throws InvalidPaymentException, StorageFullException {
        Property unit = findUnit(unitId);
        if (unit == null) {
            throw new InvalidPaymentException("Unit not found: " + unitId);
        }
        String month = billingMonth == null ? "" : billingMonth.trim();
        if (!month.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new InvalidPaymentException("Month must use the YYYY-MM format.");
        }
        if (amount <= 0) {
            throw new InvalidPaymentException("Amount must be greater than 0.");
        }
        if (findPayment(unit, month) != null) {
            throw new InvalidPaymentException("A payment for " + month + " already exists for Unit " + unit.getUnitId() + ".");
        }
        PaymentRecord record = new PaymentRecord(month, amount, PaymentRecord.STATUS_PENDING, receiptPath, "Submitted via Rent Tracker");
        if (!unit.addPayment(record)) {
            throw new StorageFullException("payment records");
        }
    }

    public void verifyPayment(String unitId, String billingMonth) throws InvalidPaymentException {
        PaymentRecord record = findPayment(findUnit(unitId), billingMonth);
        if (record == null) {
            throw new InvalidPaymentException("No payment found for " + billingMonth + ".");
        }
        record.markVerified();
    }
}