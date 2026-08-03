package audit.service;

import audit.model.Audit;
import audit.repository.AuditRepository;
import shared.model.User;

/**
 * Records what users do, into the activity log.
 */
public class AuditService {
    /**
     * Logs an activity performed by a user.
     * @param user The user who performed the action.
     * @param action A description of the action performed.
     */
    public void logActivity(User user, String action) {
        String timestamp = java.time.LocalDateTime.now().toString(); // Get the current timestamp
        // Create an Audit object with the provided details
        Audit audit = new Audit(timestamp, user.getUserID(), user.getUsername(), user.getRole(), action);

        // Save the audit log using the repository
        AuditRepository auditRepository = new AuditRepository();
        auditRepository.saveAuditLog(audit);
    }
}
