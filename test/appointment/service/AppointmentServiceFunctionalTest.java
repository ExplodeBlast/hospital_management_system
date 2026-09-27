package appointment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import notification.model.Notification;
import notification.service.NotificationService;
import patient.model.Patient;
import shared.model.User;
import shared.repository.UserRepository;

class AppointmentServiceFunctionalTest {
    private final AppointmentService appointments = new AppointmentService();
    private final AppointmentRepository appointmentFile = new AppointmentRepository();
    private final UserRepository users = new UserRepository();

    private final String day1 = LocalDate.now().plusDays(7).toString();
    private final String day2 = LocalDate.now().plusDays(8).toString();
    private final String noShiftDay = LocalDate.now().plusDays(9).toString();

    private final User doctorTan = new Doctor("U001", "tan", "x", "Dr Tan", "M", "0123456789", "tan@h.com", "DOCTOR");
    private final User doctorLim = new Doctor("U002", "lim", "x", "Dr Lim", "F", "0123456789", "lim@h.com", "DOCTOR");
    private final User ali = new Patient("P001", "ali", "x", "Ali", "M", "0123456789", "ali@h.com", "PATIENT");
    private final User siti = new Patient("P002", "siti", "x", "Siti", "F", "0123456789", "siti@h.com", "PATIENT");

