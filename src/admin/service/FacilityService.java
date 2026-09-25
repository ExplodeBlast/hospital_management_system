package admin.service;

import java.util.Arrays;
import java.util.List;

import admin.model.Facility;
import admin.model.FacilityType;
import admin.repository.FacilityRepository;
import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

public class FacilityService {

    private final FacilityRepository facilityRepository = new FacilityRepository();

    public List<Facility> getFacilities(FacilityType type) {
        SessionManager.requireRole("ADMIN");
        return facilityRepository.findByType(type);
    }

    public Facility getFacility(String facilityId) {
        SessionManager.requireRole("ADMIN");
        return facilityRepository.findById(facilityId);
    }

    public Facility addFacility(FacilityType type, String name, String status) {
        User admin = SessionManager.requireRole("ADMIN");
        checkDetails(type, name, status);

        String id = CreateNewID.newID(FileConstants.FACILITIES_FILE, type.getIdPrefix());
        Facility facility = new Facility(id, type, name.trim(), status);
        if (!facilityRepository.addFacility(facility)) {
            return null;
        }
        new AuditService().logActivity(admin, "Added " + type.getLabel().toLowerCase() + " " + id + " (" + facility.getName() + ").");
        return facility;
    }

    public boolean updateFacility(String facilityId, String name, String status) {
        User admin = SessionManager.requireRole("ADMIN");
        Facility facility = facilityRepository.findById(facilityId);
        if (facility == null) {
            throw new IllegalArgumentException("That facility no longer exists.");
        }
        checkDetails(facility.getType(), name, status);
        if (name.trim().equals(facility.getName()) && status.equals(facility.getStatus())) {
            throw new IllegalArgumentException("No changes were made to the " + facility.getType().getLabel().toLowerCase() + ".");
        }

        facility.setName(name.trim());
        facility.setStatus(status);
        boolean saved = facilityRepository.updateFacility(facility);
        if (saved) {
            new AuditService().logActivity(admin, "Updated " + facility.getType().getLabel().toLowerCase() + " " + facilityId + ".");
        }
        return saved;
    }

    public boolean deleteFacilities(String[] facilityIds) {
        User admin = SessionManager.requireRole("ADMIN");
        for (String id : facilityIds) {
            if (facilityRepository.findById(id) == null) {
                throw new IllegalArgumentException("Facility " + id + " no longer exists.");
            }
        }
        for (String id : facilityIds) {
            if (!facilityRepository.deleteFacility(id)) {
                return false;
            }
            new AuditService().logActivity(admin, "Deleted facility " + id + ".");
        }
        return true;
    }

    private void checkDetails(FacilityType type, String name, String status) {
        if (type == null) {
            throw new IllegalArgumentException("Choose a facility type.");
        }
        if (Validator.isEmpty(name)) {
            throw new IllegalArgumentException("Name must be filled.");
        }
        if (!Arrays.asList(Facility.STATUSES).contains(status)) {
            throw new IllegalArgumentException("Choose a valid status.");
        }
    }
}
