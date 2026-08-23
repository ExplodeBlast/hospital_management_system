package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Insurance;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes insurance.txt.
 */
public class InsuranceRepository {

    private static final String FILE_PATH = FileConstants.INSURANCE_FILE;

    /**
     * Loads every insurance plan in the file.
     * @return A list of all insurance plans; empty if the file has none or only malformed rows.
     */
    public List<Insurance> findAll() {
        List<Insurance> plans = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Insurance plan = Insurance.fromLine(line);
            if (plan == null) continue; // skip a malformed row rather than crash
            plans.add(plan);
        }
        return plans;
    }

    /**
     * Finds the insurance plan with a given ID.
     * @param insuranceId The insurance ID to look for.
     * @return The matching plan, or null if there is none.
     */
    public Insurance findById(String insuranceId) {
        for (Insurance plan : findAll()) {
            if (plan.getInsuranceId().equals(insuranceId)) {
                return plan;
            }
        }
        return null;
    }

    /**
     * Adds an insurance plan to the file.
     * @param insurance The plan to save.
     * @return true if the plan was written.
     */
    public boolean addInsurance(Insurance insurance) {
        return FileManager.addLine(FILE_PATH, insurance.toLine());
    }

    /**
     * Updates an insurance plan in the file.
     * @param insurance The plan to update.
     * @return true if the plan was updated; false if there is no such plan.
     */
    public boolean updateInsurance(Insurance insurance) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Insurance existing = Insurance.fromLine(line);
            if (existing == null) continue;
            if (existing.getInsuranceId().equals(insurance.getInsuranceId())) {
                return FileManager.editLine(FILE_PATH, line, insurance.toLine());
            }
        }
        return false; // no such plan
    }

    /**
     * Removes an insurance plan from the file.
     * @param insuranceId The ID of the plan to remove.
     * @return true if the plan was removed; false if there is no such plan.
     */
    public boolean deleteInsurance(String insuranceId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Insurance existing = Insurance.fromLine(line);
            if (existing == null) continue;
            if (existing.getInsuranceId().equals(insuranceId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false; // no such plan
    }
}
