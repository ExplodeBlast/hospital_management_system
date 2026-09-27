package admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import admin.model.DoctorManagerAssignment;
import admin.repository.ConsultationRateRepository;
import admin.repository.DepartmentRepository;
import admin.repository.DoctorManagerRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import auth.service.AuthenticationService;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import medicalrecord.model.MedicalRecord;
import medicalrecord.repository.MedicalRecordRepository;
import notification.model.Notification;
import notification.service.NotificationService;
import patient.model.Feedback;
import patient.repository.FeedbackRepository;
import shared.model.User;
import shared.repository.UserRepository;

class UserServiceFunctionalTest {

    private final UserService service = new UserService();
    private final AdminStaff admin = new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN");

    @BeforeEach
    void reset() throws IOException {
        Files.createDirectories(Path.of(FileConstants.USERS_FILE).getParent());
        for (String file : new String[]{FileConstants.USERS_FILE, FileConstants.CONSULTATION_RATES_FILE,
                FileConstants.DEPARTMENTS_FILE, FileConstants.DOCTOR_MANAGERS_FILE, FileConstants.APPOINTMENTS_FILE,
                FileConstants.MEDICAL_RECORDS_FILE, FileConstants.BILLING_FILE, FileConstants.FEEDBACK_FILE,
                FileConstants.DOCTOR_SHIFTS_FILE, FileConstants.ID_COUNTERS_FILE, FileConstants.NOTIFICATIONS_FILE}) {
            Files.deleteIfExists(Path.of(file));
        }
        new UserRepository().addUser(admin);
        SessionManager.setCurrentUser(admin);
    }

    private User addDoctor(String username, String rate) {
        return service.addUser(username, "Password123", "Dr " + username, "M", "0123456789",
                username + "@example.com", "DOCTOR", rate);
    }

    private User addPatient(String username) {
        return service.addUser(username, "Password123", "Patient " + username, "F", "0123456789",
                username + "@example.com", "PATIENT", "");
    }

    @Test
    void addingADoctorSavesTheirRateAndTheChosenPassword() {
        User doctor = addDoctor("drtan", "80");

        assertNotNull(doctor);
        assertEquals("U002", doctor.getUserID(), "The new ID is returned so the screen can show it");
        assertEquals(80.0, new ConsultationRateRepository().findByDoctorId("U002").getAmount());
        User loggedIn = new AuthenticationService().login("drtan", "Password123".toCharArray());
        assertNotNull(loggedIn, "The initial password the admin typed must work");
        assertTrue(loggedIn.isMustChangePassword(), "The doctor must replace the password the admin chose");
    }

    @Test
    void aNewUserIsWelcomedAndTheAdminIsNotNotified() {
        User created = addPatient("mia");

        assertTrue(new NotificationService().getInbox("U001").isEmpty());
        SessionManager.setCurrentUser(created);
        List<Notification> inbox = new NotificationService().getInbox(created.getUserID());
        assertEquals(1, inbox.size());
        assertEquals("ACCOUNT", inbox.get(0).getType());
        assertEquals("Welcome, Patient mia. An admin has created your patient account (" + created.getUserID() + ").",
                inbox.get(0).getMessage());
    }

    @Test
    void aDoctorWithoutAValidRateIsNotCreated() {
        assertThrows(IllegalArgumentException.class, () -> addDoctor("drtan", ""));
        assertThrows(IllegalArgumentException.class, () -> addDoctor("drtan", "-10"));
        assertThrows(IllegalArgumentException.class, () -> addDoctor("drtan", "abc"));

        assertEquals(1, service.getAllUsers().size(), "No doctor may exist without a rate");
    }

    @Test
    void theInitialPasswordMustFollowThePasswordRule() {
        assertThrows(IllegalArgumentException.class, () -> service.addUser("nurse", "123", "Nurse Joy", "F",
                "0123456789", "joy@example.com", "PATIENT", ""));
    }

