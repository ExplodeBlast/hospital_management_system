package admin.ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import admin.model.AdminStaff;
import auth.service.EncryptionService;
import common.constants.FileConstants;
import doctor.model.Doctor;
import medicalrecord.model.MedicalManager;
import patient.model.Patient;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;
import shared.ui.CrudTablePanel;
import shared.ui.UiHelpers;
import shared.validation.Validator;

public class UserManagement extends JPanel {
    private final String defaultPassword = EncryptionService.hash("defaultPassword");
    private final UserRepository userRepository = new UserRepository();
    private final CrudTablePanel crudTablePanel;

    JTextField UsernameField = new JTextField();
    JTextField FullNameField = new JTextField();
    JTextField PhoneField = new JTextField();
    JTextField EmailField = new JTextField();
    private final String[] ROLES = User.ROLES;
    private final String[] GENDERS = User.GENDERS;
    JComboBox<String> GenderComboBox = new JComboBox<>(GENDERS);
    JComboBox<String> RoleComboBox = new JComboBox<>(ROLES);

    public UserManagement(User user) {
        setLayout(new BorderLayout());

        crudTablePanel = new CrudTablePanel(
            new String[]{"ID", "Username", "Full Name", "Gender", "Phone", "Email", "Role"},
            this::loadRows,
            this::addUserPanel,
            userId -> editRole(user, userId),
            userIds -> deleteUser(user, userIds)
        );
        add(crudTablePanel, BorderLayout.CENTER);
    }

