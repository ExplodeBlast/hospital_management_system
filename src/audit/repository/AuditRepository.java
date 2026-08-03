package audit.repository;

import java.util.ArrayList;
import java.util.List;

import audit.model.Audit;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes activity_log.txt.
 */
public class AuditRepository {

    private static final String FilePath = FileConstants.ACTIVITY_LOG_FILE;

    /**
     * Saves an audit log entry to the activity log file.
     * The audit log entry is represented as a line of text in the format:
     * timestamp|userId|username|userRole|action
     * @param audit
     * @return
     */
    public boolean saveAuditLog(Audit audit) {
        String line = audit.toLine();

        if (!FileManager.addLine(FilePath, line)) {
            throw new RuntimeException("Failed to save audit log.");
        }
        return true;
    }

    /**
     * Updates an existing audit log entry in the activity log file.
     * @param oldAuditData The existing audit log entry to be updated.
     * @param newAuditData The new audit log entry to replace the old one.
     * @return true if the update was successful, false otherwise.
     */
    public boolean updateAuditLog(String oldAuditData, String newAuditData) {
        if (!FileManager.editLine(FilePath, oldAuditData, newAuditData)) {
            throw new RuntimeException("Failed to update audit log.");
        }
        return true;
    }

    /**
     * Deletes an audit log entry from the activity log file.
     * @param auditData The audit log entry to be deleted.
     * @return true if the deletion was successful, false otherwise.
     */
    public boolean deleteAuditLog(String auditData) {
        if (!FileManager.deleteLine(FilePath, auditData)) {
            throw new RuntimeException("Failed to delete audit log.");
        }
        return true;
    }

    /**
     * Retrieves all audit log entries from the activity log file.
     * based on the provided user ID.
     * @param userId The user ID to filter the audit log entries.
     * @return A list of Audit objects representing all audit log entries.
     */
    public List<Audit> findByUserId(String userId) {
        List<Audit> result = new ArrayList<>();

        for (String line : FileManager.readLines(FilePath)) {
            Audit audit = Audit.fromLine(line);
            if (audit == null) continue; // Skip invalid lines
            if (audit.getLog_User_ID().equals(userId)) {
                result.add(audit);
            }
        }
        return result;
    }
}
