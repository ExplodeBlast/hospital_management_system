package auth.ui;

import auth.service.AuthenticationService;
import common.session.SessionManager;
import shared.model.User;

import javax.swing.*;

import audit.service.AuditService;

import java.awt.*;

/**
 * The login window, and the first thing the user sees.
 */
public class LoginFrame extends JFrame {

    private final JTextField userIdField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final AuthenticationService authService = new AuthenticationService();

    /**
     * Builds the login window.
     */
    public LoginFrame() {
        super("Hospital Management System - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);
        setResizable(false);

        add(buildContent());
    }

    private JPanel buildContent() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel titleLabel = new JLabel("Hospital Management System");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        panel.add(titleLabel, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        gbc.gridx = 0;
        panel.add(new JLabel("User ID or Username:"), gbc);
        gbc.gridx = 1;
        panel.add(userIdField, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        JButton loginButton = new JButton("Login");
        loginButton.addActionListener(e -> onLogin());

        JButton registerButton = new JButton("Register");
        registerButton.addActionListener(e -> onRegister());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);

        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        panel.add(buttonPanel, gbc);

        return panel;
    }

    private void onLogin() {
        String userId = userIdField.getText().trim();
        char[] password = passwordField.getPassword();

        User user;
        try {
            user = authService.login(userId, password);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Could not read the user list. Please try again.\n" + e.getMessage(),
                                        "Login Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (user == null) {
            JOptionPane.showMessageDialog(this, "Invalid user ID, username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            passwordField.setText("");
            return;
        }

        SessionManager.setCurrentUser(user);

        boolean opened;
        try {
            opened = DashboardRouter.open(user);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Your dashboard could not be opened because some data could not be loaded.\n"
                                        + e.getMessage(), "Login Failed", JOptionPane.ERROR_MESSAGE);
            SessionManager.logout();
            return;
        }
        if (!opened) {
            JOptionPane.showMessageDialog(this, "Unknown role: " + user.getRole(),
                                        "Login Failed", JOptionPane.ERROR_MESSAGE);
            SessionManager.logout();
            return;
        }
        new AuditService().logActivity(user, "User logged in.");
        dispose();
    }

    private void onRegister() {
        new RegisterFrame(this).setVisible(true);
    }
}
