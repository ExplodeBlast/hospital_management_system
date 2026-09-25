package notification.service;

import java.time.LocalDateTime;
import java.util.List;

import common.constants.FileConstants;
import common.session.SessionManager;
import notification.model.Notification;
import notification.repository.NotificationRepository;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

/**
 * Sends notifications to users and reads their inbox.
 */
public class NotificationService {
    private final NotificationRepository notificationRepository = new NotificationRepository();

    /**
     * Sends a notification and saves it.
     * The ID and timestamp are generated here, and it starts out unread.
     * @param recipientUserId The user to notify.
     * @param type The kind of notification, such as APPOINTMENT.
     * @param message The text to show them.
     * @return The notification that was saved.
     */
    public Notification send (String recipientUserId, String type, String message) {
        SessionManager.requireRole(User.ROLES);
        if (Validator.isEmpty(recipientUserId) || Validator.isEmpty(type) || Validator.isEmpty(message)) {
            throw new IllegalArgumentException("Recipient, type and message are required.");
        }

        String id = CreateNewID.newID(FileConstants.NOTIFICATIONS_FILE, "N");
        String timestamp = LocalDateTime.now().toString();

        Notification notification = new Notification(id, recipientUserId, type, message, timestamp, false);
        notificationRepository.saveNotification(notification);
        return notification;
    }

    /**
     * Returns every notification sent to a user.
     * @param userId The user whose inbox to read.
     * @return That user's notifications, empty if they have none.
     */
    public List<Notification> getInbox(String userId) {
        requireOwner(userId);
        return notificationRepository.findByRecipient(userId);
    }

    /**
     * Marks a notification as read.
     * @param notification The notification the user opened.
     * @return true if the change was saved.
     */
    public boolean markAsRead(Notification notification) {
        requireOwner(notification.getRecipientUserId());
        return notificationRepository.markAsRead(notification);
    }

    private void requireOwner(String userId) {
        User user = SessionManager.requireRole(User.ROLES);
        if (!user.getUserID().equals(userId)) {
            throw new SecurityException("You can only read your own notifications.");
        }
    }
}
