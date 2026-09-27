package admin.service;

import java.util.List;

import admin.model.Insurance;
import admin.model.Medicine;
import admin.repository.InsuranceRepository;
import admin.repository.MedicineRepository;
import audit.service.AuditService;
import common.constants.FileConstants;
import common.session.SessionManager;
import prescription.model.Prescription;
import prescription.repository.PrescriptionRepository;
import shared.model.User;
import shared.service.CreateNewID;
import shared.validation.Validator;

public class MedicineService {

    private final MedicineRepository medicineRepository = new MedicineRepository();
    private final InsuranceRepository insuranceRepository = new InsuranceRepository();
    private final PrescriptionRepository prescriptionRepository = new PrescriptionRepository();

    public List<Medicine> getAllMedicines() {
        SessionManager.requireRole("ADMIN", "DOCTOR", "MANAGER");
        return medicineRepository.findAll();
    }

    public Medicine getMedicine(String medicineId) {
        SessionManager.requireRole("ADMIN");
        return medicineRepository.findById(medicineId);
    }

    public Medicine addMedicine(String name, String priceText) {
        User admin = SessionManager.requireRole("ADMIN");
        double price = checkDetails(null, name, priceText);

        String id = CreateNewID.newID(FileConstants.MEDICINES_FILE, "M");
        Medicine medicine = new Medicine(id, name.trim(), price);
        if (!medicineRepository.addMedicine(medicine)) {
            return null;
        }
        new AuditService().logActivity(admin, "Added medicine " + id + " (" + medicine.getName() + ").");
        return medicine;
    }

    public boolean updateMedicine(String medicineId, String name, String priceText) {
        User admin = SessionManager.requireRole("ADMIN");
        Medicine medicine = medicineRepository.findById(medicineId);
        if (medicine == null) {
            throw new IllegalArgumentException("That medicine no longer exists.");
        }
        double price = checkDetails(medicineId, name, priceText);
        if (name.trim().equals(medicine.getName()) && price == medicine.getPrice()) {
            throw new IllegalArgumentException("No changes were made to the medicine.");
        }

        medicine.setName(name.trim());
        medicine.setPrice(price);
        boolean saved = medicineRepository.updateMedicine(medicine);
        if (saved) {
            new AuditService().logActivity(admin, "Updated medicine " + medicineId + ".");
        }
        return saved;
    }

    public boolean deleteMedicines(String[] medicineIds) {
        User admin = SessionManager.requireRole("ADMIN");
        for (String id : medicineIds) {
            if (medicineRepository.findById(id) == null) {
                throw new IllegalArgumentException("Medicine " + id + " no longer exists.");
            }
            for (Insurance plan : insuranceRepository.findAll()) {
                if (plan.getMedicineIds().contains(id)) {
                    throw new IllegalArgumentException("Medicine " + id + " is covered by the insurance plan "
                            + plan.getName() + ". Remove it from the plan first.");
                }
            }
            for (Prescription prescription : prescriptionRepository.findAll()) {
                if (prescription.getMedicineId().equals(id)) {
                    throw new IllegalArgumentException("Medicine " + id + " has already been prescribed, so it cannot be deleted.");
                }
            }
        }
        for (String id : medicineIds) {
            if (!medicineRepository.deleteMedicine(id)) {
                return false;
            }
            new AuditService().logActivity(admin, "Deleted medicine " + id + ".");
        }
        return true;
    }

    private double checkDetails(String medicineId, String name, String priceText) {
        if (Validator.isEmpty(name) || Validator.isEmpty(priceText)) {
            throw new IllegalArgumentException("All fields must be filled.");
        }
        if (!Validator.isValidNumber(priceText.trim()) || Double.parseDouble(priceText.trim()) <= 0) {
            throw new IllegalArgumentException("Price must be a number greater than zero.");
        }
        for (Medicine other : medicineRepository.findAll()) {
            if (other.getMedicineId().equals(medicineId)) continue;
            if (other.getName().trim().equalsIgnoreCase(name.trim())) {
                throw new IllegalArgumentException("A medicine called " + other.getName() + " already exists.");
            }
        }
        return Double.parseDouble(priceText.trim());
    }
}
