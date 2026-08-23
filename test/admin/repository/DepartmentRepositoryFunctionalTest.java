package admin.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Department;
import common.constants.FileConstants;

/**
 * Functional tests: drive the real DepartmentRepository against the real
 * departments.txt. No mocks - runs against data/departments.txt under
 * test-sandbox/.
 */
class DepartmentRepositoryFunctionalTest {

    private static final Path DEPARTMENTS_FILE = Path.of(FileConstants.DEPARTMENTS_FILE);
    private final DepartmentRepository repository = new DepartmentRepository();

    @BeforeEach
    void resetDepartmentsFile() throws IOException {
        Files.deleteIfExists(DEPARTMENTS_FILE);
    }

    @Test
    void findAllOnAMissingFileReturnsAnEmptyListInsteadOfThrowing() {
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void aDepartmentAddedWithNoDoctorsRoundTripsWithAnEmptyDoctorIdsList() {
        repository.addDepartment(new Department("D001", "Cardiology", "Heart care"));

        Department found = repository.findById("D001");

        assertEquals("Cardiology", found.getName());
        assertEquals("Heart care", found.getDescription());
        assertTrue(found.getDoctorIds().isEmpty(),
                "A freshly added department has no doctors assigned yet");
    }

    @Test
    void aDepartmentWithMultipleDoctorIdsRoundTrips() {
        repository.addDepartment(new Department("D001", "Cardiology", "Heart care", List.of("U002", "U004")));

        Department found = repository.findById("D001");

        assertEquals(List.of("U002", "U004"), found.getDoctorIds());
    }

    @Test
    void aDepartmentBuiltFromAnImmutableListCanStillHaveADoctorAssigned() {
        // The assignment screen adds to getDoctorIds() directly. The constructor
        // copies what it is given, so a List.of caller does not make that throw.
        Department department = new Department("D001", "Cardiology", "Heart care", List.of("U002"));

        department.getDoctorIds().add("U004");
        repository.addDepartment(department);

        assertEquals(List.of("U002", "U004"), repository.findById("D001").getDoctorIds());
    }

    @Test
    void aDepartmentDoesNotShareItsDoctorIdsListWithTheCaller() {
        List<String> callersList = new ArrayList<>(List.of("U002"));
        Department department = new Department("D001", "Cardiology", "Heart care", callersList);

        callersList.add("U004");

        assertEquals(List.of("U002"), department.getDoctorIds(),
                "Changing the list after construction must not change the department");
    }

    @Test
    void findByIdReturnsNullWhenNoSuchDepartment() {
        assertNull(repository.findById("D999"));
    }

    @Test
    void updatingADepartmentChangesItsFieldsButKeepsItsId() {
        repository.addDepartment(new Department("D001", "Cardiology", "Heart care"));
        Department toUpdate = repository.findById("D001");
        toUpdate.setName("Cardiac Surgery");
        toUpdate.setDescription("Heart surgery");

        boolean updated = repository.updateDepartment(toUpdate);

        assertTrue(updated);
        Department found = repository.findById("D001");
        assertEquals("Cardiac Surgery", found.getName());
        assertEquals("Heart surgery", found.getDescription());
    }

    @Test
    void updatingADepartmentPreservesItsDoctorIds() {
        repository.addDepartment(new Department("D001", "Cardiology", "Heart care", List.of("U002")));
        Department toUpdate = repository.findById("D001");
        toUpdate.setDescription("Heart and vascular care");

        repository.updateDepartment(toUpdate);

        assertEquals(List.of("U002"), repository.findById("D001").getDoctorIds(),
                "Editing name/description must not lose the assigned doctors");
    }

    @Test
    void updateDepartmentReturnsFalseWhenNoSuchDepartment() {
        assertFalse(repository.updateDepartment(new Department("D999", "Ghost", "Does not exist")));
    }

    @Test
    void deleteDepartmentRemovesIt() {
        repository.addDepartment(new Department("D001", "Cardiology", "Heart care"));

        boolean deleted = repository.deleteDepartment("D001");

        assertTrue(deleted);
        assertNull(repository.findById("D001"));
    }

    @Test
    void deleteDepartmentReturnsFalseWhenNoSuchDepartment() {
        assertFalse(repository.deleteDepartment("D999"));
    }
}
