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

public class PatientService {
    private final PatientRepository patientRepository = new PatientRepository();
    private final UserRepository userRepository = new UserRepository();
    private final MedicalRecordService medicalRecordService = new MedicalRecordService();
    private final PrescriptionService prescriptionService = new PrescriptionService();
    private final BillingService billingService = new BillingService(new BillingRepository());

    public Patient getPatient(String patientId) {
        checkCanView(patientId);
        return patientRepository.findById(patientId);
    }

    public List<Patient> getAllPatients() {
        SessionManager.requireRole("DOCTOR", "ADMIN", "MANAGER");
        return patientRepository.getAllPatients();
    }

    public boolean isPatientIdUnique(String patientId) {
        SessionManager.requireRole("ADMIN");
        return patientRepository.findById(patientId) == null;
    }

    public List<MedicalRecord> getMedicalHistory(String patientId) {
        checkCanView(patientId);
        return medicalRecordService.getRecordsForPatient(patientId);
    }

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
