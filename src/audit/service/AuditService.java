package audit.service;

import audit.model.Audit;
import audit.repository.AuditRepository;
import shared.model.User;

public class AuditService {
    public void logActivity(User user, String action) {
        String timestamp = java.time.LocalDateTime.now().toString();
        Audit audit = new Audit(timestamp, user.getUserID(), user.getUsername(), user.getRole(), action);

        AuditRepository auditRepository = new AuditRepository();
        auditRepository.saveAuditLog(audit);
    }
}
