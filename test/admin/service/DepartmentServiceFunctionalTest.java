package admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import admin.model.AdminStaff;
import admin.model.Department;
import admin.repository.DepartmentRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import medicalrecord.model.MedicalManager;
import notification.model.Notification;
import notification.service.NotificationService;
import patient.model.Patient;
import shared.repository.UserRepository;

class DepartmentServiceFunctionalTest {

    private final DepartmentService service = new DepartmentService();
    private final AdminStaff admin = new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN");

    @BeforeEach
    void resetFiles() throws IOException {
        Files.createDirectories(Path.of(FileConstants.DEPARTMENTS_FILE).getParent());
        Files.deleteIfExists(Path.of(FileConstants.DEPARTMENTS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.NOTIFICATIONS_FILE));
        SessionManager.setCurrentUser(admin);
    }

    @Test
    void addingANameThatDiffersOnlyInCaseOrSpacesIsRejected() {
        assertNotNull(service.addDepartment("Cardiology", "Heart care"));

        assertThrows(IllegalArgumentException.class, () -> service.addDepartment("  cardiology ", "Again"));
        assertEquals(1, service.getAllDepartments().size());
    }

    @Test
    void renamingOntoAnotherDepartmentsNameIsRejected() {
        service.addDepartment("Cardiology", "Heart care");
        Department neuro = service.addDepartment("Neurology", "Brain care");

        assertThrows(IllegalArgumentException.class,
                () -> service.updateDepartment(neuro.getDepartmentId(), "CARDIOLOGY", "Brain care"));
        assertEquals("Neurology", service.getDepartment(neuro.getDepartmentId()).getName());
    }

    @Test
    void aDepartmentMayChangeTheCaseOfItsOwnName() {
        Department cardio = service.addDepartment("cardiology", "Heart care");

        assertTrue(service.updateDepartment(cardio.getDepartmentId(), "Cardiology", "Heart care"));
    }

    @Test
    void aNameIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> service.addDepartment("   ", "Something"));
        Department cardio = service.addDepartment("Cardiology", "Heart care");
        assertThrows(IllegalArgumentException.class, () -> service.updateDepartment(cardio.getDepartmentId(), "", "Heart care"));
    }

    @Test
    void aDepartmentWithDoctorsCannotBeDeleted() {
        new DepartmentRepository().addDepartment(new Department("D001", "Cardiology", "Heart care", java.util.List.of("U002")));
        new DepartmentRepository().addDepartment(new Department("D002", "Empty", "No one here"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.deleteDepartments(new String[]{"D002", "D001"}));

        assertTrue(e.getMessage().contains("Cardiology"), "The message should say which department still has doctors");
        assertEquals(2, service.getAllDepartments().size(), "Nothing is deleted when one of the selection is refused");
        assertTrue(service.deleteDepartments(new String[]{"D002"}));
        assertNull(service.getDepartment("D002"));
    }

    @Test
    void managersCanManageDepartmentsButPatientsCannot() {
        SessionManager.setCurrentUser(new MedicalManager("U003", "mgr", "x", "Manager", "F", "0123456789", "mgr@example.com", "MANAGER"));
        assertNotNull(service.addDepartment("Cardiology", "Heart care"));

        SessionManager.setCurrentUser(new Patient("U004", "pat", "x", "Patient", "F", "0123456789", "pat@example.com", "PATIENT"));
        assertThrows(SecurityException.class, () -> service.getAllDepartments());
        assertThrows(SecurityException.class, () -> service.addDepartment("Neurology", "Brain care"));
    }

    @Test
    void assigningAndMovingADoctorKeepsThemInExactlyOneDepartment() {
        new UserRepository().addUser(new Doctor("U002", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR"));
        Department cardio = service.addDepartment("Cardiology", "Heart care");
        Department neuro = service.addDepartment("Neurology", "Brain care");

        assertTrue(service.assignDoctor("U002", cardio.getDepartmentId()));
        assertThrows(IllegalArgumentException.class, () -> service.assignDoctor("U002", neuro.getDepartmentId()));
        assertTrue(service.moveDoctor("U002", neuro.getDepartmentId()));

        assertEquals(neuro.getDepartmentId(), service.getDepartmentOfDoctor("U002").getDepartmentId());
        assertTrue(service.getDepartment(cardio.getDepartmentId()).getDoctorIds().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.assignDoctor("U001", cardio.getDepartmentId()),
                "Only a DOCTOR user can join a department");
    }

    @Test
    void theDoctorIsToldWhenTheirDepartmentChanges() {
        Doctor tan = new Doctor("U002", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR");
        new UserRepository().addUser(tan);
        Department cardio = service.addDepartment("Cardiology", "Heart care");
        Department neuro = service.addDepartment("Neurology", "Brain care");

        service.assignDoctor("U002", cardio.getDepartmentId());
        service.moveDoctor("U002", neuro.getDepartmentId());
        service.unassignDoctors(new String[]{"U002"});

        assertTrue(new NotificationService().getInbox("U001").isEmpty());
        SessionManager.setCurrentUser(tan);
        List<Notification> inbox = new NotificationService().getInbox("U002");
        assertEquals(3, inbox.size());
        assertEquals("ASSIGNMENT", inbox.get(0).getType());
        assertEquals("You have been assigned to the Cardiology department.", inbox.get(0).getMessage());
        assertEquals("You have been moved from Cardiology to Neurology.", inbox.get(1).getMessage());
        assertEquals("You have been removed from the Neurology department.", inbox.get(2).getMessage());
    }
}
