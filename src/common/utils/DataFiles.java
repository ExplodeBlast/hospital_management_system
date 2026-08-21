package common.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import admin.model.AdminStaff;
import admin.model.ConsultationRate;
import admin.model.Department;
import admin.model.Insurance;
import admin.model.Ward;
import appointment.model.Appointment;
import audit.model.Audit;
import auth.service.EncryptionService;
import billing.model.Billing;
import common.constants.FileConstants;
import manager.model.DoctorShift;
import medicalrecord.model.MedicalRecord;
import notification.model.Notification;
import patient.model.Feedback;
import prescription.model.Prescription;
import shared.model.User;
import shared.validation.ColumnValidator;

/**
 * Knows which column layout belongs to which data file, and checks the files
 * against those layouts on startup.
 */
public class DataFiles {

    private DataFiles() {
        throw new AssertionError("no instances");
    }

    // Each model owns its own column layout. This map only records which file
    // that layout belongs to — never a second copy of the columns themselves.
    private static final Map<String, ColumnValidator[]> SCHEMAS = new HashMap<>();

    static {
        SCHEMAS.put(FileConstants.USERS_FILE, User.getColumns());
        SCHEMAS.put(FileConstants.APPOINTMENTS_FILE, Appointment.getColumns());
        SCHEMAS.put(FileConstants.MEDICAL_RECORDS_FILE, MedicalRecord.getColumns());
        SCHEMAS.put(FileConstants.PRESCRIPTIONS_FILE, Prescription.getColumns());
        SCHEMAS.put(FileConstants.DEPARTMENTS_FILE, Department.getColumns());
        SCHEMAS.put(FileConstants.WARDS_FILE, Ward.getColumns());
        SCHEMAS.put(FileConstants.FEEDBACK_FILE, Feedback.getColumns());
        SCHEMAS.put(FileConstants.BILLING_FILE, Billing.getColumns());
        SCHEMAS.put(FileConstants.DOCTOR_SHIFTS_FILE, DoctorShift.getColumns());
        SCHEMAS.put(FileConstants.CONSULTATION_RATES_FILE, ConsultationRate.getColumns());
        SCHEMAS.put(FileConstants.INSURANCE_FILE, Insurance.getColumns());
        SCHEMAS.put(FileConstants.NOTIFICATIONS_FILE, Notification.getColumns());
        SCHEMAS.put(FileConstants.ACTIVITY_LOG_FILE, Audit.getColumns());
    }

    /**
     * Creates any data file that is missing, so the app can start on a fresh copy.
     * @return true if every file now exists; false if one could not be created.
     */
    public static boolean ensureExist() {
        for (int i = 0; i < FileConstants.ALL_DATA_FILES.length; i ++){

            if (!Files.exists(Path.of(FileConstants.ALL_DATA_FILES[i]))){
                try {
                    Files.createFile(Path.of(FileConstants.ALL_DATA_FILES[i]));
                } catch (IOException e){
                    return false;
                }
            }

        }
        return true;
    }

    /**
     * Checks every data file against its model's column layout.
     * @return A report of every wrong column count and invalid value found.
     */
    public static SelfCheckReport selfCheck(){
        SelfCheckReport reports = new SelfCheckReport();
        for (int i = 0; i < FileConstants.ALL_DATA_FILES.length; i ++){
            SelfCheckReport report = selfCheckFileContent(FileConstants.ALL_DATA_FILES[i]);
            for (SelfCheckIssue issue: report.getIssues()){
                reports.add(issue);
            }
        }
        return reports;
    }

    /**
     * Checks one data file against its model's column layout.
     * @param filePath The file to check.
     * @return A report of every wrong column count and invalid value found.
     */
    private static SelfCheckReport selfCheckFileContent(String filePath) {
        SelfCheckReport report = new SelfCheckReport();

        ColumnValidator[] columns = SCHEMAS.get(filePath);
        if (columns == null) return report;

        List<String> lines = FileManager.readLines(filePath);

        for (int lineNumber = 0; lineNumber < lines.size(); lineNumber++){
            String [] line = lines.get(lineNumber).split("\\|");

            if (line.length != columns.length){
                report.add(new SelfCheckIssue(filePath, lineNumber + 1, "expected " + columns.length + " columns, found " + line.length));
                continue;
            }
            for (int columnIndex = 0; columnIndex < columns.length; columnIndex++){
                if (!columns[columnIndex].isValid(line[columnIndex])) {
                    report.add(new SelfCheckIssue(filePath, lineNumber + 1, "column " + columnIndex + " has invalid value: '" + line[columnIndex] + "'"));
                }
            }
        }

        return report;
    }

    /**
     * Create admin user if not exist
     * @return true if admin user exists or created successfully, false if failed to create admin user
     */
    public static boolean ensureAdminUserExists() {
        User user = new AdminStaff("U001", "admin", EncryptionService.hash("admin"), "Admin", "M", "0000000000", "admin@gmail.com", "ADMIN");
        List<String> lines = FileManager.readLines(FileConstants.USERS_FILE);
        for (String line : lines) {
            String[] columns = line.split("\\|");
            if (columns.length > 0 && columns[0].equals(user.getUserID())) {
                return true; // Admin user already exists
            }
        }

        // Admin user does not exist, create it
        String adminUserLine = user.toLine();
        return FileManager.addLine(FileConstants.USERS_FILE, adminUserLine);
    }
}
