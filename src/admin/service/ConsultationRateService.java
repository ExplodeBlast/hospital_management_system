package admin.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import admin.model.ConsultationRate;
import admin.repository.ConsultationRateRepository;
import audit.service.AuditService;
import common.session.SessionManager;
import notification.service.NotificationService;
import shared.model.User;
import shared.repository.UserRepository;
import shared.validation.Validator;

public class ConsultationRateService {

    private final ConsultationRateRepository rateRepository = new ConsultationRateRepository();
    private final UserRepository userRepository = new UserRepository();

    public List<ConsultationRate> getAllRates() {
        SessionManager.requireRole("ADMIN");
        return rateRepository.findAll();
    }

    public ConsultationRate getRate(String doctorId) {
        SessionManager.requireRole("ADMIN");
        return rateRepository.findByDoctorId(doctorId);
    }

    public List<User> getDoctorsWithoutRate() {
        SessionManager.requireRole("ADMIN");
        Set<String> withRate = new HashSet<>();
        for (ConsultationRate rate : rateRepository.findAll()) {
            withRate.add(rate.getDoctorId());
        }

        List<User> doctors = new ArrayList<>();
        for (User doctor : userRepository.findByRole("DOCTOR")) {
            if (!withRate.contains(doctor.getUserID())) {
                doctors.add(doctor);
            }
        }
        return doctors;
    }

    public boolean addRate(String doctorId, String amountText) {
        User admin = SessionManager.requireRole("ADMIN");
        User doctor = doctorId == null ? null : userRepository.findById(doctorId);
        if (doctor == null || !doctor.getRole().equals("DOCTOR")) {
            throw new IllegalArgumentException("Choose a doctor.");
        }
        if (rateRepository.findByDoctorId(doctorId) != null) {
            throw new IllegalArgumentException(doctorId + " already has a consultation rate.");
        }
        double amount = parseAmount(amountText);

        boolean saved = rateRepository.add(new ConsultationRate(doctorId, amount));
        if (saved) {
            new AuditService().logActivity(admin, "Set consultation rate of " + doctorId + " to " + amount + ".");
            new NotificationService().send(doctorId, "BILLING",
                    "Your consultation rate has been set to RM " + String.format("%.2f", amount) + ".");
        }
        return saved;
    }

    public boolean updateRate(String doctorId, String amountText) {
        User admin = SessionManager.requireRole("ADMIN");
        ConsultationRate rate = rateRepository.findByDoctorId(doctorId);
        if (rate == null) {
            throw new IllegalArgumentException("That doctor no longer has a consultation rate.");
        }
        double amount = parseAmount(amountText);
        if (amount == rate.getAmount()) {
            throw new IllegalArgumentException("No changes were made to the consultation rate.");
        }

        rate.setAmount(amount);
        boolean saved = rateRepository.update(rate);
        if (saved) {
            new AuditService().logActivity(admin, "Changed consultation rate of " + doctorId + " to " + amount + ".");
            new NotificationService().send(doctorId, "BILLING",
                    "Your consultation rate has changed to RM " + String.format("%.2f", amount) + ".");
        }
        return saved;
    }

    public boolean deleteRates(String[] doctorIds) {
        User admin = SessionManager.requireRole("ADMIN");
        for (String doctorId : doctorIds) {
            User doctor = userRepository.findById(doctorId);
            if (doctor != null && doctor.getRole().equals("DOCTOR")) {
                throw new IllegalArgumentException(doctorId + " is still a doctor and must keep a consultation rate. Edit it instead.");
            }
            if (rateRepository.findByDoctorId(doctorId) == null) {
                throw new IllegalArgumentException("Consultation rate for " + doctorId + " was not found.");
            }
        }

        for (String doctorId : doctorIds) {
            if (!rateRepository.delete(doctorId)) {
                return false;
            }
            new AuditService().logActivity(admin, "Deleted consultation rate of " + doctorId + ".");
        }
        return true;
    }

    boolean saveRate(String doctorId, double amount) {
        ConsultationRate existing = rateRepository.findByDoctorId(doctorId);
        if (existing == null) {
            return rateRepository.add(new ConsultationRate(doctorId, amount));
        }
        existing.setAmount(amount);
        return rateRepository.update(existing);
    }

    void removeRate(String doctorId) {
        rateRepository.delete(doctorId);
    }

    double parseAmount(String amountText) {
        if (Validator.isEmpty(amountText)) {
            throw new IllegalArgumentException("Consultation rate must be filled.");
        }
        if (!Validator.isValidPositiveNumber(amountText.trim())) {
            throw new IllegalArgumentException("Consultation rate must be a number of zero or more.");
        }
        return Double.parseDouble(amountText.trim());
    }
}
