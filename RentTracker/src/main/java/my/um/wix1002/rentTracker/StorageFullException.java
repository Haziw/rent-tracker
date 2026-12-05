package my.um.wix1002.rentTracker;

/**
 * Custom exception thrown when fixed-size array storage reaches its maximum limit.
 */
public class StorageFullException extends Exception {

    public StorageFullException() {
        super("Rent Tracker Error: Array storage capacity is full. Cannot add more records.");
    }

    public StorageFullException(String targetName, int maxCapacity) {
        super("Rent Tracker Error: Storage limit (" + maxCapacity + ") reached for "
                + (targetName == null || targetName.trim().isEmpty() ? "records" : targetName.trim()) + ".");
    }
}