package patient.service;

import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;

import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import patient.model.Feedback;
import patient.model.Patient;
import patient.repository.FeedbackRepository;
import patient.repository.PatientRepository;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.model.Prescription;
import prescription.service.PrescriptionService;
import shared.model.User;
import shared.repository.UserRepository;

/**
 * Business logic for patient operations, including feedback management.
 */
public class PatientService {
    private final PatientRepository patientRepository = new PatientRepository();
    private final FeedbackRepository feedbackRepository = new FeedbackRepository();
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();
    private final UserRepository userRepository = new UserRepository();
    private final MedicalRecordService medicalRecordService = new MedicalRecordService();
    private final PrescriptionService prescriptionService = new PrescriptionService();

    /**
     * Gets a patient by their ID.
     * @param patientId The patient ID.
     * @return The patient, or null if not found.
     */
    public Patient getPatient(String patientId) {
        return patientRepository.findById(patientId);
    }

    /**
     * Gets all patients in the system.
     * @return A list of all patients.
     */
    public List<Patient> getAllPatients() {
        return patientRepository.getAllPatients();
    }

    /**
     * Leaves feedback for a doctor.
     * @param patientId The patient leaving feedback.
     * @param doctorId The doctor being rated.
     * @param rating The rating score (1-5).
     * @param comment The patient's comment.
     * @return The feedback entry if successful, null otherwise.
     */
    public Feedback leaveFeedback(String patientId, String doctorId, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            return null; // Invalid rating
        }

        // Check if feedback already exists
        Feedback existing = feedbackRepository.findByPatientAndDoctor(patientId, doctorId);
        if (existing != null) {
            // Update existing feedback
            existing.setRating(rating);
            existing.setComment(comment);
            if (feedbackRepository.updateFeedback(existing)) {
                return existing;
            }
        } else {
            // Create new feedback
            Feedback feedback = new Feedback(patientId, doctorId, rating, comment);
            if (feedbackRepository.addFeedback(feedback)) {
                return feedback;
            }
        }
        return null;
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
     * Calculates the average rating for a doctor.
     * @param doctorId The doctor ID.
     * @return The average rating, or 0 if no feedback exists.
     */
    public double getDoctorAverageRating(String doctorId) {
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
     * Validates that a patient ID is unique.
     * @param patientId The patient ID to check.
     * @return true if the ID is unique, false otherwise.
     */
    public boolean isPatientIdUnique(String patientId) {
        return patientRepository.findById(patientId) == null;
    }

    /**
     * Validates consultation date (must be in the future and valid format).
     * @param date The date to validate (format: YYYY-MM-DD).
     * @return true if the date is valid, false otherwise.
     */
    public boolean isValidConsultationDate(String date) {
        // Check format YYYY-MM-DD
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }
        // Additional validation can be added here to check if date is in future
        return true;
    }

    /**
     * Gets a patient's appointments.
     * @param patientId The patient ID.
     * @return A list of the patient's appointments.
     */
    public List<Appointment> getPatientAppointments(String patientId) {
        return appointmentRepository.findByPatientId(patientId);
    }

    /**
     * Gets a patient's medical history, oldest visit first.
     * @param patientId The patient ID.
     * @return The patient's medical records.
     */
    public List<MedicalRecord> getMedicalHistory(String patientId) {
        return medicalRecordService.getRecordsForPatient(patientId);
    }

    /**
     * Gets every prescription a doctor has issued to the patient, across all visits.
     * @param patientId The patient ID.
     * @return The patient's prescriptions.
     */
    public List<Prescription> getPrescriptions(String patientId) {
        List<Prescription> result = new java.util.ArrayList<>();
        for (MedicalRecord record : getMedicalHistory(patientId)) {
            result.addAll(prescriptionService.getPrescriptionsForPatient(patientId, record));
        }
        return result;
    }

    /**
     * Gets all available doctors (users with DOCTOR role).
     * @return A list of all doctors in the system.
     */
    public List<User> getAvailableDoctors() {
        List<User> result = new java.util.ArrayList<>();
        List<String> allLines = FileManager.readLines(FileConstants.USERS_FILE);
        for (String line : allLines) {
            User user = User.fromLine(line);
            if (user != null && user.getRole().equals("DOCTOR")) {
                result.add(user);
            }
        }
        return result;
    }
}