    private List<Object[]> loadRows() {
        List<Object[]> rows = new ArrayList<>();
        for (User u : userRepository.findAll()) {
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

    private void editRole(User currentUser, String userId) {
        final User userToEdit = userRepository.findById(userId);
        // The table is only reloaded on refresh, so the selected row may name a
        // user who has since been removed from the file.
        if (userToEdit == null) {
            UiHelpers.error(this, "Not Found", "That user no longer exists.");
            crudTablePanel.refresh();
            return;
        }
        final JPanel formPanel = formPanel();
        UsernameField.setText(userToEdit.getUsername());
        FullNameField.setText(userToEdit.getFullName());
        GenderComboBox.setSelectedItem(userToEdit.getGender());
        PhoneField.setText(userToEdit.getPhone());
        EmailField.setText(userToEdit.getEmail());
        RoleComboBox.setSelectedItem(userToEdit.getRole());
        RoleComboBox.setEnabled(false); // Disable role change for now, only allow editing other fields

        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Edit User Role", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

            String newRole = (String) RoleComboBox.getSelectedItem();
            String newUsername = UsernameField.getText().trim();
            String newFullName = FullNameField.getText().trim();
            String newGender = (String) GenderComboBox.getSelectedItem();
            String newPhone = PhoneField.getText().trim();
            String newEmail = EmailField.getText().trim();

            if (result != JOptionPane.OK_OPTION) {
                // User cancelled the dialog
                break;
            }

            if (result == JOptionPane.OK_OPTION) {
                // User clicked OK, validate and update role
                if (newUsername.isEmpty() || newFullName.isEmpty() || newGender.isEmpty() || newPhone.isEmpty() || newEmail.isEmpty() || newRole.isEmpty()) {
                    UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                    continue;
                }

                // is any of the fields changed? if not, show error message and return
                if (newUsername.equals(userToEdit.getUsername()) && newFullName.equals(userToEdit.getFullName()) &&
                    newGender.equals(userToEdit.getGender()) && newPhone.equals(userToEdit.getPhone()) && newEmail.equals(userToEdit.getEmail()) && newRole.equals(userToEdit.getRole())) {
                    UiHelpers.error(this, "No Changes", "No changes were made to the user.");
                    continue;
                }

                //validate email format
                if (!Validator.isValidEmail(newEmail)) {
                    UiHelpers.error(this, "Invalid Email", "Please enter a valid email address.");
                    continue;
                }

                //validate phone format
                if (!Validator.isValidPhone(newPhone)) {
                    UiHelpers.error(this, "Invalid Phone", "Please enter a valid phone number (7 to 15 digits).");
                    continue;
                }

                User usernameOwner = userRepository.findByUsername(newUsername);
                if (usernameOwner != null && !usernameOwner.getUserID().equals(userId)) {
                    UiHelpers.error(this, "Duplicate Username", "Another user already uses that username.");
                    continue;
                }

                User emailOwner = userRepository.findByEmail(newEmail);
                if (emailOwner != null && !emailOwner.getUserID().equals(userId)) {
                    UiHelpers.error(this, "Duplicate Email", "Another user already uses that email address.");
                    continue;
                }

                userToEdit.setUsername(newUsername);
                userToEdit.setFullName(newFullName);
                userToEdit.setGender(newGender);
                userToEdit.setPhone(newPhone);
                userToEdit.setEmail(newEmail);

                if (!userRepository.updateUser(userToEdit)) {
                    UiHelpers.error(this, "Update Failed", "Failed to update user: " + userToEdit.getUserID());
                    crudTablePanel.refresh();
                    return;

                } else {
                    JOptionPane.showMessageDialog(this, "User role updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                }
                crudTablePanel.refresh();
                break; // Exit the loop after successful update
            }
        }
    }

    public void deleteUser(User user, String[] userId) {

        // Checked over the whole selection first: rejecting halfway through
        // would leave the users before the rejected one already deleted, with
        // nothing on screen saying so.
        for (String id : userId) {
            if (id == null) {
                UiHelpers.error(this, "Invalid Selection", "No user selected for deletion.");
                return;
            }

            if (id.equals(user.getUserID())) {
                UiHelpers.error(this, "Invalid Selection", "You cannot delete your own account.");
                return;
            }
        }

        for (String id : userId) {
            if (!userRepository.deleteUser(id)) {
                UiHelpers.error(this, "Delete Failed", "Failed to delete user: " + id);
                crudTablePanel.refresh(); // some may already be gone - do not leave them on screen
                return;
            }
        }

        crudTablePanel.refresh();
    }

    public JPanel formPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.add(new JLabel("Username:"));
        formPanel.add(UsernameField);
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
        return formPanel;
    }

    public void addUserPanel() {
        // Reset the shared form fields in case editRole() left stale data/state behind
        UsernameField.setText("");
        FullNameField.setText("");
        PhoneField.setText("");
        EmailField.setText("");
        GenderComboBox.setSelectedIndex(0);
        RoleComboBox.setSelectedIndex(0);
        RoleComboBox.setEnabled(true);

        // Form for adding the user
        final JPanel formPanel = formPanel();
        while (true) {
            int result = JOptionPane.showConfirmDialog(this, formPanel, "Add User", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            String username = UsernameField.getText().trim();
            String fullName = FullNameField.getText().trim();
            String gender = (String) GenderComboBox.getSelectedItem();
            String phone = PhoneField.getText().trim();
            String email = EmailField.getText().trim();
            String role = (String) RoleComboBox.getSelectedItem();
            User newUser;
            String newUserID;

            if (result != JOptionPane.OK_OPTION) {
                // User cancelled the dialog
                break;
            }

            if (result == JOptionPane.OK_OPTION) {
                // User clicked OK, validate and add user

                // Validate inputs is empty or null, if so show error message and return
                if (username.isEmpty() || fullName.isEmpty() || gender.isEmpty() || phone.isEmpty() || email.isEmpty() || role.isEmpty()) {
                    UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                    continue;
                }

                // validate email format
                if (!Validator.isValidEmail(email)) {
                    UiHelpers.error(this, "Invalid Email", "Please enter a valid email address.");
                    continue;
                }

                // validate phone format
                if (!Validator.isValidPhone(phone)) {
                    UiHelpers.error(this, "Invalid Phone", "Please enter a valid phone number (7 to 15 digits).");
                    continue;
                }
                // Create user based on role
                synchronized (this) {
                    if (username.isEmpty() || fullName.isEmpty() || gender.isEmpty() || phone.isEmpty() || email.isEmpty() || role.isEmpty()) {
                        UiHelpers.error(this, "Invalid Input", "All fields must be filled.");
                        continue;
                    }

                    newUserID = CreateNewID.newID(FileConstants.USERS_FILE, "U");
                    String roleLabel;

                    switch (role) {
                        case "DOCTOR":
                            newUser = new Doctor(newUserID, username, defaultPassword, fullName, gender, phone, email, role);
                            roleLabel = "Doctor";
                            break;
                        case "PATIENT":
                            newUser = new Patient(newUserID, username, defaultPassword, fullName, gender, phone, email, role);
                            roleLabel = "Patient";
                            break;
                        case "ADMIN":
                            newUser = new AdminStaff(newUserID, username, defaultPassword, fullName, gender, phone, email, role);
                            roleLabel = "Admin";
                            break;
                        case "MANAGER":
                            newUser = new MedicalManager(newUserID, username, defaultPassword, fullName, gender, phone, email, role);
                            roleLabel = "Medical Manager";
                            break;
                        default:
                            UiHelpers.error(this, "Invalid Role", "The selected role is invalid.");
                            continue;
                    }

                    // Only reported after the row is actually on disk - addUser
                    // has already shown the reason if it was not.
                    if (!addUser(newUser)) continue;

                    JOptionPane.showMessageDialog(this, roleLabel + " user added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    break; // Exit the loop after successful addition
                }
            }
        }
    }

    public boolean addUser(User user) {

        if (user == null) {
            UiHelpers.error(this, "Invalid User", "User cannot be null.");
            return false;
        }

        if (userRepository.findById(user.getUserID()) != null) {
            UiHelpers.error(this, "Duplicate User", "A user with this ID already exists.");
            return false;
        }

        // Same invariant AuthenticationService.register enforces on the
        // self-registration path: findByUsername and findByEmail return only
        // the first match, so a duplicate silently shadows the other account.
        if (userRepository.findByUsername(user.getUsername()) != null) {
            UiHelpers.error(this, "Duplicate Username", "A user with this username already exists.");
            return false;
        }

        if (userRepository.findByEmail(user.getEmail()) != null) {
            UiHelpers.error(this, "Duplicate Email", "A user with this email address already exists.");
            return false;
        }

        if (!userRepository.addUser(user)) {
            UiHelpers.error(this, "Add Failed", "Failed to add user: " + user.getUserID());
            return false;
        }

        crudTablePanel.refresh();
        return true;
    }
}
