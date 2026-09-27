package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.ConsultationRate;
import common.constants.FileConstants;
import common.utils.FileManager;

public class ConsultationRateRepository {

    private static final String FILE_PATH = FileConstants.CONSULTATION_RATES_FILE;

    public List<ConsultationRate> findAll() {
        List<ConsultationRate> rates = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            ConsultationRate rate = ConsultationRate.fromLine(line);
            if (rate == null) continue;
            rates.add(rate);
        }
        return rates;
    }

    public ConsultationRate findByDoctorId(String doctorId) {
        for (ConsultationRate rate : findAll()) {
            if (rate.getDoctorId().equals(doctorId)) {
                return rate;
            }
        }
        return null;
    }

    public boolean add(ConsultationRate rate) {
        return FileManager.addLine(FILE_PATH, rate.toLine());
    }

    public boolean update(ConsultationRate rate) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            ConsultationRate existing = ConsultationRate.fromLine(line);
            if (existing == null) continue;
            if (existing.getDoctorId().equals(rate.getDoctorId())) {
                return FileManager.editLine(FILE_PATH, line, rate.toLine());
            }
        }
        return false;
    }

    public boolean delete(String doctorId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            ConsultationRate existing = ConsultationRate.fromLine(line);
            if (existing == null) continue;
            if (existing.getDoctorId().equals(doctorId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
