package my.um.wix1002.rentTracker;

public class DuplicateUnitException extends Exception {

    public DuplicateUnitException(String unitId) {
        super("Unit " + unitId + " already exists.");
    }
}