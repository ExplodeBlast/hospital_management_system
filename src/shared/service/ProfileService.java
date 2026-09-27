package shared.service;

import audit.service.AuditService;
import auth.service.AuthenticationService;
import common.session.SessionManager;
import shared.model.User;
import shared.repository.UserRepository;

public class ProfileService {

    private final UserRepository userRepository = new UserRepository();
    private final AuthenticationService authService = new AuthenticationService();

    public void validateProfile(User user, String fullName, String username, String phone, String email, String gender) {
        SessionManager.requireRole(User.ROLES);
        authService.checkUserDetails(user.getUserID(), username, fullName, gender, phone, email);
    }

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
