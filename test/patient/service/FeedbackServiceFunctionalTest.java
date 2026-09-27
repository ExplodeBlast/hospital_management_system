package patient.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.DoctorManagerAssignment;
import admin.repository.DoctorManagerRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import medicalrecord.model.MedicalManager;
import notification.model.Notification;
import notification.service.NotificationService;
import patient.model.Feedback;
import patient.model.Patient;
import patient.repository.FeedbackRepository;
import shared.model.User;
import shared.repository.UserRepository;

class FeedbackServiceFunctionalTest {
    private final FeedbackService feedback = new FeedbackService();
    private final FeedbackRepository feedbackFile = new FeedbackRepository();
    private final AppointmentRepository appointmentFile = new AppointmentRepository();
    private final UserRepository users = new UserRepository();

    private final User doctorTan = new Doctor("U001", "tan", "x", "Dr Tan", "M", "0123456789", "tan@h.com", "DOCTOR");
    private final User doctorLim = new Doctor("U002", "lim", "x", "Dr Lim", "F", "0123456789", "lim@h.com", "DOCTOR");
    private final User ali = new Patient("P001", "ali", "x", "Ali", "M", "0123456789", "ali@h.com", "PATIENT");
    private final User siti = new Patient("P002", "siti", "x", "Siti", "F", "0123456789", "siti@h.com", "PATIENT");

