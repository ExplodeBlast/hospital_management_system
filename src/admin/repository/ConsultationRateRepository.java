package admin.repository;

import common.constants.FileConstants;
import common.utils.FileManager;

public class ConsultationRateRepository {
    public static final String CONSULTATION_RATES_FILE_PATH = FileConstants.CONSULTATION_RATES_FILE;

    public static void deleteConsultationRate(String doctorId) {
        FileManager.deleteLine(CONSULTATION_RATES_FILE_PATH, doctorId);
    }

    public static void updateConsultationRate(String doctorId, String newConsultationRateData) {
        FileManager.editLine(CONSULTATION_RATES_FILE_PATH, doctorId, newConsultationRateData);
    }

    public static void addConsultationRate(String consultationRateData) {
        FileManager.addLine(CONSULTATION_RATES_FILE_PATH, consultationRateData);
    }

    public static String getConsultationRate(String doctorId) {
        return FileManager.getLine(CONSULTATION_RATES_FILE_PATH, doctorId, 0, 1); // column 0 = doctorId, column 1 = rate
    }
}
