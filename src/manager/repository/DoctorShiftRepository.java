package manager.repository;

import common.constants.FileConstants;
import common.utils.FileManager;
import manager.model.DoctorShift;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository layer for DoctorShift.
 * Responsible ONLY for reading/writing/updating/deleting data/doctor_shifts.txt.
 * No validation, no business rules — that belongs in DoctorShiftService.
 */
public class DoctorShiftRepository {

    private final String filePath = FileConstants.DOCTOR_SHIFTS_FILE;

    /** Returns every stored shift. Skips (and ignores) any corrupted lines. */
    public List<DoctorShift> findAll() {
        List<DoctorShift> shifts = new ArrayList<>();
        for (String line : FileManager.readLines(filePath)) {
            DoctorShift shift = DoctorShift.fromLine(line);
            if (shift != null) {
                shifts.add(shift);
            }
        }
        return shifts;
    }

    public DoctorShift findById(String shiftID) {
        for (DoctorShift shift : findAll()) {
            if (shift.getShiftId().equals(shiftID)) {
                return shift;
            }
        }
        return null;
    }

    public List<DoctorShift> findByDoctorID(String doctorID) {
        List<DoctorShift> result = new ArrayList<>();
        for (DoctorShift shift : findAll()) {
            if (shift.getDoctorId().equals(doctorID)) {
                result.add(shift);
            }
        }
        return result;
    }

    /** Appends a new shift record. Returns true if the write succeeded. */
    public boolean create(DoctorShift shift) {
        return FileManager.addLine(filePath, shift.toLine());
    }

    /**
     * Replaces the stored line for this shift's ID with the updated one.
     * FileManager.editLine matches on the exact OLD line, so we first look up
     * the shift as it currently exists on disk to get that exact old line.
     * Returns true if the shift existed and was replaced.
     */
    public boolean update(DoctorShift updated) {
        for (String line : FileManager.readLines(filePath)) {
            DoctorShift existing = DoctorShift.fromLine(line);
            if (existing != null && existing.getShiftId().equals(updated.getShiftId())) {
                return FileManager.editLine(filePath, line, updated.toLine());
            }
        }
        return false;
    }

    /**
     * Removes a shift by ID. FileManager.deleteLine matches on exact line text,
     * so we look the shift up first to get its exact stored line.
     * Returns true if a record was actually removed.
     */
    public boolean delete(String shiftID) {
        for (String line : FileManager.readLines(filePath)) {
            DoctorShift existing = DoctorShift.fromLine(line);
            if (existing != null && existing.getShiftId().equals(shiftID)) {
                return FileManager.deleteLine(filePath, line);
            }
        }
        return false;
    }
}
