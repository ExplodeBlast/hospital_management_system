package notification.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import notification.model.Notification;

/**
 * Reads and writes notifications.txt.
 */
public class NotificationRepository {
    private static final String FilePath = FileConstants.NOTIFICATIONS_FILE;

    /**
     * Adds a notification to the file.
     * @param n The notification to save.
     * @return true if it was written.
     */
    public boolean saveNotification(Notification n) {
        return FileManager.addLine(FilePath, n.toLine());
    }

    /**
     * Replaces one notification line with another.
     * @param oldNotificationData The line to replace.
     * @param newNotificationData The line to put in its place.
     * @return true if the old line was found and replaced.
     */
    public boolean updateNotification(String oldNotificationData, String newNotificationData) {
        return FileManager.editLine(FilePath, oldNotificationData, newNotificationData);
    }

    /**
     * Marks a notification as read and saves the change.
     * The passed object is modified, so its read flag is true afterwards
     * whether or not the write succeeded.
     * @param notification The notification the user opened.
     * @return true if the change was written to the file.
     */
    public boolean markAsRead(Notification notification) {
        String oldData = notification.toLine();
        notification.setRead(true);
        String newData = notification.toLine();
        return FileManager.editLine(FilePath, oldData, newData);
    }

    /**
     * Finds every notification sent to a user.
     * Malformed lines are skipped rather than failing the whole read.
     * @param userId The recipient to look for.
     * @return That user's notifications, empty if they have none.
     */
    public List<Notification> findByRecipient(String userId) {
        List<Notification> result = new ArrayList<>();

        for (String line : FileManager.readLines(FilePath)) {
            Notification notification = Notification.fromLine(line);
            if (notification == null) continue; // skip a malformed row rather than crash
            if (notification.getRecipientUserId().equals(userId)) {
                result.add(notification);
            }
        }
        return result;
    }
}
