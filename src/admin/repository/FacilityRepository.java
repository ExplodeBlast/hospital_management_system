package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Facility;
import admin.model.FacilityType;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes facilities.txt.
 */
public class FacilityRepository {

    private static final String FILE_PATH = FileConstants.FACILITIES_FILE;

    /**
     * Loads every facility in the file.
     * @return A list of all facilities; empty if the file has none or only malformed rows.
     */
    public List<Facility> findAll() {
        List<Facility> facilities = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Facility facility = Facility.fromLine(line);
            if (facility == null) continue; // skip a malformed row rather than crash
            facilities.add(facility);
        }
        return facilities;
    }

    /**
     * Loads every facility of one kind, e.g. all the labs.
     * @param type The kind of facility wanted.
     * @return The matching facilities, in file order.
     */
    public List<Facility> findByType(FacilityType type) {
        List<Facility> matching = new ArrayList<>();
        for (Facility facility : findAll()) {
            if (facility.getType() == type) {
                matching.add(facility);
            }
        }
        return matching;
    }

    /**
     * Finds the facility with a given ID.
     * @param facilityId The facility ID to look for.
     * @return The matching facility, or null if there is none.
     */
    public Facility findById(String facilityId) {
        for (Facility facility : findAll()) {
            if (facility.getFacilityId().equals(facilityId)) {
                return facility;
            }
        }
        return null;
    }

    /**
     * Adds a facility to the file.
     * @param facility The facility to save.
     * @return true if the facility was written.
     */
    public boolean addFacility(Facility facility) {
        return FileManager.addLine(FILE_PATH, facility.toLine());
    }

    /**
     * Updates a facility in the file.
     * @param facility The facility to update.
     * @return true if the facility was updated; false if there is no such facility.
     */
    public boolean updateFacility(Facility facility) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Facility existing = Facility.fromLine(line);
            if (existing == null) continue;
            if (existing.getFacilityId().equals(facility.getFacilityId())) {
                return FileManager.editLine(FILE_PATH, line, facility.toLine());
            }
        }
        return false; // no such facility
    }

    /**
     * Removes a facility from the file.
     * @param facilityId The ID of the facility to remove.
     * @return true if the facility was removed; false if there is no such facility.
     */
    public boolean deleteFacility(String facilityId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Facility existing = Facility.fromLine(line);
            if (existing == null) continue;
            if (existing.getFacilityId().equals(facilityId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false; // no such facility
    }
}
