package notification.ui;

import notification.model.Notification;
import notification.service.NotificationService;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class NotificationFrame extends JDialog {

    private final NotificationService notificationService = new NotificationService();
    private final String userId;

    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> notificationList = new JList<>(listModel);
    private List<Notification> notifications;

    public NotificationFrame(JFrame parent, String userId) {
        super(parent, "Notifications", true);
        this.userId = userId;

        setSize(420, 400);
        setLocationRelativeTo(parent);
        add(buildContent());
        loadNotifications();
    }

    private JPanel buildContent() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(new JScrollPane(notificationList), BorderLayout.CENTER);

        JButton markReadButton = new JButton("Mark as Read");
        markReadButton.addActionListener(e -> onMarkAsRead());

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> loadNotifications());

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(markReadButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(closeButton);
        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    private void loadNotifications() {
        notifications = notificationService.getInbox(userId);
        listModel.clear();

        for (Notification n : notifications) {
            String status = n.isRead() ? "" : "[UNREAD] ";
            listModel.addElement(status + n.getMessage() + "   (" + n.getTimestamp() + ")");
        }
    }

    private void onMarkAsRead() {
        int index = notificationList.getSelectedIndex();
        if (index == -1) {
            JOptionPane.showMessageDialog(this, "Select a notification first.");
            return;
        }

        Notification selected = notifications.get(index);
        notificationService.markAsRead(selected);
        loadNotifications();
    }
}
