package my.um.wix1002.rentTracker;

/**
 * Thrown when the AI service cannot be reached or is not configured.
 */
public class AIServiceException extends Exception {

    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}