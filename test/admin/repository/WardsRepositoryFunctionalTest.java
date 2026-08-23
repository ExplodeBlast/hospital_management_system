package admin.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Ward;
import common.constants.FileConstants;

/**
 * Functional tests: drive the real WardsRepository against the real
 * wards.txt. No mocks - runs against data/wards.txt under test-sandbox/.
 */
class WardsRepositoryFunctionalTest {

    private static final Path WARDS_FILE = Path.of(FileConstants.WARDS_FILE);
    private final WardsRepository repository = new WardsRepository();

    @BeforeEach
    void resetWardsFile() throws IOException {
        Files.deleteIfExists(WARDS_FILE);
    }

    @Test
    void findAllOnAMissingFileReturnsAnEmptyListInsteadOfThrowing() {
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void aWardAddedCanBeFoundById() {
        repository.addWard(new Ward("W001", "General Ward", 20, 5));

        Ward found = repository.findById("W001");

        assertEquals("General Ward", found.getName());
        assertEquals(20, found.getCapacity());
        assertEquals(5, found.getOccupancy());
    }

    @Test
    void findByIdReturnsNullWhenNoSuchWard() {
        assertNull(repository.findById("W999"));
    }

    @Test
    void updatingAWardChangesItsFieldsButKeepsItsId() {
        repository.addWard(new Ward("W001", "General Ward", 20, 5));
        Ward toUpdate = repository.findById("W001");
        toUpdate.setOccupancy(10);

        boolean updated = repository.updateWard(toUpdate);

        assertTrue(updated);
        assertEquals(10, repository.findById("W001").getOccupancy());
    }

    @Test
    void updateWardReturnsFalseWhenNoSuchWard() {
        assertFalse(repository.updateWard(new Ward("W999", "Ghost Ward", 0, 0)));
    }

    @Test
    void deleteWardRemovesIt() {
        repository.addWard(new Ward("W001", "General Ward", 20, 5));

        boolean deleted = repository.deleteWard("W001");

        assertTrue(deleted);
        assertNull(repository.findById("W001"));
    }

    @Test
    void deleteWardReturnsFalseWhenNoSuchWard() {
        assertFalse(repository.deleteWard("W999"));
    }
}
