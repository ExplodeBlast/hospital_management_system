package auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import shared.model.User;
import admin.model.AdminStaff;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import notification.model.Notification;
import notification.service.NotificationService;
import patient.model.Patient;
import shared.repository.UserRepository;

/**
 * Functional tests: drive the real, unmodified AuthenticationService exactly
 * like the Login/Register screens would, and check the outcome a user would
 * see. No mocks - runs against data/users.txt under test-sandbox/.
 */
class AuthenticationServiceFunctionalTest {

    private static final Path USERS_FILE = Path.of(FileConstants.USERS_FILE);

    @BeforeEach
    void resetUsersFile() throws IOException {
        Files.deleteIfExists(USERS_FILE);
        Files.deleteIfExists(Path.of(FileConstants.NOTIFICATIONS_FILE));
        SessionManager.logout(); // registering from the login screen happens with nobody logged in
    }

    @Test
    void newPatientCanRegisterAndThenLogIn() {
        AuthenticationService authService = new AuthenticationService();

        Patient registrationForm = new Patient(null, "jdoe", "Password123",
                "Jane Doe", "F", "0123456789", "jane.doe@example.com", "PATIENT");

        User registered = authService.register(registrationForm);
        assertNotNull(registered, "A brand-new user should be allowed to register");
        assertNotNull(registered.getUserID(), "Registration should assign an ID");

        User loggedIn = authService.login(registered.getUserID(), "Password123".toCharArray());

        assertNotNull(loggedIn, "The just-registered user should be able to log in with the same password");
        assertEquals("jdoe", loggedIn.getUsername());
        assertEquals("PATIENT", loggedIn.getRole());
    }