    @Test
    void aDeletedUsersIdIsNeverGivenToTheNextUser() {
        User first = addDoctor("drtan", "80");
        new DepartmentRepository().addDepartment(new Department("D001", "Cardiology", "Heart care", List.of(first.getUserID())));

        assertTrue(service.deleteUsers(new String[]{first.getUserID()}));
        User second = addDoctor("drlee", "120");

        assertNotEquals(first.getUserID(), second.getUserID());
        assertEquals(120.0, new ConsultationRateRepository().findByDoctorId(second.getUserID()).getAmount());
        assertTrue(new DepartmentRepository().findById("D001").getDoctorIds().isEmpty(),
                "The new doctor must not inherit the deleted doctor's department");
    }

    @Test
    void deletingADoctorCleansUpTheirRateDepartmentManagerAndShifts() {
        User doctor = addDoctor("drtan", "80");
        String id = doctor.getUserID();
        new DepartmentRepository().addDepartment(new Department("D001", "Cardiology", "Heart care", List.of(id)));
        new DoctorManagerRepository().add(new DoctorManagerAssignment(id, "U009"));
        new DoctorShiftRepository().create(new DoctorShift("SH001", id, "2030-01-01", "09:00", "12:00"));

        assertTrue(service.deleteUsers(new String[]{id}));

        assertNull(service.getUser(id));
        assertNull(new ConsultationRateRepository().findByDoctorId(id));
        assertTrue(new DepartmentRepository().findById("D001").getDoctorIds().isEmpty());
        assertNull(new DoctorManagerRepository().findByDoctorId(id));
        assertTrue(new DoctorShiftRepository().findByDoctorID(id).isEmpty());
    }

    @Test
    void deletingAManagerRemovesTheirDoctorAssignments() {
        User manager = service.addUser("mgr", "Password123", "Manager", "F", "0123456789", "mgr@example.com", "MANAGER", "");
        new DoctorManagerRepository().add(new DoctorManagerAssignment("U050", manager.getUserID()));

        assertTrue(service.deleteUsers(new String[]{manager.getUserID()}));

        assertTrue(new DoctorManagerRepository().findAll().isEmpty());
    }

    @Test
    void usersWithHistoryAreNotDeleted() {
        User doctor = addDoctor("drtan", "80");
        User withAppointment = addPatient("appt");
        User withRecord = addPatient("record");
        User withBill = addPatient("bill");
        User withFeedback = addPatient("feedback");
        new AppointmentRepository().addAppointment(new Appointment("A001", withAppointment.getUserID(), doctor.getUserID(),
                "2030-01-01", "10:00", "BOOKED"));
        new MedicalRecordRepository().save(new MedicalRecord("MR001", withRecord.getUserID(), "U099", "2030-01-01",
                "BP 120/80", "Flu", "Rest", "", "", ""));
        new BillingRepository().add(new Billing("B001", withBill.getUserID(), 80, 0, 80, "U099", 0, ""));
        new FeedbackRepository().addFeedback(new Feedback(withFeedback.getUserID(), "U099", 5, "Great"));

        for (User user : List.of(doctor, withAppointment, withRecord, withBill, withFeedback)) {
            assertThrows(IllegalArgumentException.class, () -> service.deleteUsers(new String[]{user.getUserID()}),
                    user.getUsername() + " has history and must be kept");
            assertNotNull(service.getUser(user.getUserID()));
        }
        assertNotNull(new ConsultationRateRepository().findByDoctorId(doctor.getUserID()),
                "A refused delete must not clean anything up either");
    }

    @Test
    void multiDeleteIsAllOrNothing() {
        User free = addPatient("free");
        User busy = addPatient("busy");
        new BillingRepository().add(new Billing("B001", busy.getUserID(), 80, 0, 80, "U099", 0, ""));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.deleteUsers(new String[]{free.getUserID(), busy.getUserID()}));

