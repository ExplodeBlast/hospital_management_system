package patient.service;

import java.util.List;

import billing.model.Billing;
import billing.repository.BillingRepository;
import billing.service.BillingService;
import common.session.SessionManager;
import patient.model.Patient;
import patient.repository.PatientRepository;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.model.Prescription;
import prescription.service.PrescriptionService;
import shared.model.User;
import shared.repository.UserRepository;

/**
 * Business logic for patient operations.
 */
public class PatientService {
    private final PatientRepository patientRepository = new PatientRepository();
    private final UserRepository userRepository = new UserRepository();
    private final MedicalRecordService medicalRecordService = new MedicalRecordService();
    private final PrescriptionService prescriptionService = new PrescriptionService();
    private final BillingService billingService = new BillingService(new BillingRepository());

    /**
     * Gets a patient by their ID.
     * @param patientId The patient ID.
     * @return The patient, or null if not found.
     */
    public Patient getPatient(String patientId) {
        checkCanView(patientId);
        return patientRepository.findById(patientId);
    }

    /**
     * Gets all patients in the system.
     * @return A list of all patients.
     */
    public List<Patient> getAllPatients() {
        SessionManager.requireRole("DOCTOR", "ADMIN", "MANAGER");
        return patientRepository.getAllPatients();
    }

    /**
     * Validates that a patient ID is unique.
     * @param patientId The patient ID to check.
     * @return true if the ID is unique, false otherwise.
     */
    public boolean isPatientIdUnique(String patientId) {
        SessionManager.requireRole("ADMIN");
        return patientRepository.findById(patientId) == null;
    }

    /**
     * Gets a patient's medical history, oldest visit first.
     * @param patientId The patient ID.
     * @return The patient's medical records.
     */
    public List<MedicalRecord> getMedicalHistory(String patientId) {
        checkCanView(patientId);
        return medicalRecordService.getRecordsForPatient(patientId);
    }

    /**
     * Gets every prescription a doctor has issued to the patient, across all visits.
     * @param patientId The patient ID.
     * @return The patient's prescriptions.
     */
    public List<Prescription> getPrescriptions(String patientId) {
        checkCanView(patientId);
        List<Prescription> result = new java.util.ArrayList<>();
        for (MedicalRecord record : medicalRecordService.getRecordsForPatient(patientId)) {
            result.addAll(prescriptionService.getPrescriptionsForPatient(patientId, record));
        }
        return result;
    }

    public List<Billing> getMyBills() {
        User current = SessionManager.requireRole("PATIENT");
        return billingService.getBillsForPatient(current.getUserID());
    }

    /**
     * Gets all available doctors (users with DOCTOR role).
     * @return A list of all doctors in the system.
     */
    public List<User> getAvailableDoctors() {
        SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        return userRepository.findByRole("DOCTOR");
    }

    private void checkCanView(String patientId) {
        User current = SessionManager.requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER");
        if (current.getRole().equals("PATIENT") && !current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only view your own records.");
        }
    }
}