    @Test
    void everyAdminIsToldWhenAPatientRegistersThemselves() {
        UserRepository users = new UserRepository();
        AdminStaff admin = new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN");
        AdminStaff admin2 = new AdminStaff("U002", "admin2", "x", "Admin Two", "F", "0123456789", "admin2@example.com", "ADMIN");
        Doctor doctor = new Doctor("U003", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR");
        users.addUser(admin);
        users.addUser(admin2);
        users.addUser(doctor);

        User registered = new AuthenticationService().register(new Patient(null, "jdoe", "Password123",
                "Jane Doe", "F", "0123456789", "jane.doe@example.com", "PATIENT"));

        for (User user : List.of(admin, admin2)) {
            SessionManager.setCurrentUser(user);
            List<Notification> inbox = new NotificationService().getInbox(user.getUserID());
            assertEquals(1, inbox.size());
            assertEquals("ACCOUNT", inbox.get(0).getType());
            assertEquals("Jane Doe registered as a new patient (" + registered.getUserID() + ").", inbox.get(0).getMessage());
        }
        SessionManager.setCurrentUser(doctor);
        assertTrue(new NotificationService().getInbox("U003").isEmpty());
        SessionManager.setCurrentUser(registered);
        assertTrue(new NotificationService().getInbox(registered.getUserID()).isEmpty());
        SessionManager.logout();
    }

    @Test
    void aUsernameThatLooksLikeAUserIdIsRejected() {
        AuthenticationService authService = new AuthenticationService();

        assertThrows(IllegalArgumentException.class, () -> authService.register(new Patient(null, "U001", "Password123",
                "Jane Doe", "F", "0123456789", "jane@example.com", "PATIENT")));
        assertThrows(IllegalArgumentException.class, () -> authService.register(new Patient(null, "u050", "Password123",
                "Jane Doe", "F", "0123456789", "jane@example.com", "PATIENT")));
        assertNotNull(authService.register(new Patient(null, "u050x", "Password123",
                "Jane Doe", "F", "0123456789", "jane@example.com", "PATIENT")));
    }

    @Test
    void loginIsRejectedWithWrongPassword() {
        AuthenticationService authService = new AuthenticationService();
        User registered = authService.register(new Patient(null, "jdoe2", "Password123",
                "Jane Doe", "F", "0123456789", "jane2@example.com", "PATIENT"));

        User loggedIn = authService.login(registered.getUserID(), "WrongPassword".toCharArray());

        assertNull(loggedIn, "Login must fail when the password does not match");
    }

    @Test
    void loginIsRejectedForUnknownUserId() {
        AuthenticationService authService = new AuthenticationService();

        User loggedIn = authService.login("U999", "whatever".toCharArray());

        assertNull(loggedIn, "Login must fail for a user ID that was never registered");
    }

    @Test
    void cannotRegisterTwoUsersWithTheSameEmail() {
        AuthenticationService authService = new AuthenticationService();
        User first = authService.register(new Patient(null, "user1", "Password123",
                "User One", "M", "0111111111", "duplicate@example.com", "PATIENT"));

        assertNotNull(first, "The first registration with this email should succeed");
        assertThrows(IllegalArgumentException.class, () -> authService.register(new Patient(null, "user2", "Password456",
                "User Two", "M", "0222222222", "Duplicate@Example.com", "PATIENT")),
                "A second registration with an email already in use must be rejected, whatever its case");
    }

    @Test
    void changedPasswordIsTheOnlyOneThatStillLogsTheUserIn() {
        AuthenticationService authService = new AuthenticationService();
        User registered = authService.register(new Patient(null, "jdoe3", "Password123",
                "Jane Doe", "F", "0123456789", "jane3@example.com", "PATIENT"));
        SessionManager.setCurrentUser(registered);

        boolean changed = authService.changePassword(registered, "Password123", "NewPassword456");

        assertTrue(changed, "Changing the password with the correct current one should succeed");
        assertNotNull(authService.login(registered.getUserID(), "NewPassword456".toCharArray()),
                "The new password should work the next time the user logs in");
        assertNull(authService.login(registered.getUserID(), "Password123".toCharArray()),
                "The old password must stop working once it has been changed");
    }

    @Test
    void passwordIsLeftAloneWhenTheCurrentPasswordIsWrong() {
        AuthenticationService authService = new AuthenticationService();
        User registered = authService.register(new Patient(null, "jdoe4", "Password123",
                "Jane Doe", "F", "0123456789", "jane4@example.com", "PATIENT"));
        SessionManager.setCurrentUser(registered);

        boolean changed = authService.changePassword(registered, "NotMyPassword", "NewPassword456");

        assertFalse(changed, "A password change must be refused when the current password is wrong");
        assertNotNull(authService.login(registered.getUserID(), "Password123".toCharArray()),
                "The real password must still work after a refused change");
        assertNull(authService.login(registered.getUserID(), "NewPassword456".toCharArray()),
                "The password from the refused change must not be accepted");
    }

    private User registerJane(AuthenticationService authService) {
        return authService.register(new Patient(null, "jdoe", "Password123",
                "Jane Doe", "F", "0123456789", "jane@example.com", "PATIENT"));
    }

    @Test
    void cannotRegisterAUsernameThatIsAlreadyTakenIgnoringCase() {
        AuthenticationService authService = new AuthenticationService();
        registerJane(authService);

        assertThrows(IllegalArgumentException.class, () -> authService.register(new Patient(null, "JDoe", "Password123",
                "Other Jane", "F", "0123456780", "other@example.com", "PATIENT")));
    }

    @Test
    void userCanLogInWithTheirUsernameInsteadOfTheirId() {
        AuthenticationService authService = new AuthenticationService();
        User registered = registerJane(authService);

        User loggedIn = authService.login("JDOE", "Password123".toCharArray());

        assertNotNull(loggedIn, "The username should work in the login field, ignoring case");
        assertEquals(registered.getUserID(), loggedIn.getUserID());
        assertNull(authService.login("jdoe", "wrong-password".toCharArray()));
    }

    @Test
    void registrationRejectsAPasswordShorterThanSixCharacters() {
        AuthenticationService authService = new AuthenticationService();

        assertThrows(IllegalArgumentException.class, () -> authService.register(new Patient(null, "shorty", "12345",
                "Short Pass", "M", "0123456789", "short@example.com", "PATIENT")));
        assertNotNull(authService.register(new Patient(null, "shorty", "123456",
                "Short Pass", "M", "0123456789", "short@example.com", "PATIENT")), "Six characters is enough");
    }

    @Test
    void registrationRejectsEmptyFieldsAndABadGender() {
        AuthenticationService authService = new AuthenticationService();

        assertThrows(IllegalArgumentException.class, () -> authService.register(new Patient(null, "", "Password123",
                "", "M", "", "", "PATIENT")));
        assertThrows(IllegalArgumentException.class, () -> authService.register(new Patient(null, "jdoe", "Password123",
                "Jane Doe", "Female", "0123456789", "jane@example.com", "PATIENT")));
    }

    @Test
    void nobodyLoggedInCanOnlyRegisterAPatient() {
        AuthenticationService authService = new AuthenticationService();

        assertThrows(SecurityException.class, () -> authService.register(new Doctor(null, "drwho", "Password123",
                "Dr Who", "M", "0123456789", "who@example.com", "DOCTOR")));
        assertThrows(SecurityException.class, () -> authService.register(new AdminStaff(null, "root", "Password123",
                "Root", "M", "0123456789", "root@example.com", "ADMIN")));
    }

    @Test
    void aPatientSessionCannotCreateStaffButAnAdminSessionCan() {
        AuthenticationService authService = new AuthenticationService();
        User patient = registerJane(authService);
        SessionManager.setCurrentUser(patient);

        assertThrows(SecurityException.class, () -> authService.register(new Doctor(null, "drwho", "Password123",
                "Dr Who", "M", "0123456789", "who@example.com", "DOCTOR")));

        SessionManager.setCurrentUser(new AdminStaff("U900", "boss", "x", "Boss", "M", "0123456789", "boss@example.com", "ADMIN"));
        User doctor = authService.register(new Doctor(null, "drwho", "Password123",
                "Dr Who", "M", "0123456789", "who@example.com", "DOCTOR"));

        assertNotNull(doctor);
        assertEquals("DOCTOR", doctor.getRole());
    }

    @Test
    void changePasswordRejectsATooShortNewPasswordAndNeedsALogin() {
        AuthenticationService authService = new AuthenticationService();
        User registered = registerJane(authService);

        assertThrows(SecurityException.class, () -> authService.changePassword(registered, "Password123", "NewPassword456"));

        SessionManager.setCurrentUser(registered);
        assertThrows(IllegalArgumentException.class, () -> authService.changePassword(registered, "Password123", "abc"));
        assertNotNull(authService.login(registered.getUserID(), "Password123".toCharArray()),
                "A refused change must leave the old password working");
    }

    @Test
    void aPasswordThatBreaksTheRuleMustBeChangedAtLoginButIsNotFlaggedInTheFile() {
        UserRepository users = new UserRepository();
        users.addUser(new AdminStaff("U001", "admin", EncryptionService.hash("admin"), "Admin", "M", "0000000000",
                "admin@gmail.com", "ADMIN"));
        AuthenticationService authService = new AuthenticationService();
        User jane = registerJane(authService);

        assertTrue(authService.login("admin", "admin".toCharArray()).isMustChangePassword());
        assertFalse(users.findById("U001").isMustChangePassword());
        assertFalse(authService.login(jane.getUserID(), "Password123".toCharArray()).isMustChangePassword());
    }

    @Test
    void aFlaggedUserMustChangeTheirPasswordAtLogin() {
        AuthenticationService authService = new AuthenticationService();
        User jane = registerJane(authService);
        jane.setMustChangePassword(true);
        new UserRepository().updateUser(jane);

        assertTrue(authService.login("jdoe", "Password123".toCharArray()).isMustChangePassword());
    }

    @Test
    void settingANewPasswordClearsTheFlagAndReplacesTheOldPassword() {
        AuthenticationService authService = new AuthenticationService();
        User jane = registerJane(authService);
        jane.setMustChangePassword(true);
        new UserRepository().updateUser(jane);
        User loggedIn = authService.login("jdoe", "Password123".toCharArray());
        SessionManager.setCurrentUser(loggedIn);

        assertTrue(authService.setNewPassword(loggedIn, "Brandnew456"));

        assertFalse(loggedIn.isMustChangePassword());
        assertFalse(new UserRepository().findById(jane.getUserID()).isMustChangePassword());
        assertNull(authService.login("jdoe", "Password123".toCharArray()));
        assertFalse(authService.login("jdoe", "Brandnew456".toCharArray()).isMustChangePassword());
    }

    @Test
    void setNewPasswordRejectsABadPasswordAndAnyoneButThatFlaggedUser() {
        AuthenticationService authService = new AuthenticationService();
        User jane = registerJane(authService);
        User other = authService.register(new Patient(null, "other", "Password123",
                "Other", "F", "0123456789", "other@example.com", "PATIENT"));
        jane.setMustChangePassword(true);
        new UserRepository().updateUser(jane);

        assertThrows(SecurityException.class, () -> authService.setNewPassword(jane, "Brandnew456"));
        SessionManager.setCurrentUser(other);
        assertThrows(SecurityException.class, () -> authService.setNewPassword(jane, "Brandnew456"));
        assertThrows(SecurityException.class, () -> authService.setNewPassword(other, "Brandnew456"),
                "Without the flag the current password is needed, through Change Password");
        SessionManager.setCurrentUser(jane);
        assertThrows(IllegalArgumentException.class, () -> authService.setNewPassword(jane, "abc"));
        assertThrows(IllegalArgumentException.class, () -> authService.setNewPassword(jane, "Password123"));

        assertTrue(new UserRepository().findById(jane.getUserID()).isMustChangePassword());
        assertNotNull(authService.login("jdoe", "Password123".toCharArray()));
    }

    @Test
    void changingThePasswordFromTheProfileAlsoClearsTheFlag() {
        AuthenticationService authService = new AuthenticationService();
        User jane = registerJane(authService);
        jane.setMustChangePassword(true);
        new UserRepository().updateUser(jane);
        SessionManager.setCurrentUser(jane);

        assertTrue(authService.changePassword(jane, "Password123", "Brandnew456"));

        assertFalse(new UserRepository().findById(jane.getUserID()).isMustChangePassword());
    }

    @Test
    void onlyAnAccountCreatedBySomeoneElseMustChangeItsFirstPassword() {
        AuthenticationService authService = new AuthenticationService();
        User jane = registerJane(authService);
        SessionManager.setCurrentUser(new AdminStaff("U900", "boss", "x", "Boss", "M", "0123456789", "boss@example.com", "ADMIN"));
        User doctor = authService.register(new Doctor(null, "drwho", "Password123",
                "Dr Who", "M", "0123456789", "who@example.com", "DOCTOR"));

        UserRepository users = new UserRepository();
        assertFalse(users.findById(jane.getUserID()).isMustChangePassword());
        assertTrue(users.findById(doctor.getUserID()).isMustChangePassword());
    }

    @Test
    void aPasswordResetRequestReachesEveryAdminWithoutALogin() {
        AdminStaff admin = new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN");
        new UserRepository().addUser(admin);
        AuthenticationService authService = new AuthenticationService();
        User jane = registerJane(authService);
        SessionManager.setCurrentUser(admin);
        int before = new NotificationService().getInbox("U001").size();
        SessionManager.logout();

        authService.requestPasswordReset("JDOE");
        authService.requestPasswordReset(jane.getUserID());
        authService.requestPasswordReset("nobody");
        assertThrows(IllegalArgumentException.class, () -> authService.requestPasswordReset("  "));

        SessionManager.setCurrentUser(admin);
        List<Notification> inbox = new NotificationService().getInbox("U001");
        assertEquals(before + 1, inbox.size(), "A repeated request or an unknown name must not add another notification");
        assertEquals("ACCOUNT", inbox.get(before).getType());
        assertEquals("Jane Doe (" + jane.getUserID() + ") asked for a password reset.", inbox.get(before).getMessage());

        new NotificationService().markAsRead(inbox.get(before));
        SessionManager.logout();
        authService.requestPasswordReset("JDOE");
        SessionManager.setCurrentUser(admin);
        assertEquals(before + 2, new NotificationService().getInbox("U001").size(),
                "Once the admin has read the request, asking again notifies them again");
    }
}
