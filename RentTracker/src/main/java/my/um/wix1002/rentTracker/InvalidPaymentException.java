package my.um.wix1002.rentTracker;

/**
 * Custom exception thrown when payment input, billing month, or verification state is invalid.
 */
public class InvalidPaymentException extends Exception {

    public InvalidPaymentException() {
        super("Rent Tracker Error: Invalid rental payment details provided.");
    }

    public InvalidPaymentException(String reason) {
        super("Rent Tracker Error: Payment rejected - " + (reason == null || reason.trim().isEmpty()
                ? "invalid amount, month format, or duplicate entry." : reason.trim()));
    }
}