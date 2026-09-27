package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Medicine;
import common.constants.FileConstants;
import common.utils.FileManager;

public class MedicineRepository {

    private static final String FILE_PATH = FileConstants.MEDICINES_FILE;

    public List<Medicine> findAll() {
        List<Medicine> medicines = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Medicine medicine = Medicine.fromLine(line);
            if (medicine == null) continue;
            medicines.add(medicine);
        }
        return medicines;
    }

    public Medicine findById(String medicineId) {
        for (Medicine medicine : findAll()) {
            if (medicine.getMedicineId().equals(medicineId)) {
                return medicine;
            }
        }
        return null;
    }

    public boolean addMedicine(Medicine medicine) {
        return FileManager.addLine(FILE_PATH, medicine.toLine());
    }

    public boolean updateMedicine(Medicine medicine) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Medicine existing = Medicine.fromLine(line);
            if (existing == null) continue;
            if (existing.getMedicineId().equals(medicine.getMedicineId())) {
                return FileManager.editLine(FILE_PATH, line, medicine.toLine());
            }
        }
        return false;
    }

    public boolean deleteMedicine(String medicineId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Medicine existing = Medicine.fromLine(line);
            if (existing == null) continue;
            if (existing.getMedicineId().equals(medicineId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
