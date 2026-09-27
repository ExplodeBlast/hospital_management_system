package manager.repository;

import common.constants.FileConstants;
import common.utils.FileManager;
import java.util.ArrayList;
import java.util.List;
import manager.model.DoctorShift;

// Handles saving and loading doctor shifts from the data file.
public class DoctorShiftRepository {

    private final String filePath = FileConstants.DOCTOR_SHIFTS_FILE;

    // Bad lines are ignored when the file is read.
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

    // Add a new shift to the end of the file.
    public boolean create(DoctorShift shift) {
        return FileManager.addLine(filePath, shift.toLine());
    }

    // Find the old line first because editLine needs the exact text to replace.
    public boolean update(DoctorShift updated) {
        for (String line : FileManager.readLines(filePath)) {
            DoctorShift existing = DoctorShift.fromLine(line);
            if (existing != null && existing.getShiftId().equals(updated.getShiftId())) {
                return FileManager.editLine(filePath, line, updated.toLine());
            }
        }
        return false;
    }

    // Look up the stored line first, then remove it from the file.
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
