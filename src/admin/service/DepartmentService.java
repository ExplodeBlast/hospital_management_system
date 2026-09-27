package admin.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import admin.model.Department;
import admin.repository.DepartmentRepository;
import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import notification.service.NotificationService;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;
import shared.validation.Validator;

public class DepartmentService {

    private final DepartmentRepository departmentRepository = new DepartmentRepository();
    private final UserRepository userRepository = new UserRepository();

    public List<Department> getAllDepartments() {
        SessionManager.requireRole("ADMIN", "MANAGER");
        return departmentRepository.findAll();
    }

    public Department getDepartment(String departmentId) {
        SessionManager.requireRole("ADMIN", "MANAGER");
        return departmentRepository.findById(departmentId);
    }

    public Department addDepartment(String name, String description) {
        User current = SessionManager.requireRole("ADMIN", "MANAGER");
        checkDetails(null, name, description);

        String id = CreateNewID.newID(FileConstants.DEPARTMENTS_FILE, "D");
        Department department = new Department(id, name.trim(), description.trim());
        if (!departmentRepository.addDepartment(department)) {
            return null;
        }
        new AuditService().logActivity(current, "Added department " + id + " (" + department.getName() + ").");
        return department;
    }

    public boolean updateDepartment(String departmentId, String name, String description) {
        User current = SessionManager.requireRole("ADMIN", "MANAGER");
        Department department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new IllegalArgumentException("That department no longer exists.");
        }
        checkDetails(departmentId, name, description);
        if (name.trim().equals(department.getName()) && description.trim().equals(department.getDescription())) {
            throw new IllegalArgumentException("No changes were made to the department.");
        }

        department.setName(name.trim());
        department.setDescription(description.trim());
        boolean saved = departmentRepository.updateDepartment(department);
        if (saved) {
            new AuditService().logActivity(current, "Updated department " + departmentId + ".");
        }
        return saved;
    }

    public boolean deleteDepartments(String[] departmentIds) {
        User current = SessionManager.requireRole("ADMIN", "MANAGER");

        for (String id : departmentIds) {
            Department department = departmentRepository.findById(id);
            if (department == null) {
                throw new IllegalArgumentException("Department " + id + " no longer exists.");
            }
            if (!department.getDoctorIds().isEmpty()) {
                throw new IllegalArgumentException(department.getName() + " still has "
                        + department.getDoctorIds().size() + " doctor(s) assigned. Move them to another department first.");
            }
        }

        for (String id : departmentIds) {
            if (!departmentRepository.deleteDepartment(id)) {
                return false;
            }
            new AuditService().logActivity(current, "Deleted department " + id + ".");
        }
        return true;
    }

    public Department getDepartmentOfDoctor(String doctorId) {
        SessionManager.requireRole("ADMIN");
        return findDepartmentOf(doctorId);
    }

    public List<User> getUnassignedDoctors() {
        SessionManager.requireRole("ADMIN");
        Set<String> assigned = new HashSet<>();
        for (Department department : departmentRepository.findAll()) {
            assigned.addAll(department.getDoctorIds());
        }

        List<User> doctors = new ArrayList<>();
        for (User doctor : userRepository.findByRole("DOCTOR")) {
            if (!assigned.contains(doctor.getUserID())) {
                doctors.add(doctor);
            }
        }
        return doctors;
    }

    public boolean assignDoctor(String doctorId, String departmentId) {
        User admin = SessionManager.requireRole("ADMIN");
        User doctor = userRepository.findById(doctorId);
        if (doctor == null || !doctor.getRole().equals("DOCTOR")) {
            throw new IllegalArgumentException(doctorId + " is not a doctor.");
        }
        if (findDepartmentOf(doctorId) != null) {
            throw new IllegalArgumentException(doctorId + " already has a department.");
        }
        Department department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new IllegalArgumentException("That department no longer exists.");
        }

        department.getDoctorIds().add(doctorId);
        boolean saved = departmentRepository.updateDepartment(department);
        if (saved) {
            new AuditService().logActivity(admin, "Assigned doctor " + doctorId + " to department " + departmentId + ".");
            new NotificationService().send(doctorId, "ASSIGNMENT",
                    "You have been assigned to the " + department.getName() + " department.");
        }
        return saved;
    }

    public boolean moveDoctor(String doctorId, String newDepartmentId) {
        User admin = SessionManager.requireRole("ADMIN");
        Department current = findDepartmentOf(doctorId);
        if (current == null) {
            throw new IllegalArgumentException("That doctor is no longer assigned to a department.");
        }
        Department target = departmentRepository.findById(newDepartmentId);
        if (target == null) {
            throw new IllegalArgumentException("That department no longer exists.");
        }
        if (target.getDepartmentId().equals(current.getDepartmentId())) {
            throw new IllegalArgumentException("No changes were made to the assignment.");
        }

        current.getDoctorIds().remove(doctorId);
        if (!departmentRepository.updateDepartment(current)) {
            return false;
        }
        target.getDoctorIds().add(doctorId);
        if (!departmentRepository.updateDepartment(target)) {
            current.getDoctorIds().add(doctorId);
            if (!departmentRepository.updateDepartment(current)) {
                throw new IllegalStateException(doctorId + " could not be moved to " + target.getName()
                        + " or put back into " + current.getName() + ". They now have no department - reassign them.");
            }
            return false;
        }
        new AuditService().logActivity(admin, "Moved doctor " + doctorId + " to department " + newDepartmentId + ".");
        new NotificationService().send(doctorId, "ASSIGNMENT",
                "You have been moved from " + current.getName() + " to " + target.getName() + ".");
        return true;
    }

    public boolean unassignDoctors(String[] doctorIds) {
        User admin = SessionManager.requireRole("ADMIN");
        for (String doctorId : doctorIds) {
            Department department = findDepartmentOf(doctorId);
            if (!removeDoctor(doctorId)) {
                return false;
            }
            new AuditService().logActivity(admin, "Removed doctor " + doctorId + " from their department.");
            if (department != null) {
                new NotificationService().send(doctorId, "ASSIGNMENT",
                        "You have been removed from the " + department.getName() + " department.");
            }
        }
        return true;
    }

    boolean removeDoctor(String doctorId) {
        Department department = findDepartmentOf(doctorId);
        if (department == null) return true;
        department.getDoctorIds().remove(doctorId);
        return departmentRepository.updateDepartment(department);
    }

    private Department findDepartmentOf(String doctorId) {
        for (Department department : departmentRepository.findAll()) {
            if (department.getDoctorIds().contains(doctorId)) {
                return department;
            }
        }
        return null;
    }

    private void checkDetails(String departmentId, String name, String description) {
        if (Validator.isEmpty(name)) {
            throw new IllegalArgumentException("Department name is required.");
        }
        if (Validator.isEmpty(description)) {
            throw new IllegalArgumentException("Description is required.");
        }
        for (Department other : departmentRepository.findAll()) {
            if (other.getDepartmentId().equals(departmentId)) continue;
            if (other.getName().trim().equalsIgnoreCase(name.trim())) {
                throw new IllegalArgumentException("A department called " + other.getName() + " already exists.");
            }
        }
    }
}
