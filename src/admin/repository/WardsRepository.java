package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Ward;
import common.constants.FileConstants;
import common.utils.FileManager;

public class WardsRepository {

    private static final String FILE_PATH = FileConstants.WARDS_FILE;

    public List<Ward> findAll() {
        List<Ward> wards = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Ward ward = Ward.fromLine(line);
            if (ward == null) continue;
            wards.add(ward);
        }
        return wards;
    }

    public Ward findById(String wardId) {
        for (Ward ward : findAll()) {
            if (ward.getWardId().equals(wardId)) {
                return ward;
            }
        }
        return null;
    }

    public boolean addWard(Ward ward) {
        return FileManager.addLine(FILE_PATH, ward.toLine());
    }

    public boolean updateWard(Ward ward) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Ward existing = Ward.fromLine(line);
            if (existing == null) continue;
            if (existing.getWardId().equals(ward.getWardId())) {
                return FileManager.editLine(FILE_PATH, line, ward.toLine());
            }
        }
        return false;
    }

    public boolean deleteWard(String wardId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Ward existing = Ward.fromLine(line);
            if (existing == null) continue;
            if (existing.getWardId().equals(wardId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
