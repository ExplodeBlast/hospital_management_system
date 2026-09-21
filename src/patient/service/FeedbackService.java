package patient.service;

import java.util.List;

import patient.model.Feedback;
import patient.repository.FeedbackRepository;

/**
 * Service for managing patient feedback and ratings.
 */
public class FeedbackService {
    private final FeedbackRepository feedbackRepository = new FeedbackRepository();

    /**
     * Adds a feedback entry.
     * @param feedback The feedback to save.
     * @return true if successful.
     */
    public boolean addFeedback(Feedback feedback) {
        return feedbackRepository.addFeedback(feedback);
    }

    /**
     * Updates a feedback entry.
     * @param feedback The feedback to update.
     * @return true if successful.
     */
    public boolean updateFeedback(Feedback feedback) {
        return feedbackRepository.updateFeedback(feedback);
    }

    /**
     * Deletes a feedback entry.
     * @param patientId The patient ID.
     * @param doctorId The doctor ID.
     * @return true if successful.
     */
    public boolean deleteFeedback(String patientId, String doctorId) {
        return feedbackRepository.deleteFeedback(patientId, doctorId);
    }

    /**
     * Gets all feedback left by a patient.
     * @param patientId The patient ID.
     * @return A list of feedback entries.
     */
    public List<Feedback> getPatientFeedback(String patientId) {
        return feedbackRepository.findByPatientId(patientId);
    }

    /**
     * Gets all feedback for a doctor.
     * @param doctorId The doctor ID.
     * @return A list of feedback entries.
     */
    public List<Feedback> getDoctorFeedback(String doctorId) {
        return feedbackRepository.findByDoctorId(doctorId);
    }

    /**
     * Gets feedback from a specific patient about a specific doctor.
     * @param patientId The patient ID.
     * @param doctorId The doctor ID.
     * @return The feedback entry, or null if not found.
     */
    public Feedback getFeedback(String patientId, String doctorId) {
        return feedbackRepository.findByPatientAndDoctor(patientId, doctorId);
    }

    /**
     * Calculates the average rating for a doctor.
     * @param doctorId The doctor ID.
     * @return The average rating, or 0 if no feedback exists.
     */
    public double getAverageRating(String doctorId) {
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
        return feedbackRepository.getAllFeedback();
    }

    /**
     * Counts the number of feedback entries for a doctor.
     * @param doctorId The doctor ID.
     * @return The number of feedback entries.
     */
    public int countDoctorFeedback(String doctorId) {
        return feedbackRepository.findByDoctorId(doctorId).size();
    }
}
