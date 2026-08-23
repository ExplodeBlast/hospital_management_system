package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.ConsultationRate;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes consultation_rates.txt.
 */
public class ConsultationRateRepository {

    private static final String FILE_PATH = FileConstants.CONSULTATION_RATES_FILE;

    /**
     * Loads every consultation rate in the file.
     * @return A list of all rates; empty if the file has none or only malformed rows.
     */
    public List<ConsultationRate> findAll() {
        List<ConsultationRate> rates = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            ConsultationRate rate = ConsultationRate.fromLine(line);
            if (rate == null) continue; // skip a malformed row rather than crash
            rates.add(rate);
        }
        return rates;
    }

    /**
     * Finds the consultation rate for a given doctor.
     * @param doctorId The doctor ID to look for.
     * @return The matching rate, or null if there is none.
     */
    public ConsultationRate findByDoctorId(String doctorId) {
        for (ConsultationRate rate : findAll()) {
            if (rate.getDoctorId().equals(doctorId)) {
                return rate;
            }
        }
        return null;
    }

    /**
     * Adds a consultation rate to the file.
     * @param rate The rate to save.
     * @return true if the rate was written.
     */
    public boolean add(ConsultationRate rate) {
        return FileManager.addLine(FILE_PATH, rate.toLine());
    }

    /**
     * Updates a consultation rate in the file.
     * @param rate The rate to update.
     * @return true if the rate was updated; false if there is no such rate.
     */
    public boolean update(ConsultationRate rate) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            ConsultationRate existing = ConsultationRate.fromLine(line);
            if (existing == null) continue;
            if (existing.getDoctorId().equals(rate.getDoctorId())) {
                return FileManager.editLine(FILE_PATH, line, rate.toLine());
            }
        }
        return false; // no such rate
    }

    /**
     * Removes a consultation rate from the file.
     * @param doctorId The ID of the doctor whose rate should be removed.
     * @return true if the rate was removed; false if there is no such rate.
     */
    public boolean delete(String doctorId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            ConsultationRate existing = ConsultationRate.fromLine(line);
            if (existing == null) continue;
            if (existing.getDoctorId().equals(doctorId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false; // no such rate
    }
}
