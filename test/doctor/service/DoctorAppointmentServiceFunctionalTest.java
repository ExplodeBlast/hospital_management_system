package doctor.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import appointment.model.Appointment;
import common.constants.FileConstants;

class DoctorAppointmentServiceFunctionalTest {
    private static final Path APPOINTMENTS_FILE = Path.of(FileConstants.APPOINTMENTS_FILE);
    private final DoctorAppointmentService service = new DoctorAppointmentService();

    @BeforeEach
    void resetAppointmentsFile() throws IOException {
        Files.createDirectories(APPOINTMENTS_FILE.getParent());
        Files.deleteIfExists(APPOINTMENTS_FILE);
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

    private Appointment appointmentWithStatus(String status) {
        return new Appointment("A001", "P001", "U001", "2026-08-12", "09:00", status);
    }
}
