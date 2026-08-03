package auth.ui;

import auth.service.AuthenticationService;
import patient.model.Patient;
import shared.model.User;
import shared.validation.Validator;

import javax.swing.*;

import audit.service.AuditService;

import java.awt.*;

/**
 * The dialog for registering a new patient account.
 */
public class RegisterFrame extends JDialog {

    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JTextField fullNameField = new JTextField(15);
    private final JComboBox<String> genderCombo = new JComboBox<>(new String[]{"M", "F"});
    private final JTextField phoneField = new JTextField(15);
    private final JTextField emailField = new JTextField(15);
    private final AuthenticationService authService = new AuthenticationService();

    /**
     * Builds the registration dialog.
     * @param parent The window it opens on top of.
     */
    public RegisterFrame(JFrame parent) {
        super(parent, "Register", true);
        setSize(350, 380);
        setLocationRelativeTo(parent);
        setResizable(false);
        add(buildContent());
    }

    private JPanel buildContent() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addField(panel, gbc, "Username:", usernameField, row++);
        addField(panel, gbc, "Password:", passwordField, row++);
        addField(panel, gbc, "Full Name:", fullNameField, row++);
        addField(panel, gbc, "Gender:", genderCombo, row++);
        addField(panel, gbc, "Phone:", phoneField, row++);
        addField(panel, gbc, "Email:", emailField, row++);

        JButton registerButton = new JButton("Register");
        registerButton.addActionListener(e -> onRegister());

        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        panel.add(registerButton, gbc);

        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints gbc, String label, JComponent field, int row) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void onRegister() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        String fullName = fullNameField.getText().trim();
        String gender = (String) genderCombo.getSelectedItem();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        //validate
        if (!Validator.isValidPhone(phone)){
            JOptionPane.showMessageDialog(this, "Invalid phone number");
            return;
        }

        if (!Validator.isValidEmail(email)){
            JOptionPane.showMessageDialog(this, "Invalid email");
            return;
        }

        if (username.isEmpty() || password.length == 0 || fullName.isEmpty() || phone.isEmpty() || email.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields are required.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        User user = new Patient("", username, new String(password), fullName, gender, phone, email, "PATIENT");
        user = authService.register(user);

        if (user == null) {
            JOptionPane.showMessageDialog(this, "Registration failed. Please try again.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        AuditService auditService = new AuditService();
        auditService.logActivity(user, "User registered.");

        JOptionPane.showMessageDialog(this, "Registration successful!" + "\nUserID:" + user.getUserID(), "Success", JOptionPane.INFORMATION_MESSAGE);
        dispose();
    }
}
