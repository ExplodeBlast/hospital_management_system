package notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import notification.model.Notification;
import common.constants.FileConstants;
import common.session.SessionManager;
import shared.model.User;

/**
 * Functional tests: drive the real NotificationService the way the
 * NotificationFrame UI would (send, then open the inbox, then mark as read),
 * and check the outcome a user would see. No mocks - runs against
 * data/notifications.txt under test-sandbox/.
 */
class NotificationServiceFunctionalTest {

    private static final Path NOTIFICATIONS_FILE = Path.of(FileConstants.NOTIFICATIONS_FILE);

    @BeforeEach
    void resetNotificationsFile() throws IOException {
        Files.deleteIfExists(NOTIFICATIONS_FILE);
    }

    @AfterEach
    void logOut() {
        SessionManager.logout();
    }

    private static void logIn(String userId) {
        SessionManager.setCurrentUser(User.create(userId, "user" + userId, "x", "Test User", "M",
                "0123456789", userId.toLowerCase() + "@mail.com", "PATIENT"));
    }

    @Test
    void sentNotificationAppearsUnreadInRecipientInbox() {
        logIn("U001");
        NotificationService notificationService = new NotificationService();

        notificationService.send("U001", "APPOINTMENT", "Your appointment is confirmed for 10:00 AM.");

        List<Notification> inbox = notificationService.getInbox("U001");

        assertEquals(1, inbox.size(), "The recipient's inbox should contain the notification just sent");
        assertFalse(inbox.get(0).isRead(), "A freshly sent notification should start unread");
        assertEquals("APPOINTMENT", inbox.get(0).getType());
    }

    @Test
    void markingANotificationAsReadIsReflectedNextTimeInboxIsOpened() {
        logIn("U002");
        NotificationService notificationService = new NotificationService();
        notificationService.send("U002", "SYSTEM", "Password changed successfully.");

        Notification unread = notificationService.getInbox("U002").get(0);
        boolean updated = notificationService.markAsRead(unread);
        assertTrue(updated, "markAsRead should report success for a notification that exists");

        Notification reopened = notificationService.getInbox("U002").get(0);
        assertTrue(reopened.isRead(), "Re-opening the inbox should show the notification as read");
    }

    @Test
    void inboxOnlyShowsNotificationsForThatRecipient() {
        logIn("U003");
        NotificationService notificationService = new NotificationService();
        notificationService.send("U003", "SYSTEM", "Message for user three.");
        notificationService.send("U004", "SYSTEM", "Message for user four.");

        List<Notification> inboxForUserThree = notificationService.getInbox("U003");

        assertEquals(1, inboxForUserThree.size());
        Optional<Notification> leaked = inboxForUserThree.stream()
                .filter(n -> n.getRecipientUserId().equals("U004"))
                .findAny();
        assertTrue(leaked.isEmpty(), "A user must never see another user's notifications");
    }

    @Test
    void blankNotificationsAreRefused() throws IOException {
        logIn("U001");
        NotificationService notificationService = new NotificationService();

        assertThrows(IllegalArgumentException.class, () -> notificationService.send("U003", "", ""));
        assertThrows(IllegalArgumentException.class, () -> notificationService.send("U003", "  ", "   "));
        assertThrows(IllegalArgumentException.class, () -> notificationService.send(" ", "SYSTEM", "Hello"));
        assertFalse(Files.exists(NOTIFICATIONS_FILE) && !Files.readAllLines(NOTIFICATIONS_FILE).isEmpty());
    }

    @Test
    void sendingNeedsSomeoneLoggedIn() {
        NotificationService notificationService = new NotificationService();

        assertThrows(SecurityException.class, () -> notificationService.send("U003", "SYSTEM", "Hello"));
    }

    @Test
    void aUserCannotReadOrMarkAnotherUsersNotifications() {
        logIn("U003");
        NotificationService notificationService = new NotificationService();
        notificationService.send("U004", "SYSTEM", "Message for user four.");

        assertThrows(SecurityException.class, () -> notificationService.getInbox("U004"));

        logIn("U004");
        Notification forFour = notificationService.getInbox("U004").get(0);
        logIn("U003");
        assertThrows(SecurityException.class, () -> notificationService.markAsRead(forFour));
    }

    @Test
    void unreadCountDropsWhenOneIsReadAndStaysPrivate() {
        logIn("U001");
        NotificationService notificationService = new NotificationService();
        notificationService.send("U001", "SYSTEM", "First.");
        notificationService.send("U001", "SYSTEM", "Second.");
        notificationService.send("U002", "SYSTEM", "For user two.");

        assertEquals(2, notificationService.countUnread("U001"));
        notificationService.markAsRead(notificationService.getInbox("U001").get(0));
        assertEquals(1, notificationService.countUnread("U001"));
        assertThrows(SecurityException.class, () -> notificationService.countUnread("U002"));

        logIn("U002");
        assertEquals(1, notificationService.countUnread("U002"));
    }
}
