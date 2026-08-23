package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Ward;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes wards.txt.
 */
public class WardsRepository {

    private static final String FILE_PATH = FileConstants.WARDS_FILE;

    /**
     * Loads every ward in the file.
     * @return A list of all wards; empty if the file has none or only malformed rows.
     */
    public List<Ward> findAll() {
        List<Ward> wards = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Ward ward = Ward.fromLine(line);
            if (ward == null) continue; // skip a malformed row rather than crash
            wards.add(ward);
        }
        return wards;
    }

    /**
     * Finds the ward with a given ID.
     * @param wardId The ward ID to look for.
     * @return The matching ward, or null if there is none.
     */
    public Ward findById(String wardId) {
        for (Ward ward : findAll()) {
            if (ward.getWardId().equals(wardId)) {
                return ward;
            }
        }
        return null;
    }

    /**
     * Adds a ward to the file.
     * @param ward The ward to save.
     * @return true if the ward was written.
     */
    public boolean addWard(Ward ward) {
        return FileManager.addLine(FILE_PATH, ward.toLine());
    }

    /**
     * Updates a ward in the file.
     * @param ward The ward to update.
     * @return true if the ward was updated; false if there is no such ward.
     */
    public boolean updateWard(Ward ward) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Ward existing = Ward.fromLine(line);
            if (existing == null) continue;
            if (existing.getWardId().equals(ward.getWardId())) {
                return FileManager.editLine(FILE_PATH, line, ward.toLine());
            }
        }
        return false; // no such ward
    }

    /**
     * Removes a ward from the file.
     * @param wardId The ID of the ward to remove.
     * @return true if the ward was removed; false if there is no such ward.
     */
    public boolean deleteWard(String wardId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Ward existing = Ward.fromLine(line);
            if (existing == null) continue;
            if (existing.getWardId().equals(wardId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false; // no such ward
    }
}
