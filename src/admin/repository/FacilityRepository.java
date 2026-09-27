package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Facility;
import admin.model.FacilityType;
import common.constants.FileConstants;
import common.utils.FileManager;

public class FacilityRepository {

    private static final String FILE_PATH = FileConstants.FACILITIES_FILE;

    public List<Facility> findAll() {
        List<Facility> facilities = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Facility facility = Facility.fromLine(line);
            if (facility == null) continue;
            facilities.add(facility);
        }
        return facilities;
    }

    public List<Facility> findByType(FacilityType type) {
        List<Facility> matching = new ArrayList<>();
        for (Facility facility : findAll()) {
            if (facility.getType() == type) {
                matching.add(facility);
            }
        }
        return matching;
    }

    public Facility findById(String facilityId) {
        for (Facility facility : findAll()) {
            if (facility.getFacilityId().equals(facilityId)) {
                return facility;
            }
        }
        return null;
    }

    public boolean addFacility(Facility facility) {
        return FileManager.addLine(FILE_PATH, facility.toLine());
    }

    public boolean updateFacility(Facility facility) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Facility existing = Facility.fromLine(line);
            if (existing == null) continue;
            if (existing.getFacilityId().equals(facility.getFacilityId())) {
                return FileManager.editLine(FILE_PATH, line, facility.toLine());
            }
        }
        return false;
    }

    public boolean deleteFacility(String facilityId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Facility existing = Facility.fromLine(line);
            if (existing == null) continue;
            if (existing.getFacilityId().equals(facilityId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
