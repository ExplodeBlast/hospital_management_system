package shared.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import auth.service.AuthenticationService;
import shared.model.User;
import shared.service.ProfileService;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.awt.Component;

/**
 * Shows and edits the user's own profile information and saves it to users.txt.
 * The user ID and role are read-only; the password is changed separately.
 */
public class ProfilePanel extends JDialog {
    private final User user;
    private final JFrame parent;

    private final ProfileService profileService = new ProfileService();
    private final AuthenticationService authService = new AuthenticationService();

    private final JTextField fullNameField = new JTextField(15);
    private final JTextField usernameField = new JTextField(15);
    private final JTextField phoneField = new JTextField(15);
    private final JTextField emailField = new JTextField(15);
    private final JComboBox<String> genderCombo = new JComboBox<>(User.GENDERS);

    public ProfilePanel(JFrame parent, User user) {
        super(parent, "Profile", true);
        this.parent = parent;
        this.user = user;

        fullNameField.setText(user.getFullName());
        usernameField.setText(user.getUsername());
        phoneField.setText(user.getPhone());
        emailField.setText(user.getEmail());
        genderCombo.setSelectedItem(user.getGender());

        setSize(380, 320);
        setLocationRelativeTo(parent);
        setResizable(false);
        setLayout(new BorderLayout());
        add(buildContent(), BorderLayout.CENTER);
        add(buildButtons(), BorderLayout.SOUTH);
    }

    private JPanel buildContent() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addReadOnly(panel, gbc, "User ID:", user.getUserID(), row++);
        addReadOnly(panel, gbc, "Role:", user.getRole(), row++);
        addField(panel, gbc, "Full Name:", fullNameField, row++);
        addField(panel, gbc, "Username:", usernameField, row++);
        addField(panel, gbc, "Phone:", phoneField, row++);
        addField(panel, gbc, "Email:", emailField, row++);
        addField(panel, gbc, "Gender:", genderCombo, row++);

        return panel;
    }

    private JPanel buildButtons() {
        JButton saveButton = new JButton("Save Changes");
        saveButton.addActionListener(e -> onSave());

        JButton changePasswordButton = new JButton("Change Password");
        changePasswordButton.addActionListener(e -> onChangePassword());

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());

        JPanel panel = new JPanel();
        panel.add(saveButton);
        panel.add(changePasswordButton);
        panel.add(closeButton);
        return panel;
    }

    private void addReadOnly(JPanel panel, GridBagConstraints gbc, String label, String value, int row) {
        JTextField field = new JTextField(value, 15);
        field.setEditable(false);
        addField(panel, gbc, label, field, row);
    }

    private void addField(JPanel panel, GridBagConstraints gbc, String label, Component field, int row) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void onSave() {
        String fullName = fullNameField.getText().trim();
        String username = usernameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String gender = (String) genderCombo.getSelectedItem();

        try {
            profileService.validateProfile(user, fullName, username, phone, email, gender);
        } catch (IllegalArgumentException | SecurityException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        //check if anything is being changed if not return
        if (fullName.equals(user.getFullName()) && username.equals(user.getUsername()) && phone.equals(user.getPhone()) && email.equals(user.getEmail()) && gender.equals(user.getGender())) {
            JOptionPane.showMessageDialog(this, "No changes detected.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JPasswordField userPassword = new JPasswordField(15);
        
        JPanel panel = new JPanel(new GridLayout(1, 2, 8, 8));
        panel.add(new JLabel("Enter your password to confirm changes:"));
        panel.add(userPassword);

        int result = JOptionPane.showConfirmDialog(this, panel, "Save Changes - Enter Your Password to Confirm",
        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        char[] typed = userPassword.getPassword();
        boolean correct = authService.matches(new String(typed), user.getPassword());
        Arrays.fill(typed, '0');
        if (!correct) {
            JOptionPane.showMessageDialog(this, "Incorrect password. Changes not saved.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            if (profileService.updateProfile(user, fullName, username, phone, email, gender)) {
                if (parent instanceof BaseDashboard) {
                    ((BaseDashboard) parent).refreshHeader();
                }
                JOptionPane.showMessageDialog(this, "Profile updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Update failed. Please try again.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IllegalArgumentException | SecurityException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onChangePassword() {
        JPasswordField currentField = new JPasswordField(15);
        JPasswordField newField = new JPasswordField(15);
        JPasswordField confirmField = new JPasswordField(15);

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
        panel.add(new JLabel("Current Password:"));
        panel.add(currentField);
        panel.add(new JLabel("New Password:"));
        panel.add(newField);
        panel.add(new JLabel("Confirm Password:"));
        panel.add(confirmField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Change Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String current = new String(currentField.getPassword());
        String newPwd = new String(newField.getPassword());
        String confirm = new String(confirmField.getPassword());

        if (!newPwd.equals(confirm)) {
            JOptionPane.showMessageDialog(this, "New passwords do not match.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            if (authService.changePassword(user, current, newPwd)) {
                JOptionPane.showMessageDialog(this, "Password changed successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Current password is incorrect.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IllegalArgumentException | SecurityException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
