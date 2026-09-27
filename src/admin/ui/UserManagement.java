package admin.ui;

import java.awt.BorderLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import admin.service.UserService;
import shared.model.User;
import shared.ui.BaseDashboard;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;

public class UserManagement extends JPanel {
    private final UserService userService = new UserService();
    private final CrudTablePanel crudTablePanel;

    JTextField UsernameField = new JTextField();
    JPasswordField PasswordField = new JPasswordField();
    JTextField FullNameField = new JTextField();
    JTextField PhoneField = new JTextField();
    JTextField EmailField = new JTextField();
    JTextField RateField = new JTextField();
    private final String[] ROLES = User.ROLES;
    private final String[] GENDERS = User.GENDERS;
    JComboBox<String> GenderComboBox = new JComboBox<>(GENDERS);
    JComboBox<String> RoleComboBox = new JComboBox<>(ROLES);

    public UserManagement(User user) {
        setLayout(new BorderLayout());

        RoleComboBox.addActionListener(e -> RateField.setEnabled("DOCTOR".equals(RoleComboBox.getSelectedItem())));

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Username", "Full Name", "Gender", "Phone", "Email", "Role"},
            this::loadRows,
            this::addUserPanel,
            this::editUser,
            this::deleteUser
        );
        crudTablePanel.addRowButton("Reset Password", this::resetPassword);
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        List<Object[]> rows = new ArrayList<>();
        for (User u : userService.getAllUsers()) {
            rows.add(new Object[]{
                u.getUserID(),
                u.getUsername(),
                u.getFullName(),
                u.getGender(),
                u.getPhone(),
                u.getEmail(),
                u.getRole()
            });
        }
        return rows;
    }

    private void editUser(String userId) {
        final User userToEdit = userService.getUser(userId);
        // The table is only reloaded on refresh, so the selected row may name a
        // user who has since been removed from the file.
        if (userToEdit == null) {
            UiHelpers.error(this, "Not Found", "That user no longer exists.");
            crudTablePanel.refresh();
            return;
        }
        final JPanel formPanel = formPanel(false);
        UsernameField.setText(userToEdit.getUsername());
        FullNameField.setText(userToEdit.getFullName());
        GenderComboBox.setSelectedItem(userToEdit.getGender());
        PhoneField.setText(userToEdit.getPhone());
        EmailField.setText(userToEdit.getEmail());
        RoleComboBox.setSelectedItem(userToEdit.getRole());
        RoleComboBox.setEnabled(false); // Disable role change for now, only allow editing other fields

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit User", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            try {
                if (!userService.updateUser(userId, UsernameField.getText(), FullNameField.getText(),
                        (String) GenderComboBox.getSelectedItem(), PhoneField.getText(), EmailField.getText())) {
                    UiHelpers.error(this, "Update Failed", "Failed to update user: " + userId);
                    crudTablePanel.refresh();
                    return;
                }
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            Window window = SwingUtilities.getWindowAncestor(this);
            if (window instanceof BaseDashboard) {
                ((BaseDashboard) window).refreshHeader();
            }
            JOptionPane.showMessageDialog(this, "User details updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }

    private void resetPassword(String userId) {
        int result = JOptionPane.showConfirmDialog(this, "Reset the password of user " + userId + "?",
                "Reset Password", JOptionPane.YES_NO_OPTION);
        if (result != JOptionPane.YES_OPTION) return;

        String temporaryPassword;
        try {
            temporaryPassword = userService.resetPassword(userId);
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelpers.error(this, "Cannot Reset", e.getMessage());
            return;
        }
        if (temporaryPassword == null) {
            UiHelpers.error(this, "Reset Failed", "Failed to reset the password of user: " + userId);
            return;
        }

        JTextField passwordField = new JTextField(temporaryPassword);
        passwordField.setEditable(false);
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(new JLabel("Give this temporary password to " + userId + ":"));
        panel.add(passwordField);
        panel.add(new JLabel("They will have to set a new one at their next login."));
        JOptionPane.showMessageDialog(this, panel, "Password Reset", JOptionPane.INFORMATION_MESSAGE);
    }

    public void deleteUser(String[] userIds) {
        try {
            if (!userService.deleteUsers(userIds)) {
                UiHelpers.error(this, "Delete Failed", "Some users could not be deleted.");
            }
        } catch (IllegalArgumentException | SecurityException e) {
            UiHelpers.error(this, "Cannot Delete", e.getMessage());
        }
        crudTablePanel.refresh();
    }

    public JPanel formPanel(boolean newUser) {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Username:"));
        formPanel.add(UsernameField);
        if (newUser) {
            formPanel.add(new JLabel("Initial Password:"));
            formPanel.add(PasswordField);
        }
        formPanel.add(new JLabel("Full Name:"));
        formPanel.add(FullNameField);
        formPanel.add(new JLabel("Gender:"));
        formPanel.add(GenderComboBox);
        formPanel.add(new JLabel("Phone:"));
        formPanel.add(PhoneField);
        formPanel.add(new JLabel("Email:"));
        formPanel.add(EmailField);
        formPanel.add(new JLabel("Role:"));
        formPanel.add(RoleComboBox);
        if (newUser) {
            formPanel.add(new JLabel("Consultation Rate (doctors only):"));
            formPanel.add(RateField);
        }
        return formPanel;
    }

    public void addUserPanel() {
        // Reset the shared form fields in case editUser() left stale data/state behind
        UsernameField.setText("");
        PasswordField.setText("");
        FullNameField.setText("");
        PhoneField.setText("");
        EmailField.setText("");
        RateField.setText("");
        GenderComboBox.setSelectedIndex(0);
        RoleComboBox.setSelectedIndex(0);
        RoleComboBox.setEnabled(true);
        RateField.setEnabled("DOCTOR".equals(RoleComboBox.getSelectedItem()));

        final JPanel formPanel = formPanel(true);
        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add User", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) break;

            User newUser;
            try {
                newUser = userService.addUser(UsernameField.getText(), new String(PasswordField.getPassword()),
                        FullNameField.getText(), (String) GenderComboBox.getSelectedItem(), PhoneField.getText(),
                        EmailField.getText(), (String) RoleComboBox.getSelectedItem(), RateField.getText());
            } catch (IllegalArgumentException | SecurityException e) {
                UiHelpers.error(this, "Invalid Input", e.getMessage());
                continue;
            }
            if (newUser == null) {
                UiHelpers.error(this, "Add Failed", "Failed to save the new user.");
                continue;
            }

            PasswordField.setText("");
            JOptionPane.showMessageDialog(this, "User added successfully.\nUser ID: " + newUser.getUserID()
                    + "\nRole: " + newUser.getRole(), "Success", JOptionPane.INFORMATION_MESSAGE);
            crudTablePanel.refresh();
            break;
        }
    }
}
