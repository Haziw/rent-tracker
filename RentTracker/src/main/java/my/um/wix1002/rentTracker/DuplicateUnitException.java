package my.um.wix1002.rentTracker;

/**
 * Custom exception thrown when a duplicate rental unit ID is detected.
 */
public class DuplicateUnitException extends Exception {

    public DuplicateUnitException() {
        super("Rent Tracker Error: Duplicate unit ID is not allowed.");
    }

    public DuplicateUnitException(String unitId) {
        super("Rent Tracker Error: Unit '" + (unitId == null ? "" : unitId.trim()) + "' already exists in the system.");
    }
}