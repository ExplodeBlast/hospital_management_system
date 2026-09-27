package admin.service;

import java.util.List;

import admin.model.Insurance;
import admin.repository.InsuranceRepository;
import admin.repository.MedicineRepository;
import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

public class InsuranceService {

    private final InsuranceRepository insuranceRepository = new InsuranceRepository();
    private final MedicineRepository medicineRepository = new MedicineRepository();

    public List<Insurance> getAllPlans() {
        SessionManager.requireRole("ADMIN");
        return insuranceRepository.findAll();
    }

    public Insurance getPlan(String insuranceId) {
        SessionManager.requireRole("ADMIN");
        return insuranceRepository.findById(insuranceId);
    }

    public Insurance addPlan(String name, String coverageText, List<String> medicineIds) {
        User admin = SessionManager.requireRole("ADMIN");
        double coverage = checkDetails(name, coverageText, medicineIds);

        String id = CreateNewID.newID(FileConstants.INSURANCE_FILE, "I");
        Insurance plan = new Insurance(id, name.trim(), coverage, medicineIds);
        if (!insuranceRepository.addInsurance(plan)) {
            return null;
        }
        new AuditService().logActivity(admin, "Added insurance plan " + id + " (" + plan.getName() + ").");
        return plan;
    }

    public boolean updatePlan(String insuranceId, String name, String coverageText, List<String> medicineIds) {
        User admin = SessionManager.requireRole("ADMIN");
        Insurance plan = insuranceRepository.findById(insuranceId);
        if (plan == null) {
            throw new IllegalArgumentException("That insurance plan no longer exists.");
        }
        double coverage = checkDetails(name, coverageText, medicineIds);
        if (name.trim().equals(plan.getName()) && coverage == plan.getCoverage()
                && medicineIds.equals(plan.getMedicineIds())) {
            throw new IllegalArgumentException("No changes were made to the insurance plan.");
        }

        plan.setName(name.trim());
        plan.setCoverage(coverage);
        plan.setMedicineIds(medicineIds);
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

    private double checkDetails(String name, String coverageText, List<String> medicineIds) {
        if (Validator.isEmpty(name) || Validator.isEmpty(coverageText)) {
            throw new IllegalArgumentException("All fields must be filled.");
        }
        if (!Validator.isValidPositiveNumber(coverageText.trim())) {
            throw new IllegalArgumentException("Coverage must be a number of zero or more.");
        }
        for (String medicineId : medicineIds) {
            if (medicineRepository.findById(medicineId) == null) {
                throw new IllegalArgumentException("Medicine " + medicineId + " no longer exists.");
            }
        }
        return Double.parseDouble(coverageText.trim());
    }
}
