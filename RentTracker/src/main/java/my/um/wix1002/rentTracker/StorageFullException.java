package my.um.wix1002.rentTracker;

public class StorageFullException extends Exception {

    public StorageFullException(String target) {
        super("Cannot add more " + target + ": storage is full.");
    }
}