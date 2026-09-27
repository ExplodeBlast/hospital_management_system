package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Medicine;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes medicines.txt.
 */
public class MedicineRepository {

    private static final String FILE_PATH = FileConstants.MEDICINES_FILE;

    /**
     * Loads every medicine in the file.
     * @return A list of all medicines; empty if the file has none or only malformed rows.
     */
    public List<Medicine> findAll() {
        List<Medicine> medicines = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Medicine medicine = Medicine.fromLine(line);
            if (medicine == null) continue; // skip a malformed row rather than crash
            medicines.add(medicine);
        }
        return medicines;
    }

    /**
     * Finds the medicine with a given ID.
     * @param medicineId The medicine ID to look for.
     * @return The matching medicine, or null if there is none.
     */
    public Medicine findById(String medicineId) {
        for (Medicine medicine : findAll()) {
            if (medicine.getMedicineId().equals(medicineId)) {
                return medicine;
            }
        }
        return null;
    }

    /**
     * Adds a medicine to the file.
     * @param medicine The medicine to save.
     * @return true if the medicine was written.
     */
    public boolean addMedicine(Medicine medicine) {
        return FileManager.addLine(FILE_PATH, medicine.toLine());
    }

    /**
     * Updates a medicine in the file.
     * @param medicine The medicine to update.
     * @return true if the medicine was updated; false if there is no such medicine.
     */
    public boolean updateMedicine(Medicine medicine) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Medicine existing = Medicine.fromLine(line);
            if (existing == null) continue;
            if (existing.getMedicineId().equals(medicine.getMedicineId())) {
                return FileManager.editLine(FILE_PATH, line, medicine.toLine());
            }
        }
        return false; // no such medicine
    }

    /**
     * Removes a medicine from the file.
     * @param medicineId The ID of the medicine to remove.
     * @return true if the medicine was removed; false if there is no such medicine.
     */
    public boolean deleteMedicine(String medicineId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Medicine existing = Medicine.fromLine(line);
            if (existing == null) continue;
            if (existing.getMedicineId().equals(medicineId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false; // no such medicine
    }
}
