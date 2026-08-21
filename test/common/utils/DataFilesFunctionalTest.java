package common.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import common.constants.FileConstants;

/**
 * Functional tests: drive the real DataFiles.ensureAdminUserExists the way
 * Main does on startup, and check the outcome against the real users.txt.
 * No mocks - runs against data/users.txt under test-sandbox/.
 */
class DataFilesFunctionalTest {

    private static final Path USERS_FILE = Path.of(FileConstants.USERS_FILE);

    @BeforeEach
    void resetUsersFile() throws IOException {
        Files.deleteIfExists(USERS_FILE);
    }

    @Test
    void createsTheAdminUserWhenTheUsersFileIsEmpty() {
        boolean ok = DataFiles.ensureAdminUserExists();

        assertTrue(ok, "Creating the admin user for the first time should succeed");
        List<String> lines = FileManager.readLines(FileConstants.USERS_FILE);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).startsWith("U001|admin|"),
                "The admin row should use the same 3-digit ID format as every other generated user ID");
        assertTrue(lines.get(0).endsWith("|ADMIN"), "The admin row must have the ADMIN role");
    }

    @Test
    void callingItAgainDoesNotCreateASecondAdminRow() {
        DataFiles.ensureAdminUserExists();

        boolean ok = DataFiles.ensureAdminUserExists();

        assertTrue(ok, "Finding an admin that already exists should still report success");
        assertEquals(1, FileManager.readLines(FileConstants.USERS_FILE).size(),
                "The admin user must not be duplicated on a second startup");
    }

    @Test
    void leavesAPreExistingAdminRowUntouched() {
        FileManager.addLine(FileConstants.USERS_FILE,
                "U001|root|somehash|Root Admin|M|0000000000|root@example.com|ADMIN");

        boolean ok = DataFiles.ensureAdminUserExists();

        assertTrue(ok);
        List<String> lines = FileManager.readLines(FileConstants.USERS_FILE);
        assertEquals(1, lines.size(), "An existing U001 row must not be duplicated");
        assertEquals("U001|root|somehash|Root Admin|M|0000000000|root@example.com|ADMIN", lines.get(0));
    }
}
