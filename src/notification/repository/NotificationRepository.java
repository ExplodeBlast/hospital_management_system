package notification.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import notification.model.Notification;

public class NotificationRepository {
    private static final String FilePath = FileConstants.NOTIFICATIONS_FILE;

    public boolean saveNotification(Notification n) {
        return FileManager.addLine(FilePath, n.toLine());
    }

    public boolean updateNotification(String oldNotificationData, String newNotificationData) {
        return FileManager.editLine(FilePath, oldNotificationData, newNotificationData);
    }

    public boolean markAsRead(Notification notification) {
        String oldData = notification.toLine();
        notification.setRead(true);
        String newData = notification.toLine();
        return FileManager.editLine(FilePath, oldData, newData);
    }

    public List<Notification> findByRecipient(String userId) {
        List<Notification> result = new ArrayList<>();

        for (String line : FileManager.readLines(FilePath)) {
            Notification notification = Notification.fromLine(line);
            if (notification == null) continue;
            if (notification.getRecipientUserId().equals(userId)) {
                result.add(notification);
            }
        }
        return result;
    }
}
