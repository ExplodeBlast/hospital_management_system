package medicalrecord.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import medicalrecord.model.MedicalRecord;

/** Persists consultation records in medical_records.txt. */
public class MedicalRecordRepository {
    public boolean save(MedicalRecord record) {
        return FileManager.addLine(FileConstants.MEDICAL_RECORDS_FILE, record.toLine());
    }

    public boolean update(MedicalRecord oldRecord, MedicalRecord newRecord) {
        return FileManager.editLine(FileConstants.MEDICAL_RECORDS_FILE, oldRecord.toLine(), newRecord.toLine());
    }

    public boolean delete(MedicalRecord record) {
        return FileManager.deleteLine(FileConstants.MEDICAL_RECORDS_FILE, record.toLine());
    }

    public List<MedicalRecord> findAll() {
        List<MedicalRecord> records = new ArrayList<>();
        for (String line : FileManager.readLines(FileConstants.MEDICAL_RECORDS_FILE)) {
            MedicalRecord record = MedicalRecord.fromLine(line);
            if (record != null) records.add(record);
        }
        return records;
    }

    public List<MedicalRecord> findByDoctorId(String doctorId) {
        List<MedicalRecord> result = new ArrayList<>();
        for (MedicalRecord record : findAll()) {
            if (record.getDoctorId().equals(doctorId)) result.add(record);
        }
        return result;
    }

    public List<MedicalRecord> findByPatientId(String patientId) {
        List<MedicalRecord> result = new ArrayList<>();
        for (MedicalRecord record : findAll()) {
            if (record.getPatientId().equals(patientId)) result.add(record);
        }
        return result;
    }

    public MedicalRecord findById(String recordId) {
        for (MedicalRecord record : findAll()) {
            if (record.getRecordId().equals(recordId)) return record;
        }
        return null;
    }
}
