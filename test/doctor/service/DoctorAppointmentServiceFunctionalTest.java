package doctor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.ConsultationRate;
import admin.repository.ConsultationRateRepository;
import appointment.model.Appointment;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import notification.model.Notification;
import notification.service.NotificationService;
import patient.model.Patient;

class DoctorAppointmentServiceFunctionalTest {
    private static final Path APPOINTMENTS_FILE = Path.of(FileConstants.APPOINTMENTS_FILE);
    private static final Path RATES_FILE = Path.of(FileConstants.CONSULTATION_RATES_FILE);
    private final DoctorAppointmentService service = new DoctorAppointmentService();

    @BeforeEach
    void resetAppointmentsFile() throws IOException {
        Files.createDirectories(APPOINTMENTS_FILE.getParent());
        Files.deleteIfExists(APPOINTMENTS_FILE);
        Files.deleteIfExists(RATES_FILE);
        Files.deleteIfExists(Path.of(FileConstants.NOTIFICATIONS_FILE));
        SessionManager.setCurrentUser(new Doctor("U001", "drtan", "x", "Dr Tan", "M",
                "0123456789", "tan@example.com", "DOCTOR"));
    }

    @AfterEach
    void logout() throws IOException {
        SessionManager.logout();
        Files.deleteIfExists(RATES_FILE);
    }

    @Test
    void doctorOnlySeesOwnValidAppointments() throws IOException {
        Files.write(APPOINTMENTS_FILE, List.of(
                "A001|P001|U001|2026-08-12|09:00|BOOKED",
                "A002|P002|U002|2026-08-12|10:00|BOOKED",
                "malformed"));

        List<Appointment> result = service.getAppointmentsForDoctor("U001");

        assertEquals(1, result.size());
        assertEquals("A001", result.get(0).getAppointmentId());
    }

    @Test
    void blankDoctorIdIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getAppointmentsForDoctor("  "));
    }

    @Test
    void onlyBookedOrRescheduledAppointmentsCanStartConsultation() {
        assertTrue(service.canStartConsultation(appointmentWithStatus("BOOKED")));
        assertTrue(service.canStartConsultation(appointmentWithStatus("RESCHEDULED")));
        assertFalse(service.canStartConsultation(appointmentWithStatus("CANCELLED")));
        assertFalse(service.canStartConsultation(appointmentWithStatus("COMPLETED")));
        assertFalse(service.canStartConsultation(null));
    }

    @Test
    void completingAConsultationMarksOnlyTheDoctorsBookedAppointmentCompleted() throws IOException {
        Files.write(APPOINTMENTS_FILE, List.of(
                "A001|P001|U001|2026-08-12|09:00|BOOKED",
                "A002|P002|U001|2026-08-12|10:00|RESCHEDULED",
                "A003|P003|U002|2026-08-12|11:00|BOOKED"));

        Appointment appointment = service.getAppointmentsForDoctor("U001").get(0);
        service.completeConsultation("U001", appointment);

        assertEquals("COMPLETED", service.getAppointmentsForDoctor("U001").get(0).getStatus());
        assertEquals("RESCHEDULED", service.getAppointmentsForDoctor("U001").get(1).getStatus());
        assertEquals("BOOKED", Appointment.fromLine(Files.readAllLines(APPOINTMENTS_FILE).get(2)).getStatus());
    }

    @Test
    void thePatientIsToldTheirConsultationIsComplete() throws IOException {
        Files.write(APPOINTMENTS_FILE, List.of("A001|P001|U001|2026-08-12|09:00|BOOKED"));

        service.completeConsultation("U001", service.getAppointmentsForDoctor("U001").get(0));

        assertTrue(new NotificationService().getInbox("U001").isEmpty());
        SessionManager.setCurrentUser(new Patient("P001", "ali", "x", "Ali", "M", "0123456789", "ali@example.com", "PATIENT"));
        List<Notification> inbox = new NotificationService().getInbox("P001");
        assertEquals(1, inbox.size());
        assertEquals("APPOINTMENT", inbox.get(0).getType());
        assertEquals("Your consultation with Dr Tan on 2026-08-12 is complete (A001).", inbox.get(0).getMessage());
    }

    @Test
    void rejectsAnAppointmentThatCannotBeUsedForAConsultation() {
        assertThrows(IllegalArgumentException.class, () -> service.validateConsultationAppointment(
                "U001", appointmentWithStatus("COMPLETED")));
        assertThrows(SecurityException.class, () -> service.validateConsultationAppointment(
                "U001", new Appointment("A001", "P001", "U002", "2026-08-12", "09:00", "BOOKED")));
    }

    @Test
    void failedCompletionLeavesTheLoadedAppointmentStartable() {
        Appointment appointment = appointmentWithStatus("BOOKED");

        assertThrows(IllegalStateException.class, () -> service.completeConsultation("U001", appointment));

        assertEquals("BOOKED", appointment.getStatus());
    }

    @Test
    void doctorCannotReadOrCompleteAnotherDoctorsAppointments() throws IOException {
        Files.write(APPOINTMENTS_FILE, List.of("A001|P001|U002|2026-08-12|09:00|BOOKED"));

        assertThrows(SecurityException.class, () -> service.getAppointmentsForDoctor("U002"));
        assertThrows(SecurityException.class, () -> service.completeConsultation("U002",
                new Appointment("A001", "P001", "U002", "2026-08-12", "09:00", "BOOKED")));

        SessionManager.setCurrentUser(new Patient("P001", "ali", "x", "Ali", "M",
                "0123456787", "ali@example.com", "PATIENT"));
        assertThrows(SecurityException.class, () -> service.getAppointmentsForDoctor("U001"));
        assertThrows(SecurityException.class, () -> service.validateConsultationAppointment(
                "U001", appointmentWithStatus("BOOKED")));
    }

    @Test
    void futureAppointmentsCannotBeConsultedYet() {
        String tomorrow = LocalDate.now().plusDays(1).toString();
        Appointment future = new Appointment("A001", "P001", "U001", "2027-01-15", "09:00", "BOOKED");

        assertThrows(IllegalArgumentException.class, () -> service.validateConsultationAppointment("U001", future));
        assertThrows(IllegalArgumentException.class, () -> service.validateConsultationAppointment("U001",
                new Appointment("A002", "P001", "U001", tomorrow, "09:00", "BOOKED")));
        service.validateConsultationAppointment("U001",
                new Appointment("A003", "P001", "U001", LocalDate.now().toString(), "09:00", "BOOKED"));
    }

    @Test
    void consultationCannotStartUntilAdminSetsTheDoctorsRate() {
        Appointment appointment = appointmentWithStatus("BOOKED");

        IllegalStateException missingRate = assertThrows(IllegalStateException.class,
                () -> service.checkReadyForConsultation("U001", appointment));
        assertTrue(missingRate.getMessage().contains("ask Admin to set your consultation rate"));

        new ConsultationRateRepository().add(new ConsultationRate("U001", 80.0));
        service.checkReadyForConsultation("U001", appointment);
    }

    private Appointment appointmentWithStatus(String status) {
        return new Appointment("A001", "P001", "U001", "2026-08-12", "09:00", status);
    }
}
