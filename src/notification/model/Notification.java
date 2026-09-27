package notification.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Notification {

    private String notificationId;
    private String recipientUserId;
    private String type;
    private String message;
    private String timestamp;
    private boolean read;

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

    public static Notification fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new Notification(f[0], f[1], f[2], f[3], f[4], Boolean.parseBoolean(f[5]));
    }

    public String toLine() {
        return FileManager.joinLine(notificationId, recipientUserId, type, message, timestamp, String.valueOf(read));
    }
}