        assertTrue(e.getMessage().contains(busy.getUserID()));
        assertNotNull(service.getUser(free.getUserID()), "The deletable user must survive when another in the selection is refused");
    }

    @Test
    void anAdminCannotDeleteTheirOwnAccount() {
        User patient = addPatient("free");

        assertThrows(IllegalArgumentException.class, () -> service.deleteUsers(new String[]{patient.getUserID(), "U001"}));
        assertNotNull(service.getUser("U001"));
        assertNotNull(service.getUser(patient.getUserID()));
    }

    @Test
    void editingAUserChecksDuplicatesAndReportsNoChanges() {
        addPatient("taken");
        User patient = addPatient("mine");

        assertThrows(IllegalArgumentException.class, () -> service.updateUser(patient.getUserID(), "TAKEN",
                patient.getFullName(), "F", "0123456789", patient.getEmail()));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.updateUser(patient.getUserID(),
                "mine", patient.getFullName(), "F", "0123456789", patient.getEmail()));
        assertEquals("No changes were made to the user.", e.getMessage());
        assertTrue(service.updateUser(patient.getUserID(), "mine2", patient.getFullName(), "F", "0123456789", patient.getEmail()));
    }

    @Test
    void anAdminEditingThemselvesUpdatesTheLoggedInUser() {
        assertTrue(service.updateUser("U001", "admin", "New Name", "M", "0123456789", "admin@example.com"));

        assertEquals("New Name", SessionManager.getCurrentUser().getFullName());
        assertEquals("New Name", service.getUser("U001").getFullName());
    }

    @Test
    void anAdminCannotGiveAUserAnIdLikeUsername() {
        assertThrows(IllegalArgumentException.class, () -> addPatient("U050"));
        User patient = addPatient("pat");

        assertThrows(IllegalArgumentException.class, () -> service.updateUser(patient.getUserID(), "u7",
                patient.getFullName(), "F", "0123456789", patient.getEmail()));
        assertEquals("pat", service.getUser(patient.getUserID()).getUsername());
    }

    @Test
    void deletingAMissingUserSaysItWasNotFound() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.deleteUsers(new String[]{"U999"}));

        assertEquals("User U999 was not found.", e.getMessage());
    }

    @Test
    void onlyAnAdminCanManageUsers() {
        User patient = addPatient("pat");
        SessionManager.setCurrentUser(patient);

        assertThrows(SecurityException.class, () -> service.getAllUsers());
        assertThrows(SecurityException.class, () -> addDoctor("drtan", "80"));
        assertThrows(SecurityException.class, () -> service.deleteUsers(new String[]{"U001"}));
    }

    @Test
    void resettingAPasswordGivesATemporaryOneThatMustBeReplaced() {
        User patient = addPatient("mia");

        String temporaryPassword = service.resetPassword(patient.getUserID());

        assertEquals(8, temporaryPassword.length());
        assertNotEquals(temporaryPassword, service.resetPassword(patient.getUserID()));
        temporaryPassword = service.resetPassword(patient.getUserID());
        AuthenticationService authService = new AuthenticationService();
        assertNull(authService.login("mia", "Password123".toCharArray()));
        User loggedIn = authService.login("mia", temporaryPassword.toCharArray());
        assertTrue(loggedIn.isMustChangePassword());
        assertTrue(new UserRepository().findById(patient.getUserID()).isMustChangePassword());
        SessionManager.setCurrentUser(loggedIn);
        List<Notification> inbox = new NotificationService().getInbox(patient.getUserID());
        assertEquals("An admin reset your password. You will need to set a new one at your next login.",
                inbox.get(inbox.size() - 1).getMessage());
    }

    @Test
    void resettingAPasswordIsRefusedForYourselfAMissingUserAndNonAdmins() {
        User patient = addPatient("mia");

        assertThrows(IllegalArgumentException.class, () -> service.resetPassword("U001"));
        assertThrows(IllegalArgumentException.class, () -> service.resetPassword("U999"));
        SessionManager.setCurrentUser(patient);
        assertThrows(SecurityException.class, () -> service.resetPassword(patient.getUserID()));

        assertEquals("x", new UserRepository().findById("U001").getPassword());
        assertNotNull(new AuthenticationService().login("mia", "Password123".toCharArray()));
    }
}
