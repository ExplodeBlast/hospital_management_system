package admin.service;

import java.util.ArrayList;
import java.util.List;

import admin.model.DoctorManagerAssignment;
import admin.repository.DoctorManagerRepository;
import audit.service.AuditService;
import common.session.SessionManager;
import notification.service.NotificationService;
import shared.model.User;
import shared.repository.UserRepository;

public class DoctorManagerService {

    private final DoctorManagerRepository repository = new DoctorManagerRepository();
    private final UserRepository userRepository = new UserRepository();

    public List<String> getDoctorIdsForManager(String managerId) {
        User current = SessionManager.requireRole("ADMIN", "MANAGER");
        if (current.getRole().equals("MANAGER") && !current.getUserID().equals(managerId)) {
            throw new SecurityException("You can only view the doctors assigned to you.");
        }
        List<String> doctorIds = new ArrayList<>();
        for (DoctorManagerAssignment assignment : repository.findAll()) {
            if (assignment.getManagerId().equals(managerId)) {
                doctorIds.add(assignment.getDoctorId());
            }
        }
        return doctorIds;
    }

    public String getManagerIdForDoctor(String doctorId) {
        SessionManager.requireRole("ADMIN", "MANAGER");
        DoctorManagerAssignment assignment = repository.findByDoctorId(doctorId);
        return assignment == null ? null : assignment.getManagerId();
    }

    public List<DoctorManagerAssignment> getAllAssignments() {
        SessionManager.requireRole("ADMIN");
        return repository.findAll();
    }

    public boolean assignManager(String doctorId, String managerId) {
        User admin = SessionManager.requireRole("ADMIN");
        checkDoctorAndManager(doctorId, managerId);
        if (repository.findByDoctorId(doctorId) != null) {
            throw new IllegalArgumentException("Doctor " + doctorId + " already has a manager. Edit the assignment instead.");
        }

        boolean saved = repository.add(new DoctorManagerAssignment(doctorId, managerId));
        if (saved) {
            new AuditService().logActivity(admin, "Assigned doctor " + doctorId + " to manager " + managerId + ".");
            NotificationService notifications = new NotificationService();
            notifications.send(doctorId, "ASSIGNMENT", nameOf(managerId) + " is now your manager.");
            notifications.send(managerId, "ASSIGNMENT", nameOf(doctorId) + " (" + doctorId + ") has been assigned to you.");
        }
        return saved;
    }

    public boolean reassignManager(String doctorId, String managerId) {
        User admin = SessionManager.requireRole("ADMIN");
        checkDoctorAndManager(doctorId, managerId);
        DoctorManagerAssignment current = repository.findByDoctorId(doctorId);
        if (current == null) {
            throw new IllegalArgumentException("Doctor " + doctorId + " has no manager yet.");
        }
        if (current.getManagerId().equals(managerId)) {
            throw new IllegalArgumentException("Doctor " + doctorId + " is already assigned to that manager.");
        }

        boolean saved = repository.update(new DoctorManagerAssignment(doctorId, managerId));
        if (saved) {
            new AuditService().logActivity(admin, "Moved doctor " + doctorId + " to manager " + managerId + ".");
            NotificationService notifications = new NotificationService();
            notifications.send(doctorId, "ASSIGNMENT", nameOf(managerId) + " is now your manager.");
            notifications.send(current.getManagerId(), "ASSIGNMENT",
                    nameOf(doctorId) + " (" + doctorId + ") is no longer assigned to you.");
            notifications.send(managerId, "ASSIGNMENT", nameOf(doctorId) + " (" + doctorId + ") has been assigned to you.");
        }
        return saved;
    }

    public boolean unassignManager(String doctorId) {
        User admin = SessionManager.requireRole("ADMIN");
        DoctorManagerAssignment current = repository.findByDoctorId(doctorId);
        if (current == null) {
            throw new IllegalArgumentException("Doctor " + doctorId + " has no manager.");
        }

        boolean removed = repository.deleteByDoctorId(doctorId);
        if (removed) {
            new AuditService().logActivity(admin, "Removed the manager of doctor " + doctorId + ".");
            String managerId = current.getManagerId();
            NotificationService notifications = new NotificationService();
            notifications.send(doctorId, "ASSIGNMENT", nameOf(managerId) + " is no longer your manager.");
            notifications.send(managerId, "ASSIGNMENT", nameOf(doctorId) + " (" + doctorId + ") is no longer assigned to you.");
        }
        return removed;
    }

    void removeAssignmentsOf(String userId) {
        for (DoctorManagerAssignment assignment : repository.findAll()) {
            if (assignment.getDoctorId().equals(userId) || assignment.getManagerId().equals(userId)) {
                repository.deleteByDoctorId(assignment.getDoctorId());
            }
        }
    }

    private String nameOf(String userId) {
        User user = userRepository.findById(userId);
        return user == null ? userId : user.getFullName();
    }

    private void checkDoctorAndManager(String doctorId, String managerId) {
        User doctor = doctorId == null ? null : userRepository.findById(doctorId);
        if (doctor == null || !doctor.getRole().equals("DOCTOR")) {
            throw new IllegalArgumentException(doctorId + " is not a doctor.");
        }
        User manager = managerId == null ? null : userRepository.findById(managerId);
        if (manager == null || !manager.getRole().equals("MANAGER")) {
            throw new IllegalArgumentException(managerId + " is not a medical manager.");
        }
    }
}
