package shared.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import auth.service.AuthenticationService;
import common.constants.FileConstants;
import patient.model.Patient;
import shared.model.User;
import shared.repository.UserRepository;

/**
 * Functional tests: drive the real ProfileService the way ProfilePanel would
 * (register, edit the details, then re-read the user), and check the outcome a
 * user would see. No mocks - runs against data/users.txt under test-sandbox/.
 */
class ProfileServiceFunctionalTest {

    private static final Path USERS_FILE = Path.of(FileConstants.USERS_FILE);

    @BeforeEach
    void resetUsersFile() throws IOException {
        Files.deleteIfExists(USERS_FILE);
    }

    /** Registers a patient the way RegisterFrame would, and returns the saved user. */
    private User registerPatient(String username, String email) {
        User registered = new AuthenticationService().register(new Patient(null, username, "Password123",
                "Jane Doe", "F", "0123456789", email, "PATIENT"));
        assertNotNull(registered, "Test setup: the patient should have registered");
        return registered;
    }

    @Test
    void editedDetailsAreThereTheNextTimeTheUserIsLoaded() {
        User user = registerPatient("jdoe", "jane@example.com");

        boolean saved = new ProfileService().updateProfile(user, "Jane Smith", "jsmith",
                "0198765432", "jane.smith@example.com", "F");

        assertTrue(saved, "Saving a valid profile edit should succeed");

        User reloaded = new UserRepository().findById(user.getUserID());
        assertEquals("Jane Smith", reloaded.getFullName());
        assertEquals("jsmith", reloaded.getUsername());
        assertEquals("0198765432", reloaded.getPhone());
        assertEquals("jane.smith@example.com", reloaded.getEmail());
        assertEquals("F", reloaded.getGender());
    }

    @Test
    void editingTheProfileLeavesTheIdRoleAndPasswordAlone() {
        AuthenticationService authService = new AuthenticationService();
        User user = registerPatient("jdoe2", "jane2@example.com");
        String originalId = user.getUserID();

        new ProfileService().updateProfile(user, "Jane Smith", "jsmith2",
                "0198765432", "jane.smith2@example.com", "F");

        User reloaded = new UserRepository().findById(originalId);
        assertNotNull(reloaded, "The user ID must not change when the profile is edited");
        assertEquals("PATIENT", reloaded.getRole(), "A profile edit must not change the user's role");
        assertNotNull(authService.login(originalId, "Password123".toCharArray()),
                "The user must still be able to log in with the same password after editing their profile");
    }

    @Test
    void aFullNameContainingTheColumnSeparatorSurvivesTheEdit() {
        User user = registerPatient("jdoe3", "jane3@example.com");

        boolean saved = new ProfileService().updateProfile(user, "Jane|Doe", "jdoe3",
                "0123456789", "jane3@example.com", "F");

        assertTrue(saved, "A name containing the column separator should still save");

        User reloaded = new UserRepository().findById(user.getUserID());
        assertEquals("Jane|Doe", reloaded.getFullName(), "The separator inside a value must be escaped, not split on");
        assertEquals("F", reloaded.getGender(), "The columns after the escaped value must not shift");
        assertEquals("PATIENT", reloaded.getRole());
    }

    @Test
    void profileEditCannotTakeAnEmailAnotherUserAlreadyHas() {
        User first = registerPatient("user1", "taken@example.com");
        User second = registerPatient("user2", "mine@example.com");

        boolean saved = new ProfileService().updateProfile(second, "Jane Doe", "user2",
                "0123456789", "taken@example.com", "F");

        assertFalse(saved, "A profile edit must not be allowed to take an email another user already has");
        assertEquals("mine@example.com", new UserRepository().findById(second.getUserID()).getEmail(),
                "The stored email must be unchanged after a refused edit");
        assertEquals("taken@example.com", new UserRepository().findById(first.getUserID()).getEmail(),
                "The other user must keep their own email");
    }

    @Test
    void keepingYourOwnEmailIsNotTreatedAsADuplicate() {
        User user = registerPatient("jdoe4", "jane4@example.com");

        boolean saved = new ProfileService().updateProfile(user, "Jane Smith", "jsmith4",
                "0198765432", "jane4@example.com", "F");

        assertTrue(saved, "Editing other fields while keeping your own email must still be allowed");
        assertEquals("Jane Smith", new UserRepository().findById(user.getUserID()).getFullName());
    }

    @Test
    void editingAUserThatIsNotInTheFileFails() {
        Patient neverRegistered = new Patient("U999", "ghost", "Password123",
                "Ghost User", "M", "0123456789", "ghost@example.com", "PATIENT");

        boolean saved = new ProfileService().updateProfile(neverRegistered, "Ghost User", "ghost",
                "0123456789", "ghost@example.com", "M");

        assertFalse(saved, "Editing a user that is not in the file must report failure");
    }
}
