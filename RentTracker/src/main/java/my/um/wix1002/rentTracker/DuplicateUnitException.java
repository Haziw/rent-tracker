package my.um.wix1002.rentTracker;

public class DuplicateUnitException extends Exception {
    public DuplicateUnitException(String message) {
        super(message); // Hantar mesej ke parent class Exception
    }
}