    @BeforeEach
    void resetFiles() throws IOException {
        Path file = Path.of(FileConstants.FEEDBACK_FILE);
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        Files.deleteIfExists(Path.of(FileConstants.APPOINTMENTS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.DOCTOR_MANAGERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.NOTIFICATIONS_FILE));

        users.addUser(doctorTan);
        users.addUser(doctorLim);
        users.addUser(ali);
        users.addUser(siti);

        appointmentFile.addAppointment(new Appointment("APT001", "P001", "U001", "2026-08-01", "09:00", "COMPLETED"));
        appointmentFile.addAppointment(new Appointment("APT002", "P001", "U002", "2026-08-02", "09:00", "CANCELLED"));
        appointmentFile.addAppointment(new Appointment("APT003", "P001", "U002", "2026-12-02", "09:00", "BOOKED"));
        appointmentFile.addAppointment(new Appointment("APT004", "P002", "U002", "2026-08-03", "09:00", "COMPLETED"));

        SessionManager.setCurrentUser(ali);
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void ratingMustBeBetweenOneAndFive() {
        assertThrows(IllegalArgumentException.class, () -> feedback.addFeedback(new Feedback("P001", "U001", 0, "Bad")));
        assertThrows(IllegalArgumentException.class, () -> feedback.addFeedback(new Feedback("P001", "U001", 6, "Great")));
        assertTrue(feedbackFile.getAllFeedback().isEmpty());

        assertTrue(feedback.addFeedback(new Feedback("P001", "U001", 5, "Great")));
        assertEquals(5, feedbackFile.findByPatientAndDoctor("P001", "U001").getRating());
    }

    @Test
    void doctorsCannotRateThemselves() {
        SessionManager.setCurrentUser(doctorLim);
        assertThrows(SecurityException.class, () -> feedback.addFeedback(new Feedback("U002", "U002", 5, "Me")));

        SessionManager.setCurrentUser(ali);
        assertThrows(IllegalArgumentException.class, () -> feedback.addFeedback(new Feedback("P001", "P001", 5, "Me")));
        assertTrue(feedbackFile.getAllFeedback().isEmpty());
    }

    @Test
    void raterMustBeTheLoggedInPatient() {
        assertThrows(SecurityException.class, () -> feedback.addFeedback(new Feedback("P002", "U002", 1, "Fake")));

        SessionManager.logout();
        assertThrows(SecurityException.class, () -> feedback.addFeedback(new Feedback("P001", "U001", 5, "Great")));
    }

    @Test
    void targetMustBeADoctor() {
        assertThrows(IllegalArgumentException.class, () -> feedback.addFeedback(new Feedback("P001", "P002", 5, "Nice")));
        assertThrows(IllegalArgumentException.class, () -> feedback.addFeedback(new Feedback("P001", "U999", 5, "Nice")));
    }

    @Test
    void needsACompletedAppointmentWithTheDoctor() {
        // U002 only has a cancelled and a booked appointment with P001
        assertThrows(IllegalArgumentException.class, () -> feedback.addFeedback(new Feedback("P001", "U002", 4, "Good")));
        assertTrue(feedbackFile.getAllFeedback().isEmpty());
    }

    @Test
    void commentIsRequired() {
        assertThrows(IllegalArgumentException.class, () -> feedback.addFeedback(new Feedback("P001", "U001", 4, " ")));
    }

    @Test
    void ratingTheSameDoctorAgainReplacesTheOldFeedback() {
        feedback.addFeedback(new Feedback("P001", "U001", 2, "Slow"));
        feedback.addFeedback(new Feedback("P001", "U001", 4, "Better"));

        List<Feedback> saved = feedbackFile.findByPatientId("P001");
        assertEquals(1, saved.size());
        assertEquals(4, saved.get(0).getRating());
        assertEquals("Better", saved.get(0).getComment());
    }

    @Test
    void theDoctorAndTheirManagerAreToldAboutARatingWithoutThePatientsDetails() {
        new DoctorManagerRepository().add(new DoctorManagerAssignment("U001", "U010"));

        feedback.addFeedback(new Feedback("P001", "U001", 4, "Kind and quick"));
        feedback.updateFeedback(new Feedback("P001", "U001", 5, "Even better"));

        assertTrue(new NotificationService().getInbox("P001").isEmpty());
        SessionManager.setCurrentUser(doctorTan);
        List<Notification> doctorInbox = new NotificationService().getInbox("U001");
        assertEquals(2, doctorInbox.size());
        assertEquals("FEEDBACK", doctorInbox.get(0).getType());
        assertEquals("A patient rated you 4/5.", doctorInbox.get(0).getMessage());
        assertEquals("A patient rated you 5/5.", doctorInbox.get(1).getMessage());

        SessionManager.setCurrentUser(new MedicalManager("U010", "mgr", "x", "Mary", "F", "0123456789", "mary@h.com", "MANAGER"));
        List<Notification> managerInbox = new NotificationService().getInbox("U010");
        assertEquals(2, managerInbox.size());
        assertEquals("Dr Tan (U001) was rated 4/5 by a patient.", managerInbox.get(0).getMessage());
        for (Notification n : managerInbox) {
            assertFalse(n.getMessage().contains("Ali") || n.getMessage().contains("P001"));
        }
    }

    @Test
    void onlyDoctorsFromCompletedAppointmentsCanBeRated() {
        List<User> doctors = feedback.getDoctorsToRate("P001");
        assertEquals(1, doctors.size());
        assertEquals("U001", doctors.get(0).getUserID());

        Appointment later = appointmentFile.findById("APT003");
        later.setStatus("COMPLETED");
        appointmentFile.updateAppointment(later);

        assertEquals(2, feedback.getDoctorsToRate("P001").size());
        assertThrows(SecurityException.class, () -> feedback.getDoctorsToRate("P002"));
    }

    @Test
    void patientCannotReadOtherPatientsFeedback() {
        feedback.addFeedback(new Feedback("P001", "U001", 5, "Great"));
        SessionManager.setCurrentUser(siti);

        assertThrows(SecurityException.class, () -> feedback.getFeedback("P001", "U001"));
        assertThrows(SecurityException.class, () -> feedback.getDoctorFeedback("U001"));
        assertThrows(SecurityException.class, () -> feedback.getAllFeedback());
    }

    @Test
    void patientCanReadOwnFeedback() {
        feedback.addFeedback(new Feedback("P001", "U001", 5, "Great"));

        Feedback saved = feedback.getFeedback("P001", "U001");

        assertEquals("Great", saved.getComment());
    }
}
