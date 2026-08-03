package common.utils;

/**
 * Thrown when a data file cannot be read or written.
 * Unchecked, because a failure here means the app cannot continue anyway.
 */
public class FileOperationException extends RuntimeException {
    /**
     * Creates the exception.
     * @param message What went wrong, including the file path.
     * @param cause The original IO error.
     */
    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}