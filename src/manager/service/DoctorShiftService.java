package manager.service;

import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Business logic for doctor shifts: validation, ID generation, overlap checking.
 * GUI classes must call this layer, never DoctorShiftRepository directly.
 */
public class DoctorShiftService {

    private final DoctorShiftRepository repository;

    public DoctorShiftService(DoctorShiftRepository repository) {
        this.repository = repository;
    }

    public List<DoctorShift> getAllShifts() {
        return repository.findAll();
    }

    public List<DoctorShift> getShiftsForDoctor(String doctorID) {
        return repository.findByDoctorID(doctorID);
    }

    public DoctorShift createShift(String doctorID, String day, String startTime, String endTime) {
        validateShiftInput(doctorID, day, startTime, endTime);

        if (hasOverlap(doctorID, day, startTime, endTime, null)) {
            throw new IllegalArgumentException(
                    "This doctor already has an overlapping shift on " + day + ".");
        }

        String shiftID = generateShiftID();
        DoctorShift shift = new DoctorShift(shiftID, doctorID, day, startTime, endTime);

        boolean saved = repository.create(shift);
        if (!saved) {
            throw new IllegalArgumentException("Failed to save shift. Please try again.");
        }
        return shift;
    }

    public void updateShift(String shiftID, String doctorID, String day, String startTime, String endTime) {
        validateShiftInput(doctorID, day, startTime, endTime);

        if (hasOverlap(doctorID, day, startTime, endTime, shiftID)) {
            throw new IllegalArgumentException(
                    "This doctor already has an overlapping shift on " + day + ".");
        }

        DoctorShift updated = new DoctorShift(shiftID, doctorID, day, startTime, endTime);
        boolean found = repository.update(updated);
        if (!found) {
            throw new IllegalArgumentException("Shift not found: " + shiftID);
        }
    }

    public void deleteShift(String shiftID) {
        boolean found = repository.delete(shiftID);
        if (!found) {
            throw new IllegalArgumentException("Shift not found: " + shiftID);
        }
    }

    // ---------- Business rules ----------

    private void validateShiftInput(String doctorID, String day, String startTime, String endTime) {
        if (doctorID == null || doctorID.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor is required.");
        }
        if (day == null || day.trim().isEmpty()) {
            throw new IllegalArgumentException("Date is required.");
        }
        try {
            LocalDate.parse(day); // expects yyyy-MM-dd, matches the dashboard's date spinner
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Date must be in yyyy-MM-dd format.");
        }

        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(startTime);
            end = LocalTime.parse(endTime);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Time must be in HH:mm format (e.g. 09:00).");
        }

        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
    }

    private boolean hasOverlap(String doctorID, String day, String startTime, String endTime, String excludeShiftID) {
        LocalTime newStart = LocalTime.parse(startTime);
        LocalTime newEnd = LocalTime.parse(endTime);

        for (DoctorShift shift : repository.findByDoctorID(doctorID)) {
            if (excludeShiftID != null && shift.getShiftId().equals(excludeShiftID)) {
                continue; // skip the record being edited
            }
            if (!shift.getDay().equals(day)) {
                continue;
            }
            LocalTime existingStart = LocalTime.parse(shift.getStartTime());
            LocalTime existingEnd = LocalTime.parse(shift.getEndTime());

            boolean overlaps = newStart.isBefore(existingEnd) && existingStart.isBefore(newEnd);
            if (overlaps) {
                return true;
            }
        }
        return false;
    }

    /** Simple sequential ID generator based on the highest existing shift ID. */
    private String generateShiftID() {
        int max = 0;
        for (DoctorShift shift : repository.findAll()) {
            String numericPart = shift.getShiftId().replaceAll("\\D", "");
            if (!numericPart.isEmpty()) {
                max = Math.max(max, Integer.parseInt(numericPart));
            }
        }
        return String.format("SH%03d", max + 1);
    }
}