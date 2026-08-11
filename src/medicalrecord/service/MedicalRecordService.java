package medicalrecord.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import common.constants.FileConstants;
import medicalrecord.model.MedicalRecord;
import medicalrecord.repository.MedicalRecordRepository;
import shared.service.CreateNewID;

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

        String recordId = CreateNewID.newID(FileConstants.MEDICAL_RECORDS_FILE, "MR");
        MedicalRecord record = new MedicalRecord(recordId, patientId, doctorId,
                visitDate, vitalSigns, diagnosis, consultNotes, "",
                optional(labRequests), optional(imagingRequests));
        if (!repository.save(record)) {
            throw new IllegalStateException("Medical record could not be saved.");
        }
        return record;
    }

    public List<MedicalRecord> getRecordsForDoctor(String doctorId) {
        return repository.findByDoctorId(required(doctorId, "Doctor ID"));
    }

    public MedicalRecord findById(String recordId) {
        if (recordId == null || recordId.trim().isEmpty()) return null;
        return repository.findById(recordId.trim());
    }

    private String required(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private String optional(String value) {
        return value == null ? "" : value.trim();
    }

    private void validateDate(String value) {
        try {
            LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Visit date must use YYYY-MM-DD.");
        }
    }
}
