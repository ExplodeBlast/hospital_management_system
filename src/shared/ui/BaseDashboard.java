package shared.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.UIManager;

import audit.service.AuditService;
import auth.ui.LoginFrame;
import common.session.SessionManager;
import notification.service.NotificationService;
import notification.ui.NotificationFrame;

import javax.swing.JLabel;
import javax.swing.JOptionPane;

import shared.model.User;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.HashSet;
import java.util.Set;

public abstract class BaseDashboard extends JFrame {

    protected final User user; // only accessible to subclasses
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private JLabel welcomeLabel;
    private JButton homeButton;
    private JButton notificationButton;
    private String homePageName; // set to whichever page name is registered first
    private final Set<String> pageNames = new HashSet<>();
    
    public BaseDashboard(User user) {
        super(user.getDashboardTitle());
        this.user = user;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        add(pages, BorderLayout.CENTER);
    }    

    /**
     * Re-renders the header from the shared user object. Call this after the
     * profile is edited so the name shown in the header updates everywhere.
     */
    public void refreshHeader() {
        welcomeLabel.setText("<html>Welcome, " + user.getFullName() +
                             "<br>User Role: " + user.getRole() + "</html>");
        welcomeLabel.revalidate();
        welcomeLabel.repaint();
    }

    protected void addPage(String name, JPanel page) {
        pages.add(page, name);
        pageNames.add(name);
    }

    /** Registers a page and marks it as the one "Back to Dashboard" returns to. */
    protected void addHomePage(String name, JPanel page) {
        homePageName = name;
        addPage(name, page);
    }

    /**
     * Brings a registered page to the front.
     * CardLayout silently ignores a name it does not know, which would leave
     * the user on the current page with the header updated as if they had
     * moved - so an unregistered name fails loudly instead.
     * @param name The name the page was registered under.
     * @throws IllegalArgumentException if no page is registered under that name.
     */
    protected void showPage(String name) {
        if (!pageNames.contains(name)) {
            throw new IllegalArgumentException("No page is registered as \"" + name + "\". Registered pages: " + pageNames);
        }
        cards.show(pages, name);
        homeButton.setVisible(!name.equals(homePageName));
    }

    private JPanel buildHeader() {
        // Left: welcome message
        welcomeLabel = new JLabel("<html>Welcome, " + user.getFullName() +
                                        "<br>User Role: " + user.getRole() + "</html>");

        // Right: buttons
        homeButton = new JButton("Back to Dashboard");
        notificationButton = new JButton("Notifications");
        refreshUnreadCount();
        JButton logoutButton = new JButton("Logout");
        JButton profileButton = new JButton("Profile");

        homeButton.addActionListener(e -> showPage(homePageName));
        notificationButton.addActionListener(e -> onNotification());
        logoutButton.addActionListener(e -> onLogout());
        profileButton.addActionListener(e -> onProfile());

        // Header layout: welcome on left, buttons on right
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        headerPanel.add(welcomeLabel, BorderLayout.WEST);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.add(homeButton);
        buttonPanel.add(notificationButton);
        buttonPanel.add(logoutButton);
        buttonPanel.add(profileButton);
        headerPanel.add(buttonPanel, BorderLayout.EAST);

        return headerPanel;
    }

    private void onNotification() {
        new NotificationFrame(this, user.getUserID()).setVisible(true);
        refreshUnreadCount();
    }

    private void refreshUnreadCount() {
        int unread = new NotificationService().countUnread(user.getUserID());
        if (unread > 0) {
            notificationButton.setText("Notifications (" + unread + ")");
            notificationButton.setForeground(Color.RED);
        } else {
            notificationButton.setText("Notifications");
            notificationButton.setForeground(UIManager.getColor("Button.foreground"));
        }
    }

    private void onLogout() {
        int option = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (option == JOptionPane.YES_OPTION) {
            new AuditService().logActivity(SessionManager.getCurrentUser(), "User logged out.");
            SessionManager.logout();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    private void onProfile() {
        new ProfilePanel(this, user).setVisible(true);
    }
}
