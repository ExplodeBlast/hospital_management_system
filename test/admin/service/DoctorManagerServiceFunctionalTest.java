package admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import medicalrecord.model.MedicalManager;
import shared.repository.UserRepository;

class DoctorManagerServiceFunctionalTest {

    private final DoctorManagerService service = new DoctorManagerService();
    private final AdminStaff admin = new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN");
    private final MedicalManager managerA = new MedicalManager("U010", "mgra", "x", "Manager A", "F", "0123456789", "a@example.com", "MANAGER");

    @BeforeEach
    void seed() throws IOException {
        Files.createDirectories(Path.of(FileConstants.USERS_FILE).getParent());
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.DOCTOR_MANAGERS_FILE));
        UserRepository users = new UserRepository();
        users.addUser(admin);
        users.addUser(new Doctor("U002", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR"));
        users.addUser(managerA);
        users.addUser(new MedicalManager("U011", "mgrb", "x", "Manager B", "M", "0123456789", "b@example.com", "MANAGER"));
        SessionManager.setCurrentUser(admin);
    }

    @Test
    void adminCanAssignReassignAndUnassignADoctor() {
        assertTrue(service.assignManager("U002", "U010"));
        assertEquals("U010", service.getManagerIdForDoctor("U002"));
        assertEquals(List.of("U002"), service.getDoctorIdsForManager("U010"));

        assertTrue(service.reassignManager("U002", "U011"));
        assertEquals("U011", service.getManagerIdForDoctor("U002"));
        assertTrue(service.getDoctorIdsForManager("U010").isEmpty());

        assertTrue(service.unassignManager("U002"));
        assertNull(service.getManagerIdForDoctor("U002"));
    }

    @Test
    void onlyADoctorCanBeAssignedAndOnlyToAManager() {
        assertThrows(IllegalArgumentException.class, () -> service.assignManager("U010", "U011"), "U010 is not a doctor");
        assertThrows(IllegalArgumentException.class, () -> service.assignManager("U002", "U001"), "U001 is not a manager");
        assertThrows(IllegalArgumentException.class, () -> service.assignManager("U999", "U010"));
    }

    @Test
    void aDoctorHasOnlyOneManager() {
        service.assignManager("U002", "U010");

        assertThrows(IllegalArgumentException.class, () -> service.assignManager("U002", "U011"));
        assertThrows(IllegalArgumentException.class, () -> service.reassignManager("U002", "U010"));
    }

    @Test
    void onlyAnAdminCanChangeAssignments() {
        SessionManager.setCurrentUser(managerA);

        assertThrows(SecurityException.class, () -> service.assignManager("U002", "U010"));
        assertTrue(service.getDoctorIdsForManager("U010").isEmpty(), "A manager may still read their own doctors");
    }

    @Test
    void aManagerCannotReadAnotherManagersDoctors() {
        service.assignManager("U002", "U011");
        assertEquals(List.of("U002"), service.getDoctorIdsForManager("U011"), "An admin may read any manager's doctors");

        SessionManager.setCurrentUser(managerA);
        assertThrows(SecurityException.class, () -> service.getDoctorIdsForManager("U011"));
    }

    @Test
    void unassigningADoctorWithNoManagerIsReported() {
        assertThrows(IllegalArgumentException.class, () -> service.unassignManager("U002"));
    }
}
