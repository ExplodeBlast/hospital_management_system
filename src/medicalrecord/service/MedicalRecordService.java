package medicalrecord.service;

import java.util.List;

import common.constants.FileConstants;
import common.session.SessionManager;
import common.utils.FileManager;
import medicalrecord.model.MedicalRecord;
import medicalrecord.repository.MedicalRecordRepository;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

/** Validates and manages clinical records created by doctors. */
public class MedicalRecordService {
    private final MedicalRecordRepository repository = new MedicalRecordRepository();

    public MedicalRecord createRecord(String patientId, String doctorId, String visitDate,
            String vitalSigns, String diagnosis, String consultNotes,
            String labRequests, String imagingRequests) {
        patientId = required(patientId, "Patient ID");
        doctorId = required(doctorId, "Doctor ID");
        visitDate = required(visitDate, "Visit date");
        vitalSigns = required(vitalSigns, "Vital signs");
        diagnosis = required(diagnosis, "Diagnosis");
        consultNotes = required(consultNotes, "Consultation notes");
        validateDate(visitDate);

        synchronized (FileManager.getFileLock(FileConstants.MEDICAL_RECORDS_FILE)) {
            String recordId = CreateNewID.newID(FileConstants.MEDICAL_RECORDS_FILE, "MR");
            MedicalRecord record = new MedicalRecord(recordId, patientId, doctorId,
                    visitDate, vitalSigns, diagnosis, consultNotes, "",
                    optional(labRequests), optional(imagingRequests));
            if (!repository.save(record)) {
                throw new IllegalStateException("Medical record could not be saved.");
            }
            return record;
        }
    }

    public List<MedicalRecord> getRecordsForDoctor(String doctorId) {
        return repository.findByDoctorId(required(doctorId, "Doctor ID"));
    }

    public List<MedicalRecord> getRecordsForPatient(String patientId) {
        User current = SessionManager.requireRole("PATIENT", "MANAGER");
        patientId = required(patientId, "Patient ID");
        if ("PATIENT".equals(current.getRole()) && !patientId.equals(current.getUserID())) {
            throw new SecurityException("Patients can only view their own medical records.");
        }
        return repository.findByPatientId(patientId);
    }

    public MedicalRecord findById(String recordId) {
        if (Validator.isEmpty(recordId)) return null;
        return repository.findById(recordId.trim());
    }

    public void deleteRecord(String doctorId, MedicalRecord record) {
        doctorId = required(doctorId, "Doctor ID");
        if (record == null || !doctorId.equals(record.getDoctorId())) {
            throw new SecurityException("The medical record belongs to another doctor.");
        }
        if (!repository.delete(record)) {
            throw new IllegalStateException("Medical record could not be removed.");
        }
    }

    private String required(String value, String label) {
        if (Validator.isEmpty(value)) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private String optional(String value) {
        return value == null ? "" : value.trim();
    }

    private void validateDate(String value) {
        if (!Validator.isValidDate(value)) {
            throw new IllegalArgumentException("Visit date must use YYYY-MM-DD.");
        }
    }
}
