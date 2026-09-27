package notification.service;

import java.time.LocalDateTime;
import java.util.List;

import common.constants.FileConstants;
import common.session.SessionManager;
import notification.model.Notification;
import notification.repository.NotificationRepository;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;
import shared.validation.Validator;

/**
 * Sends notifications to users and reads their inbox.
 */
public class NotificationService {
    private final NotificationRepository notificationRepository = new NotificationRepository();
    private final UserRepository userRepository = new UserRepository();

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
        return save(recipientUserId, type, message);
    }

    /**
     * Sends the same notification to every admin.
     * Unlike send, nobody has to be logged in, because a patient registering
     * from the login screen has no session yet.
     * @param type The kind of notification, such as ACCOUNT.
     * @param message The text to show them.
     */
    public void sendToAdmins(String type, String message) {
        for (User admin : userRepository.findByRole("ADMIN")) {
            if (!hasUnread(admin.getUserID(), message)) {
                save(admin.getUserID(), type, message);
            }
        }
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
     * Counts the notifications a user has not read yet.
     * @param userId The user whose inbox to check.
     * @return How many are still unread.
     */
    public int countUnread(String userId) {
        int count = 0;
        for (Notification notification : getInbox(userId)) {
            if (!notification.isRead()) {
                count++;
            }
        }
        return count;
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

    // stops the login screen's Forgot Password from filling an admin's inbox with the same request
    private boolean hasUnread(String userId, String message) {
        for (Notification notification : notificationRepository.findByRecipient(userId)) {
            if (!notification.isRead() && notification.getMessage().equals(message)) {
                return true;
            }
        }
        return false;
    }

    private Notification save(String recipientUserId, String type, String message) {
        if (Validator.isEmpty(recipientUserId) || Validator.isEmpty(type) || Validator.isEmpty(message)) {
            throw new IllegalArgumentException("Recipient, type and message are required.");
        }

        String id = CreateNewID.newID(FileConstants.NOTIFICATIONS_FILE, "N");
        String timestamp = LocalDateTime.now().toString();

        Notification notification = new Notification(id, recipientUserId, type, message, timestamp, false);
        notificationRepository.saveNotification(notification);
        return notification;
    }
}
