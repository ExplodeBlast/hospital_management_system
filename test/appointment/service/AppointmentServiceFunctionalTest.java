package appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import appointment.model.Appointment;
import common.constants.FileConstants;

class AppointmentServiceFunctionalTest {
    private final AppointmentService appointments = new AppointmentService();

    @BeforeEach
    void resetFiles() throws IOException {
        Path file = Path.of(FileConstants.APPOINTMENTS_FILE);
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
    }

    @Test
    void rescheduleMovesTheAppointmentToTheNewSlot() {
        Appointment booked = appointments.bookAppointment("P001", "U001", "2026-10-01", "09:00");

        assertTrue(appointments.rescheduleAppointment(booked.getAppointmentId(), "2026-10-02", "14:30"));

        Appointment moved = appointments.getAppointment(booked.getAppointmentId());
        assertEquals("2026-10-02", moved.getDate());
        assertEquals("14:30", moved.getTime());
        assertEquals("RESCHEDULED", moved.getStatus());
    }

    @Test
    void rescheduleRejectsSlotAnotherPatientHolds() {
        appointments.bookAppointment("P001", "U001", "2026-10-01", "09:00");
        Appointment second = appointments.bookAppointment("P002", "U001", "2026-10-01", "10:00");

        assertFalse(appointments.rescheduleAppointment(second.getAppointmentId(), "2026-10-01", "09:00"));

        Appointment unchanged = appointments.getAppointment(second.getAppointmentId());
        assertEquals("10:00", unchanged.getTime());
        assertEquals("BOOKED", unchanged.getStatus());
    }

    @Test
    void rescheduledSlotCannotBeDoubleBooked() {
        Appointment booked = appointments.bookAppointment("P001", "U001", "2026-10-01", "09:00");
        appointments.rescheduleAppointment(booked.getAppointmentId(), "2026-10-02", "14:30");

        assertNull(appointments.bookAppointment("P002", "U001", "2026-10-02", "14:30"));
        // and the slot it moved away from is free again
        assertEquals("BOOKED", appointments.bookAppointment("P002", "U001", "2026-10-01", "09:00").getStatus());
    }

    @Test
    void cannotRescheduleCancelledAppointment() {
        Appointment booked = appointments.bookAppointment("P001", "U001", "2026-10-01", "09:00");
        appointments.cancelAppointment(booked.getAppointmentId());

        assertFalse(appointments.rescheduleAppointment(booked.getAppointmentId(), "2026-10-02", "14:30"));
        assertEquals("CANCELLED", appointments.getAppointment(booked.getAppointmentId()).getStatus());
    }
}
