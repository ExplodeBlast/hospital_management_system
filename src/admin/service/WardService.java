package admin.service;

import java.util.List;

import admin.model.Ward;
import admin.repository.WardsRepository;
import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

public class WardService {

    private final WardsRepository wardsRepository = new WardsRepository();

    public List<Ward> getAllWards() {
        SessionManager.requireRole("ADMIN");
        return wardsRepository.findAll();
    }

    public Ward getWard(String wardId) {
        SessionManager.requireRole("ADMIN");
        return wardsRepository.findById(wardId);
    }

    public Ward addWard(String name, String capacityText, String occupancyText) {
        User admin = SessionManager.requireRole("ADMIN");
        int[] numbers = checkDetails(name, capacityText, occupancyText);

        String id = CreateNewID.newID(FileConstants.WARDS_FILE, "W");
        Ward ward = new Ward(id, name.trim(), numbers[0], numbers[1]);
        if (!wardsRepository.addWard(ward)) {
            return null;
        }
        new AuditService().logActivity(admin, "Added ward " + id + " (" + ward.getName() + ").");
        return ward;
    }

    public boolean updateWard(String wardId, String name, String capacityText, String occupancyText) {
        User admin = SessionManager.requireRole("ADMIN");
        Ward ward = wardsRepository.findById(wardId);
        if (ward == null) {
            throw new IllegalArgumentException("That ward no longer exists.");
        }
        int[] numbers = checkDetails(name, capacityText, occupancyText);
        if (name.trim().equals(ward.getName()) && numbers[0] == ward.getCapacity() && numbers[1] == ward.getOccupancy()) {
            throw new IllegalArgumentException("No changes were made to the ward.");
        }

        ward.setName(name.trim());
        ward.setCapacity(numbers[0]);
        ward.setOccupancy(numbers[1]);
        boolean saved = wardsRepository.updateWard(ward);
        if (saved) {
            new AuditService().logActivity(admin, "Updated ward " + wardId + ".");
        }
        return saved;
    }

    public boolean deleteWards(String[] wardIds) {
        User admin = SessionManager.requireRole("ADMIN");
        for (String id : wardIds) {
            if (wardsRepository.findById(id) == null) {
                throw new IllegalArgumentException("Ward " + id + " no longer exists.");
            }
        }
        for (String id : wardIds) {
            if (!wardsRepository.deleteWard(id)) {
                return false;
            }
            new AuditService().logActivity(admin, "Deleted ward " + id + ".");
        }
        return true;
    }

    private int[] checkDetails(String name, String capacityText, String occupancyText) {
        if (Validator.isEmpty(name) || Validator.isEmpty(capacityText) || Validator.isEmpty(occupancyText)) {
            throw new IllegalArgumentException("All fields must be filled.");
        }

        int capacity;
        int occupancy;
        try {
            capacity = Integer.parseInt(capacityText.trim());
            occupancy = Integer.parseInt(occupancyText.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Capacity and occupancy must be whole numbers.");
        }

        if (capacity < 0 || occupancy < 0) {
            throw new IllegalArgumentException("Capacity and occupancy cannot be negative.");
        }
        if (occupancy > capacity) {
            throw new IllegalArgumentException("Occupancy cannot exceed capacity.");
        }
        return new int[]{capacity, occupancy};
    }
}
