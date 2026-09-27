package manager.service;

import admin.service.DoctorManagerService;
import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import notification.service.NotificationService;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;
import shared.validation.Validator;

// The rules for creating, editing, and deleting doctor shifts are kept here.
public class DoctorShiftService {

    private final DoctorShiftRepository repository;
    private final UserRepository userRepository = new UserRepository();
    private final DoctorManagerService doctorManagerService = new DoctorManagerService();

    public DoctorShiftService() {
        this(new DoctorShiftRepository());
    }

    public DoctorShiftService(DoctorShiftRepository repository) {
        this.repository = repository;
    }

    public List<DoctorShift> getAllShifts() {
        User current = SessionManager.requireRole("MANAGER", "ADMIN");
        List<String> myDoctorIds = current.getRole().equals("MANAGER")
                ? doctorManagerService.getDoctorIdsForManager(current.getUserID())
                : null;

        List<DoctorShift> shifts = new ArrayList<>();
        for (DoctorShift shift : repository.findAll()) {
            if (!Validator.isValidDate(shift.getDay()) || !Validator.isValidTime(shift.getStartTime())
                    || !Validator.isValidTime(shift.getEndTime())) {
                continue;
            }
            if (myDoctorIds == null || myDoctorIds.contains(shift.getDoctorId())) {
                shifts.add(shift);
            }
        }
        return shifts;
    }

    public List<DoctorShift> getShiftsForDoctor(String doctorID) {
        User current = SessionManager.requireRole("MANAGER", "ADMIN", "DOCTOR", "PATIENT");
        if (current.getRole().equals("MANAGER")) {
            checkAssignedToManager(current, doctorID);
        }
        return repository.findByDoctorID(doctorID);
    }

    public List<User> getDoctorsForManager() {
        User current = SessionManager.requireRole("MANAGER");
        List<User> doctors = new ArrayList<>();
        for (String doctorId : doctorManagerService.getDoctorIdsForManager(current.getUserID())) {
            User doctor = userRepository.findById(doctorId);
            if (doctor != null && doctor.getRole().equals("DOCTOR")) {
                doctors.add(doctor);
            }
        }
        return doctors;
    }

    public DoctorShift createShift(String doctorID, String day, String startTime, String endTime) {
        User current = SessionManager.requireRole("MANAGER");
        validateShiftInput(doctorID, day, startTime, endTime);
        checkAssignedToManager(current, doctorID);

        if (hasOverlap(doctorID, day, startTime, endTime, null)) {
            throw new IllegalArgumentException(
                    "This doctor already has an overlapping shift on " + day + ".");
        }

        String shiftID = CreateNewID.newID(FileConstants.DOCTOR_SHIFTS_FILE, "SH");
        DoctorShift shift = new DoctorShift(shiftID, doctorID, day, startTime, endTime);

        boolean saved = repository.create(shift);
        if (!saved) {
            throw new IllegalArgumentException("Failed to save shift. Please try again.");
        }
        new AuditService().logActivity(current, "Added shift " + shiftID + " for doctor " + doctorID + " on " + day);
        new NotificationService().send(doctorID, "SHIFT", "You have a new shift on " + describe(shift) + ".");
        return shift;
    }

    public void updateShift(String shiftID, String doctorID, String day, String startTime, String endTime) {
        User current = SessionManager.requireRole("MANAGER");
        DoctorShift existing = repository.findById(shiftID);
        if (existing == null) {
            throw new IllegalArgumentException("Shift not found: " + shiftID);
        }
        checkAssignedToManager(current, existing.getDoctorId());

        validateShiftInput(doctorID, day, startTime, endTime);
        checkAssignedToManager(current, doctorID);

        if (hasOverlap(doctorID, day, startTime, endTime, shiftID)) {
            throw new IllegalArgumentException(
                    "This doctor already has an overlapping shift on " + day + ".");
        }

        DoctorShift updated = new DoctorShift(shiftID, doctorID, day, startTime, endTime);
        boolean found = repository.update(updated);
        if (!found) {
            throw new IllegalArgumentException("Shift not found: " + shiftID);
        }
        new AuditService().logActivity(current, "Updated shift " + shiftID);

        NotificationService notifications = new NotificationService();
        if (doctorID.equals(existing.getDoctorId())) {
            notifications.send(doctorID, "SHIFT", "Your shift on " + existing.getDay() + " from " + existing.getStartTime()
                    + " to " + existing.getEndTime() + " has moved to " + describe(updated) + ".");
        } else {
            notifications.send(existing.getDoctorId(), "SHIFT",
                    "Your shift on " + describe(existing) + " was given to another doctor.");
            notifications.send(doctorID, "SHIFT", "You have a new shift on " + describe(updated) + ".");
        }
    }

