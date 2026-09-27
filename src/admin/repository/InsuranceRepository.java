package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Insurance;
import common.constants.FileConstants;
import common.utils.FileManager;

public class InsuranceRepository {

    private static final String FILE_PATH = FileConstants.INSURANCE_FILE;

    public List<Insurance> findAll() {
        List<Insurance> plans = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Insurance plan = Insurance.fromLine(line);
            if (plan == null) continue;
            plans.add(plan);
        }
        return plans;
    }

    public Insurance findById(String insuranceId) {
        for (Insurance plan : findAll()) {
            if (plan.getInsuranceId().equals(insuranceId)) {
                return plan;
            }
        }
        return null;
    }

    public boolean addInsurance(Insurance insurance) {
        return FileManager.addLine(FILE_PATH, insurance.toLine());
    }

    public boolean updateInsurance(Insurance insurance) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Insurance existing = Insurance.fromLine(line);
            if (existing == null) continue;
            if (existing.getInsuranceId().equals(insurance.getInsuranceId())) {
                return FileManager.editLine(FILE_PATH, line, insurance.toLine());
            }
        }
        return false;
    }

    public boolean deleteInsurance(String insuranceId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Insurance existing = Insurance.fromLine(line);
            if (existing == null) continue;
            if (existing.getInsuranceId().equals(insuranceId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
