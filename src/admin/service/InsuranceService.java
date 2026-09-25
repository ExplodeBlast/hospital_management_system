package admin.service;

import java.util.List;

import admin.model.Insurance;
import admin.repository.InsuranceRepository;
import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

public class InsuranceService {

    private final InsuranceRepository insuranceRepository = new InsuranceRepository();

    public List<Insurance> getAllPlans() {
        SessionManager.requireRole("ADMIN");
        return insuranceRepository.findAll();
    }

    public Insurance getPlan(String insuranceId) {
        SessionManager.requireRole("ADMIN");
        return insuranceRepository.findById(insuranceId);
    }

    public Insurance addPlan(String name, String coverageText) {
        User admin = SessionManager.requireRole("ADMIN");
        double coverage = checkDetails(name, coverageText);

        String id = CreateNewID.newID(FileConstants.INSURANCE_FILE, "I");
        Insurance plan = new Insurance(id, name.trim(), coverage);
        if (!insuranceRepository.addInsurance(plan)) {
            return null;
        }
        new AuditService().logActivity(admin, "Added insurance plan " + id + " (" + plan.getName() + ").");
        return plan;
    }

    public boolean updatePlan(String insuranceId, String name, String coverageText) {
        User admin = SessionManager.requireRole("ADMIN");
        Insurance plan = insuranceRepository.findById(insuranceId);
        if (plan == null) {
            throw new IllegalArgumentException("That insurance plan no longer exists.");
        }
        double coverage = checkDetails(name, coverageText);
        if (name.trim().equals(plan.getName()) && coverage == plan.getCoverage()) {
            throw new IllegalArgumentException("No changes were made to the insurance plan.");
        }

        plan.setName(name.trim());
        plan.setCoverage(coverage);
        boolean saved = insuranceRepository.updateInsurance(plan);
        if (saved) {
            new AuditService().logActivity(admin, "Updated insurance plan " + insuranceId + ".");
        }
        return saved;
    }

    public boolean deletePlans(String[] insuranceIds) {
        User admin = SessionManager.requireRole("ADMIN");
        for (String id : insuranceIds) {
            if (insuranceRepository.findById(id) == null) {
                throw new IllegalArgumentException("Insurance plan " + id + " no longer exists.");
            }
        }
        for (String id : insuranceIds) {
            if (!insuranceRepository.deleteInsurance(id)) {
                return false;
            }
            new AuditService().logActivity(admin, "Deleted insurance plan " + id + ".");
        }
        return true;
    }

    private double checkDetails(String name, String coverageText) {
        if (Validator.isEmpty(name) || Validator.isEmpty(coverageText)) {
            throw new IllegalArgumentException("All fields must be filled.");
        }
        if (!Validator.isValidPositiveNumber(coverageText.trim())) {
            throw new IllegalArgumentException("Coverage must be a number of zero or more.");
        }
        return Double.parseDouble(coverageText.trim());
    }
}
