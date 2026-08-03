package shared.service;

import audit.service.AuditService;
import shared.model.User;
import shared.repository.UserRepository;

/**
 * Updates a user's own profile details and saves them to users.txt.
 * Password changes are handled by auth.service.AuthenticationService.
 */
public class ProfileService {

    private final UserRepository userRepository = new UserRepository();

    /**
     * Saves the editable profile fields. The user ID, password and role never
     * change here.
     * @param user The user being edited.
     * @param fullName The new full name.
     * @param username The new username.
     * @param phone The new phone number.
     * @param email The new email address.
     * @param gender The new gender (M or F).
     * @return true if the profile was saved; false if the email is already used
     *         by someone else, or the user is not in the file.
     */
    public boolean updateProfile(User user, String fullName, String username, String phone, String email, String gender) {
        if (emailBelongsToAnotherUser(user, email)) {
            return false;   // registration rejects a duplicate email, so an edit must too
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
     * Checks whether an email address is already taken by a different user, so
     * the screen can say why a save was refused instead of just failing.
     * @param user The user being edited.
     * @param email The email address they want to use.
     * @return true if another user already has this email.
     */
    public boolean emailBelongsToAnotherUser(User user, String email) {
        User owner = userRepository.findByEmail(email.trim());
        return owner != null && !owner.getUserID().equals(user.getUserID());
    }
}
