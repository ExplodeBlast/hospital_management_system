package audit.repository;

import java.util.ArrayList;
import java.util.List;

import audit.model.Audit;
import common.constants.FileConstants;
import common.utils.FileManager;

public class AuditRepository {

    private static final String FilePath = FileConstants.ACTIVITY_LOG_FILE;

    public boolean saveAuditLog(Audit audit) {
        String line = audit.toLine();

        if (!FileManager.addLine(FilePath, line)) {
            throw new RuntimeException("Failed to save audit log.");
        }
        return true;
    }

    public boolean updateAuditLog(String oldAuditData, String newAuditData) {
        if (!FileManager.editLine(FilePath, oldAuditData, newAuditData)) {
            throw new RuntimeException("Failed to update audit log.");
        }
        return true;
    }

    public boolean deleteAuditLog(String auditData) {
        if (!FileManager.deleteLine(FilePath, auditData)) {
            throw new RuntimeException("Failed to delete audit log.");
        }
        return true;
    }

    public List<Audit> findByUserId(String userId) {
        List<Audit> result = new ArrayList<>();

        for (String line : FileManager.readLines(FilePath)) {
            Audit audit = Audit.fromLine(line);
            if (audit == null) continue;
            if (audit.getLog_User_ID().equals(userId)) {
                result.add(audit);
            }
        }
        return result;
    }
}