    @BeforeEach
    void resetFiles() throws IOException {
        Path file = Path.of(FileConstants.APPOINTMENTS_FILE);
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.DOCTOR_SHIFTS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.NOTIFICATIONS_FILE));

        users.addUser(doctorTan);
        users.addUser(doctorLim);
        users.addUser(ali);
        users.addUser(siti);

        DoctorShiftRepository shifts = new DoctorShiftRepository();
        shifts.create(new DoctorShift("SH001", "U001", day1, "09:00", "17:00"));
        shifts.create(new DoctorShift("SH002", "U001", day2, "09:00", "17:00"));
        shifts.create(new DoctorShift("SH003", "U002", day1, "08:00", "12:00"));

        SessionManager.setCurrentUser(ali);
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void rescheduleMovesTheAppointmentToTheNewSlot() {
        Appointment booked = appointments.bookAppointment("P001", "U001", day1, "09:00");

        assertTrue(appointments.rescheduleAppointment(booked.getAppointmentId(), day2, "14:30"));

        Appointment moved = appointments.getAppointment(booked.getAppointmentId());
        assertEquals(day2, moved.getDate());
        assertEquals("14:30", moved.getTime());
        assertEquals("RESCHEDULED", moved.getStatus());
    }

    @Test
    void theDoctorIsToldWhenAPatientBooksMovesOrCancels() {
        Appointment booked = appointments.bookAppointment("P001", "U001", day1, "09:00");
        String id = booked.getAppointmentId();
        appointments.rescheduleAppointment(id, day2, "14:30");
        appointments.cancelAppointment(id);

        assertTrue(new NotificationService().getInbox("P001").isEmpty());
        SessionManager.setCurrentUser(doctorTan);
        List<Notification> inbox = new NotificationService().getInbox("U001");
        assertEquals(3, inbox.size());
        assertEquals("APPOINTMENT", inbox.get(0).getType());
        assertEquals("Ali booked an appointment on " + day1 + " at 09:00 (" + id + ").", inbox.get(0).getMessage());
        assertEquals("Ali moved the appointment on " + day1 + " at 09:00 to " + day2 + " at 14:30 (" + id + ").",
                inbox.get(1).getMessage());
        assertEquals("Ali cancelled the appointment on " + day2 + " at 14:30 (" + id + ").", inbox.get(2).getMessage());
    }

    @Test
    void rescheduleRejectsSlotAnotherPatientHolds() {
        appointments.bookAppointment("P001", "U001", day1, "09:00");
        SessionManager.setCurrentUser(siti);
        Appointment second = appointments.bookAppointment("P002", "U001", day1, "10:00");

        assertThrows(IllegalArgumentException.class,
                () -> appointments.rescheduleAppointment(second.getAppointmentId(), day1, "09:00"));

        Appointment unchanged = appointments.getAppointment(second.getAppointmentId());
        assertEquals("10:00", unchanged.getTime());
        assertEquals("BOOKED", unchanged.getStatus());
    }

    @Test
    void rescheduledSlotCannotBeDoubleBooked() {
        Appointment booked = appointments.bookAppointment("P001", "U001", day1, "09:00");
        appointments.rescheduleAppointment(booked.getAppointmentId(), day2, "14:30");

        SessionManager.setCurrentUser(siti);
        assertThrows(IllegalArgumentException.class,
                () -> appointments.bookAppointment("P002", "U001", day2, "14:30"));
        // and the slot it moved away from is free again
        assertEquals("BOOKED", appointments.bookAppointment("P002", "U001", day1, "09:00").getStatus());
    }

    @Test
    void cannotRescheduleCancelledAppointment() {
        Appointment booked = appointments.bookAppointment("P001", "U001", day1, "09:00");
        appointments.cancelAppointment(booked.getAppointmentId());

        assertThrows(IllegalArgumentException.class,
                () -> appointments.rescheduleAppointment(booked.getAppointmentId(), day2, "14:30"));
        assertEquals("CANCELLED", appointments.getAppointment(booked.getAppointmentId()).getStatus());
    }

    @Test
    void rejectsImpossibleDatesAndTimes() {
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", "2026-13-45", "09:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", "2026-02-30", "09:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", day1, "25:99"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", day1, "9am"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", "", "09:00"));

        assertTrue(appointmentFile.getAllAppointments().isEmpty());
    }

    @Test
    void rejectsDatesAndTimesInThePast() {
        String yesterday = LocalDate.now().minusDays(1).toString();
        String today = LocalDate.now().toString();

        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", yesterday, "10:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", today, "00:00"));
        assertTrue(appointmentFile.getAllAppointments().isEmpty());
    }

    @Test
    void doctorMustExistAndBeADoctor() {
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U999", day1, "09:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "P002", day1, "09:00"));
    }

    @Test
    void slotMustBeInsideTheDoctorsShift() {
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", day1, "08:30"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", day1, "17:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", noShiftDay, "10:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U001", day1, "16:59"),
                "A 30-minute slot starting at 16:59 runs past the 17:00 shift end");

        assertEquals("BOOKED", appointments.bookAppointment("P001", "U001", day1, "16:30").getStatus());
    }

    @Test
    void appointmentsLessThanThirtyMinutesApartClash() {
        appointments.bookAppointment("P001", "U001", day1, "10:00");
        SessionManager.setCurrentUser(siti);

        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P002", "U001", day1, "10:01"));
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P002", "U001", day1, "09:31"));
        assertTrue(appointments.hasConflict("U001", day1, "10:29"));
        assertEquals("BOOKED", appointments.bookAppointment("P002", "U001", day1, "10:30").getStatus());
        assertEquals("BOOKED", appointments.bookAppointment("P002", "U001", day1, "09:30").getStatus());

        SessionManager.setCurrentUser(ali);
        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U002", day1, "10:15"),
                "The same patient cannot be in two appointments that overlap");
    }

    @Test
    void reschedulingToTheSameSlotSaysSoAndASmallMoveIgnoresItself() {
        Appointment booked = appointments.bookAppointment("P001", "U001", day1, "10:00");
        String id = booked.getAppointmentId();

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> appointments.rescheduleAppointment(id, day1, "10:00"));
        assertEquals("That is already the appointment's date and time.", e.getMessage());

        assertTrue(appointments.rescheduleAppointment(id, day1, "10:15"));
        assertEquals("10:15", appointmentFile.findById(id).getTime());
    }

    @Test
    void doctorCannotBeDoubleBooked() {
        appointments.bookAppointment("P001", "U001", day1, "09:00");
        SessionManager.setCurrentUser(siti);

        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P002", "U001", day1, "09:00"));
    }

    @Test
    void patientCannotHoldTwoActiveAppointmentsAtTheSameTime() {
        Appointment first = appointments.bookAppointment("P001", "U001", day1, "09:00");

        assertThrows(IllegalArgumentException.class, () -> appointments.bookAppointment("P001", "U002", day1, "09:00"));

        appointments.cancelAppointment(first.getAppointmentId());
        assertEquals("BOOKED", appointments.bookAppointment("P001", "U002", day1, "09:00").getStatus());
    }

    @Test
    void onlyTheLoggedInPatientCanBookForThemselves() {
        assertThrows(SecurityException.class, () -> appointments.bookAppointment("P002", "U001", day1, "09:00"));

        SessionManager.setCurrentUser(doctorTan);
        assertThrows(SecurityException.class, () -> appointments.bookAppointment("P001", "U001", day1, "09:00"));

        SessionManager.logout();
        assertThrows(SecurityException.class, () -> appointments.bookAppointment("P001", "U001", day1, "09:00"));
    }

    @Test
    void patientCannotCancelOrRescheduleAnotherPatientsAppointment() {
        Appointment booked = appointments.bookAppointment("P001", "U001", day1, "09:00");
        SessionManager.setCurrentUser(siti);

        assertThrows(SecurityException.class, () -> appointments.cancelAppointment(booked.getAppointmentId()));
        assertThrows(SecurityException.class,
                () -> appointments.rescheduleAppointment(booked.getAppointmentId(), day2, "10:00"));
        assertThrows(SecurityException.class, () -> appointments.getAppointment(booked.getAppointmentId()));
        assertThrows(SecurityException.class, () -> appointments.getPatientAppointments("P001"));

        assertEquals("BOOKED", appointmentFile.findById(booked.getAppointmentId()).getStatus());
    }

    @Test
    void cannotCancelCompletedOrAlreadyCancelledAppointment() {
        Appointment done = appointments.bookAppointment("P001", "U001", day1, "09:00");
        done.setStatus("COMPLETED");
        appointmentFile.updateAppointment(done);
        Appointment other = appointments.bookAppointment("P001", "U001", day1, "10:00");
        appointments.cancelAppointment(other.getAppointmentId());

        assertThrows(IllegalArgumentException.class, () -> appointments.cancelAppointment(done.getAppointmentId()));
        assertThrows(IllegalArgumentException.class, () -> appointments.cancelAppointment(other.getAppointmentId()));
        assertEquals("COMPLETED", appointmentFile.findById(done.getAppointmentId()).getStatus());
    }

    @Test
    void cannotRescheduleCompletedAppointment() {
        Appointment done = appointments.bookAppointment("P001", "U001", day1, "09:00");
        done.setStatus("COMPLETED");
        appointmentFile.updateAppointment(done);

        assertThrows(IllegalArgumentException.class,
                () -> appointments.rescheduleAppointment(done.getAppointmentId(), day2, "10:00"));
    }

    @Test
    void rescheduleGetsTheSameChecksAsBooking() {
        Appointment booked = appointments.bookAppointment("P001", "U001", day1, "09:00");
        String id = booked.getAppointmentId();

        assertThrows(IllegalArgumentException.class, () -> appointments.rescheduleAppointment(id, "2026-02-30", "10:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.rescheduleAppointment(id, day2, "25:99"));
        assertThrows(IllegalArgumentException.class,
                () -> appointments.rescheduleAppointment(id, LocalDate.now().minusDays(1).toString(), "10:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.rescheduleAppointment(id, day2, "18:00"));
        assertThrows(IllegalArgumentException.class, () -> appointments.rescheduleAppointment(id, noShiftDay, "10:00"));

        Appointment unchanged = appointmentFile.findById(id);
        assertEquals(day1, unchanged.getDate());
        assertEquals("BOOKED", unchanged.getStatus());
    }

    @Test
    void showsTheDoctorsShiftsForADate() {
        assertEquals(1, appointments.getDoctorShifts("U001", day1).size());
        assertEquals("08:00", appointments.getDoctorShifts("U002", day1).get(0).getStartTime());
        assertTrue(appointments.getDoctorShifts("U002", day2).isEmpty());
    }

    @Test
    void availableDatesAreTheDoctorsUpcomingShiftDaysInOrder() {
        String soon = LocalDate.now().plusDays(3).toString();
        DoctorShiftRepository shifts = new DoctorShiftRepository();
        shifts.create(new DoctorShift("SH004", "U001", day2, "18:00", "19:00"));
        shifts.create(new DoctorShift("SH005", "U001", LocalDate.now().minusDays(1).toString(), "09:00", "17:00"));
        shifts.create(new DoctorShift("SH006", "U001", soon, "09:00", "17:00"));

        assertEquals(List.of(soon, day1, day2), appointments.getAvailableDates("U001"));
        assertEquals(List.of(day1), appointments.getAvailableDates("U002"));
    }

    @Test
    void availableTimesAreTheFreeSlotsInsideTheShift() {
        SessionManager.setCurrentUser(siti);
        Appointment taken = appointments.bookAppointment("P002", "U002", day1, "09:00");
        SessionManager.setCurrentUser(ali);
        appointments.bookAppointment("P001", "U001", day1, "11:00");

        assertEquals(List.of("08:00", "08:30", "09:30", "10:00", "10:30", "11:30"),
                appointments.getAvailableTimes("U002", day1));
        assertTrue(appointments.getAvailableTimes("U002", noShiftDay).isEmpty());

        SessionManager.setCurrentUser(siti);
        appointments.cancelAppointment(taken.getAppointmentId());
        assertTrue(appointments.getAvailableTimes("U002", day1).contains("09:00"));
    }

    @Test
    void everyAvailableTimeCanBeBooked() {
        List<String> times = appointments.getAvailableTimes("U002", day1);

        assertEquals(8, times.size());
        for (String time : times) {
            assertEquals("BOOKED", appointments.bookAppointment("P001", "U002", day1, time).getStatus());
        }
        assertTrue(appointments.getAvailableTimes("U002", day1).isEmpty());
    }

    @Test
    void pastTimesTodayAreLeftOut() {
        String today = LocalDate.now().toString();
        new DoctorShiftRepository().create(new DoctorShift("SH004", "U002", today, "00:00", "23:59"));

        List<String> times = appointments.getAvailableTimes("U002", today);
        assertFalse(times.contains("00:00"));
        for (String time : times) {
            assertTrue(LocalTime.parse(time).isAfter(LocalTime.now()));
        }
    }
}
