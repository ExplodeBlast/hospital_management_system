package shared.service;

import audit.service.AuditService;
import auth.service.AuthenticationService;
import common.session.SessionManager;
import shared.model.User;
import shared.repository.UserRepository;

/**
 * Updates a user's own profile details and saves them to users.txt.
 * Password changes are handled by auth.service.AuthenticationService.
 */
public class ProfileService {

    private final UserRepository userRepository = new UserRepository();
    private final AuthenticationService authService = new AuthenticationService();

    public void validateProfile(User user, String fullName, String username, String phone, String email, String gender) {
        SessionManager.requireRole(User.ROLES);
        authService.checkUserDetails(user.getUserID(), username, fullName, gender, phone, email);
    }

    /**
     * Saves the editable profile fields. The user ID, password and role never
     * change here.
     * @param user The user being edited.
     * @param fullName The new full name.
     * @param username The new username.
     * @param phone The new phone number.
     * @param email The new email address.
     * @param gender The new gender (M or F).
     * @return true if the profile was saved; false if the user is not in the file.
     */
    public boolean updateProfile(User user, String fullName, String username, String phone, String email, String gender) {
        validateProfile(user, fullName, username, phone, email, gender);
        if (!SessionManager.getCurrentUser().getUserID().equals(user.getUserID())) {
            throw new SecurityException("You can only edit your own profile.");
        }

        user.setFullName(fullName.trim());
        user.setUsername(username.trim());
        user.setPhone(phone.trim());
        user.setEmail(email.trim());
        user.setGender(gender);

        boolean saved = userRepository.updateUser(user);
        if (saved) {
            new AuditService().logActivity(user, "Updated profile details.");
        }
        return saved;
    }

    /**
     * Checks whether an email address is already taken by a different user.
     * @param user The user being edited.
     * @param email The email address they want to use.
     * @return true if another user already has this email.
     */
    public boolean emailBelongsToAnotherUser(User user, String email) {
        SessionManager.requireRole(User.ROLES);
        for (User owner : userRepository.findAll()) {
            if (owner.getEmail().equalsIgnoreCase(email.trim()) && !owner.getUserID().equals(user.getUserID())) {
                return true;
            }
        }
        return false;
    }
}
