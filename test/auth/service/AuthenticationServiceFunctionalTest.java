package auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import shared.model.User;
import common.constants.FileConstants;
import patient.model.Patient;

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
    }

    @Test
    void newPatientCanRegisterAndThenLogIn() {
        AuthenticationService authService = new AuthenticationService();

        Patient registrationForm = new Patient(null, "jdoe", "Password123",
                "Jane Doe", "Female", "0123456789", "jane.doe@example.com", "PATIENT");

        User registered = authService.register(registrationForm);
        assertNotNull(registered, "A brand-new user should be allowed to register");
        assertNotNull(registered.getUserID(), "Registration should assign an ID");

        User loggedIn = authService.login(registered.getUserID(), "Password123".toCharArray());

        assertNotNull(loggedIn, "The just-registered user should be able to log in with the same password");
        assertEquals("jdoe", loggedIn.getUsername());
        assertEquals("PATIENT", loggedIn.getRole());
    }

    @Test
    void loginIsRejectedWithWrongPassword() {
        AuthenticationService authService = new AuthenticationService();
        User registered = authService.register(new Patient(null, "jdoe2", "Password123",
                "Jane Doe", "Female", "0123456789", "jane2@example.com", "PATIENT"));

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
                "User One", "Male", "0111111111", "duplicate@example.com", "PATIENT"));
        User second = authService.register(new Patient(null, "user2", "Password456",
                "User Two", "Male", "0222222222", "duplicate@example.com", "PATIENT"));

        assertNotNull(first, "The first registration with this email should succeed");
        assertNull(second, "A second registration with an email already in use must be rejected");
    }

    @Test
    void changedPasswordIsTheOnlyOneThatStillLogsTheUserIn() {
        AuthenticationService authService = new AuthenticationService();
        User registered = authService.register(new Patient(null, "jdoe3", "Password123",
                "Jane Doe", "F", "0123456789", "jane3@example.com", "PATIENT"));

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

        boolean changed = authService.changePassword(registered, "NotMyPassword", "NewPassword456");

        assertFalse(changed, "A password change must be refused when the current password is wrong");
        assertNotNull(authService.login(registered.getUserID(), "Password123".toCharArray()),
                "The real password must still work after a refused change");
        assertNull(authService.login(registered.getUserID(), "NewPassword456".toCharArray()),
                "The password from the refused change must not be accepted");
    }
}
