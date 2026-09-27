package auth.service;

import java.util.Arrays;

import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import notification.service.NotificationService;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;
import shared.validation.Validator;

/**
 * Handles logging in and registering users, and the password hashing behind both.
 */
public class AuthenticationService {

    private final UserRepository userRepository = new UserRepository();

    /**
     * Authenticates a user based on their user ID or username and password.
     * A password that no longer meets the password rule, such as the default
     * admin/admin, marks the returned user as having to change it.
     * @param userIdOrUsername The user ID or username of the user attempting to log in.
     * @param password The password provided by the user.
     * @return The authenticated User object if credentials are valid, null otherwise.
     */
    public User login (String userIdOrUsername, char[] password){
        User user = findByIdOrUsername(userIdOrUsername);

        String typedPassword = new String(password);
        Arrays.fill(password, '0');

        if (user == null || !matches(typedPassword, user.getPassword())){
            return null;
        }
        if (!Validator.isValidPassword(typedPassword)) {
            user.setMustChangePassword(true);
        }

        return user;
    }

    /**
     * Registers a new user in the system.
     * @param user The User object containing the details of the new user.
     * @return The newly registered User object if registration is successful, null otherwise.
     */
    public User register(User user) {
        String role = user.getRole() == null ? "" : user.getRole().toUpperCase();
        if (!role.equals("PATIENT")) {
            SessionManager.requireRole("ADMIN");
        }

        checkUserDetails(null, user.getUsername(), user.getFullName(), user.getGender(), user.getPhone(), user.getEmail());
        if (!Validator.isValidPassword(user.getPassword())) {
            throw new IllegalArgumentException("Password must be at least " + Validator.MIN_PASSWORD_LENGTH + " characters.");
        }

        String id = CreateNewID.newID(FileConstants.USERS_FILE, "U");
        User newUser = User.create(id, user.getUsername().trim(), EncryptionService.hash(user.getPassword()),
                user.getFullName().trim(), user.getGender(), user.getPhone().trim(), user.getEmail().trim(), role);
        if (newUser == null) {
            throw new IllegalArgumentException("Unknown role: " + user.getRole());
        }

        User actor = SessionManager.getCurrentUser();
        newUser.setMustChangePassword(actor != null);
        if (!userRepository.addUser(newUser)) {
            return null;
        }

        if (actor == null) {
            new AuditService().logActivity(newUser, "User registered.");
            new NotificationService().sendToAdmins("ACCOUNT",
                    newUser.getFullName() + " registered as a new patient (" + id + ").");
        } else {
            new AuditService().logActivity(actor, "Created " + role + " user " + id + ".");
        }
        return newUser;
    }

    public void checkUserDetails(String userId, String username, String fullName, String gender, String phone, String email) {
        if (Validator.isEmpty(username) || Validator.isEmpty(fullName) || Validator.isEmpty(phone)
                || Validator.isEmpty(email) || Validator.isEmpty(gender)) {
            throw new IllegalArgumentException("All fields must be filled.");
        }
        if (username.trim().matches("^[Uu]\\d+$")) {
            throw new IllegalArgumentException("Username cannot look like a user ID (for example U001).");
        }
        if (!Validator.isValidPhone(phone.trim())) {
            throw new IllegalArgumentException("Please enter a valid phone number (7 to 15 digits).");
        }
        if (!Validator.isValidEmail(email.trim())) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (!Arrays.asList(User.GENDERS).contains(gender)) {
            throw new IllegalArgumentException("Gender must be M or F.");
        }

        for (User other : userRepository.findAll()) {
            if (other.getUserID().equals(userId)) continue;
            if (other.getUsername().equalsIgnoreCase(username.trim())) {
                throw new IllegalArgumentException("Another user already uses that username.");
            }
            if (other.getEmail().equalsIgnoreCase(email.trim())) {
                throw new IllegalArgumentException("Another user already uses that email address.");
            }
        }
    }

    /**
     * Changes a user's password after verifying the current one.
     * @param user The user whose password is being changed.
     * @param currentPassword The current plain-text password to verify.
     * @param newPassword The new plain-text password to store.
     * @return true if the password was changed, false if the current password was wrong.
     */
    public boolean changePassword(User user, String currentPassword, String newPassword) {
        SessionManager.requireRole(User.ROLES);
        if (!Validator.isValidPassword(newPassword)) {
            throw new IllegalArgumentException("New password must be at least " + Validator.MIN_PASSWORD_LENGTH + " characters.");
        }
        if (!matches(currentPassword, user.getPassword())) {
            return false;
        }
        user.setPassword(EncryptionService.hash(newPassword));
        user.setMustChangePassword(false);
        boolean updated = userRepository.updateUser(user);
        if (updated) {
            new AuditService().logActivity(user, "User changed password.");
        }
        return updated;
    }

    /**
     * Replaces a password the user has been told to change at login, such as
     * one an admin has reset.
     * @param user The logged-in user.
     * @param newPassword The new plain-text password to store.
     * @return true if the new password was saved.
     */
    public boolean setNewPassword(User user, String newPassword) {
        User current = SessionManager.requireRole(User.ROLES);
        if (!current.getUserID().equals(user.getUserID())) {
            throw new SecurityException("You can only change your own password.");
        }
        if (!user.isMustChangePassword()) {
            throw new SecurityException("Use Change Password in your profile to change your password.");
        }
        if (!Validator.isValidPassword(newPassword)) {
            throw new IllegalArgumentException("New password must be at least " + Validator.MIN_PASSWORD_LENGTH + " characters.");
        }
        if (matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("The new password must be different from the current one.");
        }
        user.setPassword(EncryptionService.hash(newPassword));
        user.setMustChangePassword(false);
        boolean updated = userRepository.updateUser(user);
        if (updated) {
            new AuditService().logActivity(user, "User set a new password.");
        }
        return updated;
    }

    /**
     * Asks every admin to reset a user's password. Nothing happens for an
     * account that does not exist, and the caller is not told either way.
     * @param userIdOrUsername The user ID or username of the account.
     */
    public void requestPasswordReset(String userIdOrUsername) {
        if (Validator.isEmpty(userIdOrUsername)) {
            throw new IllegalArgumentException("Please enter your user ID or username.");
        }
        User user = findByIdOrUsername(userIdOrUsername.trim());
        if (user == null) {
            return;
        }
        new NotificationService().sendToAdmins("ACCOUNT",
                user.getFullName() + " (" + user.getUserID() + ") asked for a password reset.");
        new AuditService().logActivity(user, "Password reset requested from the login screen.");
    }

    /**
     * Checks if the provided plain text password matches the hashed password.
     * @param plainText The plain text password to check.
     * @param hashed The hashed password to compare against.
     * @return true if the passwords match, false otherwise.
     */
    public boolean matches (String plainText, String hashed){
        String hashedPlainText = EncryptionService.hash(plainText);
        return hashedPlainText.equals(hashed);
    }

    private User findByIdOrUsername(String userIdOrUsername) {
        User user = userRepository.findById(userIdOrUsername);
        if (user != null) {
            return user;
        }
        for (User other : userRepository.findAll()) {
            if (other.getUsername().equalsIgnoreCase(userIdOrUsername)) {
                return other;
            }
        }
        return null;
    }
}
