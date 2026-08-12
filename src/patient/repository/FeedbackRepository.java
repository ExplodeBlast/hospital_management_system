package patient.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import patient.model.Feedback;

/**
 * Reads and writes feedback.txt.
 */
public class FeedbackRepository {

    private static final String FILE_PATH = FileConstants.FEEDBACK_FILE;

    /**
     * Finds all feedback left by a patient.
     * @param patientId The patient ID.
     * @return A list of feedback entries from that patient.
     */
    public List<Feedback> findByPatientId(String patientId) {
        List<Feedback> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue; // skip malformed row
            if (feedback.getPatientId().equals(patientId)) {
                result.add(feedback);
            }
        }
        return result;
    }

    /**
     * Finds all feedback for a doctor.
     * @param doctorId The doctor ID.
     * @return A list of feedback entries for that doctor.
     */
    public List<Feedback> findByDoctorId(String doctorId) {
        List<Feedback> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue; // skip malformed row
            if (feedback.getDoctorId().equals(doctorId)) {
                result.add(feedback);
            }
        }
        return result;
    }

    /**
     * Finds feedback from a specific patient about a specific doctor.
     * @param patientId The patient ID.
     * @param doctorId The doctor ID.
     * @return The feedback entry, or null if not found.
     */
    public Feedback findByPatientAndDoctor(String patientId, String doctorId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue; // skip malformed row
            if (feedback.getPatientId().equals(patientId) && feedback.getDoctorId().equals(doctorId)) {
                return feedback;
            }
        }
        return null;
    }

    /**
     * Adds a new feedback entry to the file.
     * @param feedback The feedback to save.
     * @return true if successful.
     */
    public boolean addFeedback(Feedback feedback) {
        String line = feedback.toLine();
        return FileManager.addLine(FILE_PATH, line);
    }

    /**
     * Updates an existing feedback entry in the file.
     * @param feedback The feedback with updated values.
     * @return true if successful.
     */
    public boolean updateFeedback(Feedback feedback) {
        Feedback existing = findByPatientAndDoctor(feedback.getPatientId(), feedback.getDoctorId());
        if (existing == null) return false;

        String oldLine = existing.toLine();
        String newLine = feedback.toLine();
        return FileManager.editLine(FILE_PATH, oldLine, newLine);
    }

    /**
     * Deletes a feedback entry from the file.
     * @param patientId The patient ID.
     * @param doctorId The doctor ID.
     * @return true if successful.
     */
    public boolean deleteFeedback(String patientId, String doctorId) {
        Feedback feedback = findByPatientAndDoctor(patientId, doctorId);
        if (feedback == null) return false;

        String line = feedback.toLine();
        return FileManager.deleteLine(FILE_PATH, line);
    }

    /**
     * Retrieves all feedback from the file.
     * @return A list of all feedback entries.
     */
    public List<Feedback> getAllFeedback() {
        List<Feedback> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue; // skip malformed row
            result.add(feedback);
        }
        return result;
    }
}
