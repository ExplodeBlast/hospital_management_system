package prescription.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import prescription.model.Prescription;

/** Persists digital prescriptions in prescriptions.txt. */
public class PrescriptionRepository {
    public boolean save(Prescription prescription) {
        return FileManager.addLine(FileConstants.PRESCRIPTIONS_FILE, prescription.toLine());
    }

    public boolean delete(Prescription prescription) {
        return FileManager.deleteLine(FileConstants.PRESCRIPTIONS_FILE, prescription.toLine());
    }

    public List<Prescription> findAll() {
        List<Prescription> result = new ArrayList<>();
        for (String line : FileManager.readLines(FileConstants.PRESCRIPTIONS_FILE)) {
            Prescription prescription = Prescription.fromLine(line);
            if (prescription != null) result.add(prescription);
        }
        return result;
    }

    public List<Prescription> findByRecordId(String recordId) {
        List<Prescription> result = new ArrayList<>();
        for (String line : FileManager.readLines(FileConstants.PRESCRIPTIONS_FILE)) {
            Prescription prescription = Prescription.fromLine(line);
            if (prescription != null && prescription.getRecordId().equals(recordId)) {
                result.add(prescription);
            }
        }
        return result;
    }
}
