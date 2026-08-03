package auth.service;

import java.util.Arrays;

import admin.model.AdminStaff;
import audit.service.AuditService;
import common.constants.FileConstants;
import doctor.model.Doctor;
import medicalrecord.model.MedicalManager;
import patient.model.Patient;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;

/**
 * Handles logging in and registering users, and the password hashing behind both.
 */
public class AuthenticationService {
    
    private final UserRepository userRepository = new UserRepository();

    /**
     * Authenticates a user based on their user ID and password.
     * @param userId The user ID of the user attempting to log in.
     * @param password The password provided by the user.
     * @return The authenticated User object if credentials are valid, null otherwise.
     */
    public User login (String userId, char[] password){
        User user = userRepository.findById(userId);

        if (user == null){
            return null;
        }

        String typedPassword = new String(password);
        Arrays.fill(password, '0');

        if (!matches(typedPassword, user.getPassword())){
            return null;
        }

        return user;
    }

    /**
     * Registers a new user in the system.
     * @param user The User object containing the details of the new user.
     * @return The newly registered User object if registration is successful, null otherwise.
     */
    public User register(User user) {
        String id = CreateNewID.newID(FileConstants.USERS_FILE, "U");
        if (userRepository.findById(id) != null) {
            return null;
        }

        if (userRepository.findByEmail(user.getEmail()) != null) {
            return null;
        }

        String hashed = EncryptionService.hash(user.getPassword());
        String role = user.getRole().toUpperCase();

        User newUser;
        switch (role) {
            case "DOCTOR":
                newUser = new Doctor(id, user.getUsername(), hashed, user.getFullName(), user.getGender(), user.getPhone(), user.getEmail(), role);
                break;
            case "PATIENT":
                newUser = new Patient(id, user.getUsername(), hashed, user.getFullName(), user.getGender(), user.getPhone(), user.getEmail(), role);
                break;
            case "ADMIN":
                newUser = new AdminStaff(id, user.getUsername(), hashed, user.getFullName(), user.getGender(), user.getPhone(), user.getEmail(), role);
                break;
            case "MANAGER":
                newUser = new MedicalManager(id, user.getUsername(), hashed, user.getFullName(), user.getGender(), user.getPhone(), user.getEmail(), role);
                break;
            default:
                return null;
        }

        return userRepository.addUser(newUser) ? newUser : null;
    }

    /**
     * Changes a user's password after verifying the current one.
     * @param user The user whose password is being changed.
     * @param currentPassword The current plain-text password to verify.
     * @param newPassword The new plain-text password to store.
     * @return true if the password was changed, false if the current password was wrong.
     */
    public boolean changePassword(User user, String currentPassword, String newPassword) {
        if (!matches(currentPassword, user.getPassword())) {
            return false;
        }
        user.setPassword(EncryptionService.hash(newPassword));
        boolean updated = userRepository.updateUser(user);
        if (updated) {
            new AuditService().logActivity(user, "User changed password.");
        }
        return updated;
    }

    /**
     * Checks if the provided plain text password matches the hashed password.
     * @param plainText The plain text password to check.
     * @param hashed The hashed password to compare against.
     * @return true if the passwords match, false otherwise.
     */
    public boolean matches (String plainText, String hashed){
        String hashedPlainText = EncryptionService.hash(plainText);

        if (!hashedPlainText.equals(hashed)){
            return false;
        } else {
            return true;
        }
    }
}