    public void deleteShift(String shiftID) {
        User current = SessionManager.requireRole("MANAGER");
        DoctorShift existing = repository.findById(shiftID);
        if (existing == null) {
            throw new IllegalArgumentException("Shift not found: " + shiftID);
        }
        checkAssignedToManager(current, existing.getDoctorId());

        if (!repository.delete(shiftID)) {
            throw new IllegalArgumentException("Shift not found: " + shiftID);
        }
        new AuditService().logActivity(current, "Deleted shift " + shiftID);
        new NotificationService().send(existing.getDoctorId(), "SHIFT", "Your shift on " + describe(existing) + " was cancelled.");
    }

    public int deleteShiftsForDoctor(String doctorID) {
        User current = SessionManager.requireRole("ADMIN");
        int deleted = 0;
        for (DoctorShift shift : repository.findByDoctorID(doctorID)) {
            if (repository.delete(shift.getShiftId())) {
                deleted++;
            }
        }
        if (deleted > 0) {
            new AuditService().logActivity(current, "Deleted " + deleted + " shift(s) of doctor " + doctorID);
        }
        return deleted;
    }

    private String describe(DoctorShift shift) {
        return shift.getDay() + " from " + shift.getStartTime() + " to " + shift.getEndTime() + " (" + shift.getShiftId() + ")";
    }

    // Checks the values before a shift is saved.

    private void validateShiftInput(String doctorID, String day, String startTime, String endTime) {
        if (doctorID == null || doctorID.trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor is required.");
        }
        User doctor = userRepository.findById(doctorID);
        if (doctor == null || !doctor.getRole().equals("DOCTOR")) {
            throw new IllegalArgumentException("No doctor found with ID " + doctorID + ".");
        }

        if (day == null || day.trim().isEmpty()) {
            throw new IllegalArgumentException("Date is required.");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(day); // the date picker uses yyyy-MM-dd
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Date must be in yyyy-MM-dd format.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Shifts cannot be set on a past date.");
        }

        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Start and end time are required.");
        }
        if (!Validator.isValidTime(startTime) || !Validator.isValidTime(endTime)) {
            throw new IllegalArgumentException("Time must be in HH:mm format (e.g. 09:00).");
        }
        LocalTime start = LocalTime.parse(startTime);
        LocalTime end = LocalTime.parse(endTime);

        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("A shift cannot start in the past.");
        }
    }

    private void checkAssignedToManager(User manager, String doctorID) {
        if (manager.getRole().equals("MANAGER")
                && !doctorManagerService.getDoctorIdsForManager(manager.getUserID()).contains(doctorID)) {
            throw new IllegalArgumentException("Doctor " + doctorID + " is not assigned to you.");
        }
    }

    private boolean hasOverlap(String doctorID, String day, String startTime, String endTime, String excludeShiftID) {
        LocalTime newStart = LocalTime.parse(startTime);
        LocalTime newEnd = LocalTime.parse(endTime);

        for (DoctorShift shift : repository.findByDoctorID(doctorID)) {
            if (excludeShiftID != null && shift.getShiftId().equals(excludeShiftID)) {
                continue; // do not compare the shift with itself
            }
            if (!shift.getDay().equals(day)) {
                continue;
            }
            LocalTime existingStart;
            LocalTime existingEnd;
            try {
                existingStart = LocalTime.parse(shift.getStartTime());
                existingEnd = LocalTime.parse(shift.getEndTime());
            } catch (DateTimeParseException e) {
                continue;
            }

            boolean overlaps = newStart.isBefore(existingEnd) && existingStart.isBefore(newEnd);
            if (overlaps) {
                return true;
            }
        }
        return false;
    }
}
