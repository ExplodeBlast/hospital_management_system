package prescription.service;

import java.util.List;

import admin.model.Medicine;
import admin.repository.MedicineRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import notification.service.NotificationService;
import prescription.model.Prescription;
import prescription.repository.PrescriptionRepository;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

/** Validates prescriptions and prevents access to another doctor's records. */
public class PrescriptionService {
    private final PrescriptionRepository repository = new PrescriptionRepository();
    private final MedicalRecordService medicalRecordService = new MedicalRecordService();
    private final MedicineRepository medicineRepository = new MedicineRepository();

    public Prescription createPrescription(String doctorId, String recordId,
            String medicineId, String dosage, String duration, String notes) {
        doctorId = requireDoctor(doctorId);
        recordId = required(recordId, "Medical record ID");
        validatePrescriptionDetails(medicineId, dosage, duration);
        Medicine medicine = medicineRepository.findById(medicineId.trim());
        if (medicine == null) {
            throw new IllegalArgumentException("Choose a medicine from the medicine list.");
        }
        dosage = dosage.trim();
        duration = duration.trim();
        MedicalRecord record = requireOwnership(doctorId, recordId);

        String prescriptionId = CreateNewID.newID(FileConstants.PRESCRIPTIONS_FILE, "PR");
        Prescription prescription = new Prescription(prescriptionId, recordId, medicine.getName(),
                dosage, duration, notes == null ? "" : notes.trim(), medicine.getMedicineId());
        if (!repository.save(prescription)) {
            throw new IllegalStateException("Prescription could not be saved.");
        }
        new NotificationService().send(record.getPatientId(), "PRESCRIPTION", SessionManager.getCurrentUser().getFullName()
                + " prescribed " + medicine.getName() + ", " + dosage + " for " + duration + " (" + prescriptionId + ").");
        return prescription;
    }

    public List<Prescription> getPrescriptionsForRecord(String doctorId, String recordId) {
        doctorId = requireDoctor(doctorId);
        recordId = required(recordId, "Medical record ID");
        requireOwnership(doctorId, recordId);
        return repository.findByRecordId(recordId);
    }

    /** A patient may only read prescriptions attached to their own medical records. */
    public List<Prescription> getPrescriptionsForPatient(String patientId, MedicalRecord record) {
        User user = SessionManager.requireRole("PATIENT", "MANAGER");
        patientId = required(patientId, "Patient ID");
        if ("PATIENT".equals(user.getRole()) && !patientId.equals(user.getUserID())) {
            throw new SecurityException("Patients can only view their own prescriptions.");
        }
        if (record == null || !patientId.equals(record.getPatientId())) {
            throw new SecurityException("The medical record belongs to another patient.");
        }
        MedicalRecord stored = medicalRecordService.findById(record.getRecordId());
        if (stored == null || !patientId.equals(stored.getPatientId())) {
            throw new SecurityException("The medical record belongs to another patient.");
        }
        return repository.findByRecordId(stored.getRecordId());
    }

    public boolean validateOptionalPrescription(String medicine, String dosage, String duration, String notes) {
        if (Validator.isEmpty(medicine) && Validator.isEmpty(dosage)
                && Validator.isEmpty(duration) && Validator.isEmpty(notes)) {
            return false;
        }
        validatePrescriptionDetails(medicine, dosage, duration);
        return true;
    }

    public void deletePrescription(String doctorId, Prescription prescription) {
        doctorId = requireDoctor(doctorId);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription is required.");
        }
        requireOwnership(doctorId, prescription.getRecordId());
        if (!repository.delete(prescription)) {
            throw new IllegalStateException("Prescription could not be removed.");
        }
    }

    private MedicalRecord requireOwnership(String doctorId, String recordId) {
        MedicalRecord record = medicalRecordService.findById(recordId);
        if (record == null) {
            throw new IllegalArgumentException("Medical record was not found.");
        }
        if (!doctorId.equals(record.getDoctorId())) {
            throw new SecurityException("The medical record belongs to another doctor.");
        }
        return record;
    }

    private String requireDoctor(String doctorId) {
        User user = SessionManager.requireRole("DOCTOR");
        doctorId = required(doctorId, "Doctor ID");
        if (!doctorId.equals(user.getUserID())) {
            throw new SecurityException("Doctors can only manage prescriptions under their own ID.");
        }
        return doctorId;
    }

    private String required(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    public void validatePrescriptionDetails(String medicine, String dosage, String duration) {
        required(medicine, "Medicine");
        required(dosage, "Dosage");
        required(duration, "Duration");
    }
}
