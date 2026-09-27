package admin.service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

import appointment.repository.AppointmentRepository;
import audit.service.AuditService;
import auth.service.AuthenticationService;
import auth.service.EncryptionService;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.session.SessionManager;
import manager.service.DoctorShiftService;
import medicalrecord.repository.MedicalRecordRepository;
import notification.service.NotificationService;
import patient.repository.FeedbackRepository;
import shared.model.User;
import shared.repository.UserRepository;

public class UserService {

    private final UserRepository userRepository = new UserRepository();
    private final AuthenticationService authService = new AuthenticationService();
    private final ConsultationRateService rateService = new ConsultationRateService();
    private final DepartmentService departmentService = new DepartmentService();
    private final DoctorManagerService doctorManagerService = new DoctorManagerService();
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private final SecureRandom random = new SecureRandom();

    public List<User> getAllUsers() {
        SessionManager.requireRole("ADMIN");
        return userRepository.findAll();
    }

    public List<User> getUsersByRole(String role) {
        SessionManager.requireRole("ADMIN");
        return userRepository.findByRole(role);
    }

    public User getUser(String userId) {
        SessionManager.requireRole("ADMIN");
        return userRepository.findById(userId);
    }

    public User addUser(String username, String password, String fullName, String gender,
                        String phone, String email, String role, String consultationRate) {
        SessionManager.requireRole("ADMIN");
        User form = User.create("", username, password, fullName, gender, phone, email, role);
        if (form == null) {
            throw new IllegalArgumentException("The selected role is invalid.");
        }

        double rate = 0;
        if (role.equals("DOCTOR")) {
            rate = rateService.parseAmount(consultationRate);
        }

        User created = authService.register(form);
        if (created == null) {
            return null;
        }

        if (role.equals("DOCTOR") && !rateService.saveRate(created.getUserID(), rate)) {
            userRepository.deleteUser(created.getUserID());
            return null;
        }
        new NotificationService().send(created.getUserID(), "ACCOUNT", "Welcome, " + created.getFullName()
                + ". An admin has created your " + role.toLowerCase() + " account (" + created.getUserID() + ").");
        return created;
    }

    public boolean updateUser(String userId, String username, String fullName, String gender, String phone, String email) {
        User admin = SessionManager.requireRole("ADMIN");
        User user = userRepository.findById(userId);
        if (user == null) {
            throw new IllegalArgumentException("That user no longer exists.");
        }
        authService.checkUserDetails(userId, username, fullName, gender, phone, email);

        if (username.trim().equals(user.getUsername()) && fullName.trim().equals(user.getFullName())
                && gender.equals(user.getGender()) && phone.trim().equals(user.getPhone())
                && email.trim().equals(user.getEmail())) {
            throw new IllegalArgumentException("No changes were made to the user.");
        }

        user.setUsername(username.trim());
        user.setFullName(fullName.trim());
        user.setGender(gender);
        user.setPhone(phone.trim());
        user.setEmail(email.trim());
        boolean saved = userRepository.updateUser(user);
        if (saved) {
            if (userId.equals(admin.getUserID())) {
                // the dashboard header holds the session user, so copy the saved details onto it
                admin.setUsername(user.getUsername());
                admin.setFullName(user.getFullName());
                admin.setGender(user.getGender());
                admin.setPhone(user.getPhone());
                admin.setEmail(user.getEmail());
            }
            new AuditService().logActivity(admin, "Updated user " + userId + ".");
        }
        return saved;
    }

    public String resetPassword(String userId) {
        User admin = SessionManager.requireRole("ADMIN");
        if (admin.getUserID().equals(userId)) {
            throw new IllegalArgumentException("Use Change Password in your profile to change your own password.");
        }
        User user = userRepository.findById(userId);
        if (user == null) {
            throw new IllegalArgumentException("That user no longer exists.");
        }

        StringBuilder temporaryPassword = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            temporaryPassword.append(PASSWORD_CHARS.charAt(random.nextInt(PASSWORD_CHARS.length())));
        }
        user.setPassword(EncryptionService.hash(temporaryPassword.toString()));
        user.setMustChangePassword(true);
        if (!userRepository.updateUser(user)) {
            return null;
        }
        new AuditService().logActivity(admin, "Reset the password of user " + userId + ".");
        new NotificationService().send(userId, "ACCOUNT",
                "An admin reset your password. You will need to set a new one at your next login.");
        return temporaryPassword.toString();
    }

    public boolean deleteUsers(String[] userIds) {
        User admin = SessionManager.requireRole("ADMIN");

        List<User> users = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (String id : userIds) {
            if (id == null) {
                throw new IllegalArgumentException("No user selected for deletion.");
            }
            if (id.equals(admin.getUserID())) {
                throw new IllegalArgumentException("You cannot delete your own account.");
            }
            User user = userRepository.findById(id);
            if (user == null) {
                throw new IllegalArgumentException("User " + id + " was not found.");
            }
            String history = findHistory(id);
            if (history != null) {
                problems.add(id + " (" + user.getFullName() + ") still has " + history + ".");
            }
            users.add(user);
        }
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("No users were deleted, because their history must be kept:\n"
                    + String.join("\n", problems));
        }

        for (User user : users) {
            if (!userRepository.deleteUser(user.getUserID())) {
                return false;
            }
            if (user.getRole().equals("DOCTOR")) {
                rateService.removeRate(user.getUserID());
                departmentService.removeDoctor(user.getUserID());
                new DoctorShiftService().deleteShiftsForDoctor(user.getUserID());
            }
            doctorManagerService.removeAssignmentsOf(user.getUserID());
            new AuditService().logActivity(admin, "Deleted user " + user.getUserID() + " (" + user.getRole() + ").");
        }
        return true;
    }

    private String findHistory(String userId) {
        List<String> found = new ArrayList<>();

        AppointmentRepository appointments = new AppointmentRepository();
        if (!appointments.findByPatientId(userId).isEmpty() || !appointments.findByDoctorId(userId).isEmpty()) {
            found.add("appointments");
        }

        MedicalRecordRepository records = new MedicalRecordRepository();
        if (!records.findByPatientId(userId).isEmpty() || !records.findByDoctorId(userId).isEmpty()) {
            found.add("medical records");
        }

        for (Billing bill : new BillingRepository().getAll()) {
            if (bill.getPatientId().equals(userId) || userId.equals(bill.getDoctorId())) {
                found.add("bills");
                break;
            }
        }

        FeedbackRepository feedback = new FeedbackRepository();
        if (!feedback.findByPatientId(userId).isEmpty() || !feedback.findByDoctorId(userId).isEmpty()) {
            found.add("feedback");
        }

        return found.isEmpty() ? null : String.join(", ", found);
    }
}
