package admin.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Facility;
import admin.model.FacilityType;
import common.constants.FileConstants;

/**
 * Functional tests: drive the real FacilityRepository against the real
 * facilities.txt under test-sandbox/. Consultation rooms, labs and X-ray
 * rooms all live in that one file, told apart by their type column.
 */
class FacilityRepositoryFunctionalTest {

    private static final Path FACILITIES_FILE = Path.of(FileConstants.FACILITIES_FILE);
    private final FacilityRepository repository = new FacilityRepository();

    @BeforeEach
    void resetFacilitiesFile() throws IOException {
        Files.createDirectories(FACILITIES_FILE.getParent());
        Files.deleteIfExists(FACILITIES_FILE);
    }

    @Test
    void findAllOnAMissingFileReturnsAnEmptyListInsteadOfThrowing() {
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void aFacilityAddedCanBeFoundById() {
        repository.addFacility(new Facility("CR001", FacilityType.CONSULTATION_ROOM, "Room 1A", "AVAILABLE"));

        Facility found = repository.findById("CR001");

        assertEquals(FacilityType.CONSULTATION_ROOM, found.getType());
        assertEquals("Room 1A", found.getName());
        assertEquals("AVAILABLE", found.getStatus());
    }

    @Test
    void findByTypeOnlyReturnsThatKindOfFacility() {
        repository.addFacility(new Facility("CR001", FacilityType.CONSULTATION_ROOM, "Room 1A", "AVAILABLE"));
        repository.addFacility(new Facility("L001", FacilityType.LAB, "Blood Lab", "AVAILABLE"));
        repository.addFacility(new Facility("XR001", FacilityType.XRAY_ROOM, "X-Ray 1", "MAINTENANCE"));
        repository.addFacility(new Facility("L002", FacilityType.LAB, "Pathology Lab", "IN_USE"));

        List<Facility> labs = repository.findByType(FacilityType.LAB);

        assertEquals(2, labs.size());
        assertEquals("Blood Lab", labs.get(0).getName());
        assertEquals("Pathology Lab", labs.get(1).getName());
    }

    @Test
    void findByIdReturnsNullWhenNoSuchFacility() {
        assertNull(repository.findById("CR999"));
    }

    @Test
    void updatingAFacilityChangesItsFieldsButKeepsItsIdAndType() {
        repository.addFacility(new Facility("L001", FacilityType.LAB, "Blood Lab", "AVAILABLE"));
        Facility toUpdate = repository.findById("L001");
        toUpdate.setName("Haematology Lab");
        toUpdate.setStatus("IN_USE");

        boolean updated = repository.updateFacility(toUpdate);

        assertTrue(updated);
        Facility saved = repository.findById("L001");
        assertEquals(FacilityType.LAB, saved.getType());
        assertEquals("Haematology Lab", saved.getName());
        assertEquals("IN_USE", saved.getStatus());
    }

    @Test
    void updateFacilityReturnsFalseWhenNoSuchFacility() {
        assertFalse(repository.updateFacility(new Facility("L999", FacilityType.LAB, "Ghost Lab", "AVAILABLE")));
    }

    @Test
    void deleteFacilityRemovesIt() {
        repository.addFacility(new Facility("XR001", FacilityType.XRAY_ROOM, "X-Ray 1", "AVAILABLE"));

        boolean deleted = repository.deleteFacility("XR001");

        assertTrue(deleted);
        assertNull(repository.findById("XR001"));
    }

    @Test
    void deleteFacilityReturnsFalseWhenNoSuchFacility() {
        assertFalse(repository.deleteFacility("XR999"));
    }

    @Test
    void aRowWithAnUnknownTypeIsSkippedRatherThanCrashing() throws IOException {
        Files.writeString(FACILITIES_FILE, "CR001|CONSULTATION_ROOM|Room 1A|AVAILABLE\nZZ001|SWIMMING_POOL|Pool|AVAILABLE\n");

        assertEquals(1, repository.findAll().size());
    }
}
