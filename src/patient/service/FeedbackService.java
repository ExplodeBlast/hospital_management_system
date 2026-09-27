package patient.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import admin.model.DoctorManagerAssignment;
import admin.repository.DoctorManagerRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import common.session.SessionManager;
import notification.service.NotificationService;
import patient.model.Feedback;
import patient.repository.FeedbackRepository;
import shared.model.User;
import shared.repository.UserRepository;
import shared.validation.Validator;

/**
 * Service for managing patient feedback and ratings.
 */
public class FeedbackService {
    private final FeedbackRepository feedbackRepository = new FeedbackRepository();
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();
    private final UserRepository userRepository = new UserRepository();
    private final DoctorManagerRepository doctorManagerRepository = new DoctorManagerRepository();

    /**
     * Adds a feedback entry.
     * @param feedback The feedback to save.
     * @return true if successful.
     */
    public boolean addFeedback(Feedback feedback) {
        User current = SessionManager.requireRole("PATIENT");
        checkFeedback(current, feedback);

        boolean saved;
        if (feedbackRepository.findByPatientAndDoctor(feedback.getPatientId(), feedback.getDoctorId()) != null) {
            saved = feedbackRepository.updateFeedback(feedback);
        } else {
            saved = feedbackRepository.addFeedback(feedback);
        }
        if (saved) {
            notifyRating(feedback);
        }
        return saved;
    }

    /**
     * Updates a feedback entry.
     * @param feedback The feedback to update.
     * @return true if successful.
     */
    public boolean updateFeedback(Feedback feedback) {
        User current = SessionManager.requireRole("PATIENT");
        checkFeedback(current, feedback);
        boolean saved = feedbackRepository.updateFeedback(feedback);
        if (saved) {
            notifyRating(feedback);
        }
        return saved;
    }

    /**
     * Deletes a feedback entry.
     * @param patientId The patient ID.
     * @param doctorId The doctor ID.
     * @return true if successful.
     */
    public boolean deleteFeedback(String patientId, String doctorId) {
        User current = SessionManager.requireRole("PATIENT", "ADMIN");
        if (current.getRole().equals("PATIENT") && !current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only delete your own feedback.");
        }
        return feedbackRepository.deleteFeedback(patientId, doctorId);
    }

    /**
     * Gets all feedback left by a patient.
     * @param patientId The patient ID.
     * @return A list of feedback entries.
     */
    public List<Feedback> getPatientFeedback(String patientId) {
        User current = SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        if (current.getRole().equals("PATIENT") && !current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only view your own feedback.");
        }
        return feedbackRepository.findByPatientId(patientId);
    }

    public List<User> getDoctorsToRate(String patientId) {
        User current = SessionManager.requireRole("PATIENT");
        if (!current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only rate your own doctors.");
        }

        Set<String> doctorIds = new LinkedHashSet<>();
        for (Appointment appointment : appointmentRepository.findByPatientId(patientId)) {
            if (appointment.getStatus().equals("COMPLETED")) {
                doctorIds.add(appointment.getDoctorId());
            }
        }

        List<User> doctors = new ArrayList<>();
        for (String doctorId : doctorIds) {
            User doctor = userRepository.findById(doctorId);
            if (doctor != null && doctor.getRole().equals("DOCTOR")) {
                doctors.add(doctor);
            }
        }
        return doctors;
    }

    /**
     * Gets all feedback for a doctor.
     * @param doctorId The doctor ID.
     * @return A list of feedback entries.
     */
    public List<Feedback> getDoctorFeedback(String doctorId) {
        SessionManager.requireRole("DOCTOR", "ADMIN", "MANAGER");
        return feedbackRepository.findByDoctorId(doctorId);
    }

    /**
     * Gets feedback from a specific patient about a specific doctor.
     * @param patientId The patient ID.
     * @param doctorId The doctor ID.
     * @return The feedback entry, or null if not found.
     */
    public Feedback getFeedback(String patientId, String doctorId) {
        User current = SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        if (current.getRole().equals("PATIENT") && !current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only view your own feedback.");
        }
        return feedbackRepository.findByPatientAndDoctor(patientId, doctorId);
    }

    /**
     * Calculates the average rating for a doctor.
     * @param doctorId The doctor ID.
     * @return The average rating, or 0 if no feedback exists.
     */
    public double getAverageRating(String doctorId) {
        SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        List<Feedback> feedback = feedbackRepository.findByDoctorId(doctorId);
        if (feedback.isEmpty()) {
            return 0;
        }

        int totalRating = 0;
        for (Feedback f : feedback) {
            totalRating += f.getRating();
        }
        return (double) totalRating / feedback.size();
    }

    /**
     * Gets all feedback in the system.
     * @return A list of all feedback entries.
     */
    public List<Feedback> getAllFeedback() {
        SessionManager.requireRole("DOCTOR", "ADMIN", "MANAGER");
        return feedbackRepository.getAllFeedback();
    }

    /**
     * Counts the number of feedback entries for a doctor.
     * @param doctorId The doctor ID.
     * @return The number of feedback entries.
     */
    public int countDoctorFeedback(String doctorId) {
        SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        return feedbackRepository.findByDoctorId(doctorId).size();
    }

    private void notifyRating(Feedback feedback) {
        String doctorId = feedback.getDoctorId();
        String rating = feedback.getRating() + "/5";
        NotificationService notifications = new NotificationService();
        notifications.send(doctorId, "FEEDBACK", "A patient rated you " + rating + ".");

        DoctorManagerAssignment assignment = doctorManagerRepository.findByDoctorId(doctorId);
        if (assignment != null) {
            User doctor = userRepository.findById(doctorId);
            notifications.send(assignment.getManagerId(), "FEEDBACK",
                    doctor.getFullName() + " (" + doctorId + ") was rated " + rating + " by a patient.");
        }
    }

    private void checkFeedback(User current, Feedback feedback) {
        if (feedback == null) {
            throw new IllegalArgumentException("Please choose a doctor to rate.");
        }
        if (!feedback.getPatientId().equals(current.getUserID())) {
            throw new SecurityException("You can only leave feedback as yourself.");
        }
        if (feedback.getDoctorId().equals(current.getUserID())) {
            throw new IllegalArgumentException("You cannot rate yourself.");
        }
        if (feedback.getRating() < 1 || feedback.getRating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
        if (Validator.isEmpty(feedback.getComment())) {
            throw new IllegalArgumentException("Please enter a comment.");
        }

        User doctor = userRepository.findById(feedback.getDoctorId());
        if (doctor == null || !doctor.getRole().equals("DOCTOR")) {
            throw new IllegalArgumentException("You can only rate a doctor.");
        }

        boolean seen = false;
        for (Appointment appointment : appointmentRepository.findByPatientId(current.getUserID())) {
            if (appointment.getDoctorId().equals(doctor.getUserID()) && appointment.getStatus().equals("COMPLETED")) {
                seen = true;
                break;
            }
        }
        if (!seen) {
            throw new IllegalArgumentException("You can only rate a doctor after a completed appointment with them.");
        }
    }
}
