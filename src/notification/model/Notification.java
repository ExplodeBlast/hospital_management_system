package notification.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A message sent to one user, as stored in notifications.txt.
 */
public class Notification {

    //notificationId TEXT · recipientUserId TEXT · type TEXT · message TEXT · timestamp TIMESTAMP · read BOOLEAN
    private String notificationId;
    private String recipientUserId;
    private String type;
    private String message;
    private String timestamp;
    private boolean read;

    /**
     * Creates a notification.
     * @param notificationId The notification's unique ID.
     * @param recipientUserId The user being notified.
     * @param type The kind of notification, such as APPOINTMENT.
     * @param message The text shown to the user.
     * @param timestamp When it was sent.
     * @param read Whether the user has opened it.
     */
    public Notification(String notificationId, String recipientUserId, String type, String message, String timestamp, boolean read) {
        this.notificationId = notificationId;
        this.recipientUserId = recipientUserId;
        this.type = type;
        this.message = message;
        this.timestamp = timestamp;
        this.read = read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public String getNotificationId() { return notificationId; }
    public String getRecipientUserId() { return recipientUserId; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public String getTimestamp() { return timestamp; }
    public boolean isRead() { return read; }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,        // notificationId
        ColumnType.TEXT,        // recipientUserId
        ColumnType.TEXT,        // type
        ColumnType.TEXT,        // message
        ColumnType.TIMESTAMP,   // timestamp
        ColumnType.BOOLEAN      // read
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a Notification from a line of text.
     * The expected format is:
     * notificationId|recipientUserId|type|message|timestamp|read
     * Anything other than "true" in the read column is treated as unread.
     * @param line The line of text representing a notification.
     * @return A Notification, or null if the line does not have exactly 6 fields.
     */
    public static Notification fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new Notification(f[0], f[1], f[2], f[3], f[4], Boolean.parseBoolean(f[5]));
    }

    /**
     * Converts the Notification object into a line of text suitable for saving to a file.
     * The format is:
     * notificationId|recipientUserId|type|message|timestamp|read
     * @return the line of text representing the notification
     */
    public String toLine() {
        return FileManager.joinLine(notificationId, recipientUserId, type, message, timestamp, String.valueOf(read));
    }
}
