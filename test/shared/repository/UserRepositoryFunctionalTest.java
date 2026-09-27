package shared.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import common.constants.FileConstants;
import doctor.model.Doctor;
import shared.model.User;

/**
 * Functional tests: drive the real UserRepository against the real users.txt.
 * No mocks - runs against data/users.txt under test-sandbox/.
 */
class UserRepositoryFunctionalTest {

    private static final Path USERS_FILE = Path.of(FileConstants.USERS_FILE);
    private final UserRepository repository = new UserRepository();

    @BeforeEach
    @AfterEach
    void resetUsersFile() throws IOException {
        Files.deleteIfExists(USERS_FILE);
    }

    @Test
    void findByRoleReturnsOnlyTheUsersWithThatRole() {
        repository.addUser(new Doctor("U002", "drwho", "x", "Dr Who", "F", "0123456789", "who@example.com", "DOCTOR"));
        repository.addUser(new AdminStaff("U003", "admin2", "x", "Admin Two", "M", "0123456780", "a2@example.com", "ADMIN"));
        repository.addUser(new Doctor("U004", "drstrange", "x", "Dr Strange", "M", "0123456781", "s@example.com", "DOCTOR"));

        List<User> doctors = repository.findByRole("DOCTOR");

        assertEquals(2, doctors.size());
        assertEquals("U002", doctors.get(0).getUserID());
        assertEquals("U004", doctors.get(1).getUserID());
    }

    @Test
    void findByRoleReturnsAnEmptyListWhenNobodyHasThatRole() {
        repository.addUser(new Doctor("U002", "drwho", "x", "Dr Who", "F", "0123456789", "who@example.com", "DOCTOR"));

        assertTrue(repository.findByRole("MANAGER").isEmpty());
    }

    @Test
    void theMustChangePasswordFlagIsSavedAndReadBack() {
        Doctor flagged = new Doctor("U002", "drwho", "x", "Dr Who", "F", "0123456789", "who@example.com", "DOCTOR");
        flagged.setMustChangePassword(true);
        repository.addUser(flagged);
        repository.addUser(new AdminStaff("U003", "admin2", "x", "Admin Two", "M", "0123456780", "a2@example.com", "ADMIN"));

        assertEquals(flagged.toLine(), User.fromLine(flagged.toLine()).toLine());
        assertTrue(repository.findById("U002").isMustChangePassword());
        assertFalse(repository.findById("U003").isMustChangePassword());
    }

    @Test
    void findByRoleOnAMissingFileReturnsAnEmptyListInsteadOfThrowing() {
        assertTrue(repository.findByRole("DOCTOR").isEmpty());
    }
}
