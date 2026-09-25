package patient.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import patient.model.Feedback;

public class FeedbackRepository {

    private static final String FILE_PATH = FileConstants.FEEDBACK_FILE;

    public List<Feedback> findByPatientId(String patientId) {
        List<Feedback> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue;
            if (feedback.getPatientId().equals(patientId)) {
                result.add(feedback);
            }
        }
        return result;
    }

    public List<Feedback> findByDoctorId(String doctorId) {
        List<Feedback> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue;
            if (feedback.getDoctorId().equals(doctorId)) {
                result.add(feedback);
            }
        }
        return result;
    }

    public Feedback findByPatientAndDoctor(String patientId, String doctorId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue;
            if (feedback.getPatientId().equals(patientId) && feedback.getDoctorId().equals(doctorId)) {
                return feedback;
            }
        }
        return null;
    }

    public boolean addFeedback(Feedback feedback) {
        String line = feedback.toLine();
        return FileManager.addLine(FILE_PATH, line);
    }

    public boolean updateFeedback(Feedback feedback) {
        Feedback existing = findByPatientAndDoctor(feedback.getPatientId(), feedback.getDoctorId());
        if (existing == null) return false;

        String oldLine = existing.toLine();
        String newLine = feedback.toLine();
        return FileManager.editLine(FILE_PATH, oldLine, newLine);
    }

    public boolean deleteFeedback(String patientId, String doctorId) {
        Feedback feedback = findByPatientAndDoctor(patientId, doctorId);
        if (feedback == null) return false;

        String line = feedback.toLine();
        return FileManager.deleteLine(FILE_PATH, line);
    }

    public List<Feedback> getAllFeedback() {
        List<Feedback> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Feedback feedback = Feedback.fromLine(line);
            if (feedback == null) continue;
            result.add(feedback);
        }
        return result;
    }
}
