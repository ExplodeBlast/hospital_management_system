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
import admin.model.DoctorManagerAssignment;
import admin.model.Insurance;
import admin.model.Medicine;
import admin.model.Facility;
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
import shared.service.CreateNewID;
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
        SCHEMAS.put(FileConstants.FACILITIES_FILE, Facility.getColumns());
        SCHEMAS.put(FileConstants.FEEDBACK_FILE, Feedback.getColumns());
        SCHEMAS.put(FileConstants.BILLING_FILE, Billing.getColumns());
        SCHEMAS.put(FileConstants.DOCTOR_SHIFTS_FILE, DoctorShift.getColumns());
        SCHEMAS.put(FileConstants.CONSULTATION_RATES_FILE, ConsultationRate.getColumns());
        SCHEMAS.put(FileConstants.INSURANCE_FILE, Insurance.getColumns());
        SCHEMAS.put(FileConstants.MEDICINES_FILE, Medicine.getColumns());
        SCHEMAS.put(FileConstants.NOTIFICATIONS_FILE, Notification.getColumns());
        SCHEMAS.put(FileConstants.ACTIVITY_LOG_FILE, Audit.getColumns());
        SCHEMAS.put(FileConstants.DOCTOR_MANAGERS_FILE, DoctorManagerAssignment.getColumns());
        SCHEMAS.put(FileConstants.ID_COUNTERS_FILE, CreateNewID.getColumns());
    }

    /**
     * Creates the data folder and any data file that is missing, so the app can
     * start on a fresh copy.
     * @return true if every file now exists; false if one could not be created.
     */
    public static boolean ensureExist() {
        for (int i = 0; i < FileConstants.ALL_DATA_FILES.length; i ++){

            Path file = Path.of(FileConstants.ALL_DATA_FILES[i]);
            if (!Files.exists(file)){
                try {
                    Files.createDirectories(file.getParent());
                    Files.createFile(file);
                } catch (IOException e){
                    return false;
                }
            }

        }
        return true;
    }

    // departments.txt used to be departmentId|name|description. It gained a
    // fourth doctorIds column, and a row still in the old 3-column format
    // fails every parse, so the department silently vanishes from the UI.
    private static final int DEPARTMENTS_COLUMNS_BEFORE_DOCTOR_IDS = 3;

    private static final int BILLING_COLUMNS_BEFORE_DOCTOR_ID = 5;

    private static final int BILLING_COLUMNS_BEFORE_MEDICINE_COST = 6;

    private static final int BILLING_COLUMNS_BEFORE_APPOINTMENT_ID = 7;

    private static final int USERS_COLUMNS_BEFORE_MUST_CHANGE_PASSWORD = 8;

    private static final int INSURANCE_COLUMNS_BEFORE_MEDICINE_IDS = 3;

    private static final int PRESCRIPTIONS_COLUMNS_BEFORE_MEDICINE_ID = 6;

    /**
     * Brings data files written against an older column layout up to the
     * current one. Safe to run on every start: a file already in the current
     * layout is left untouched.
     * @return true if nothing needed migrating, or every rewrite succeeded.
     */
    public static boolean migrate() {
        boolean departments = addMissingTrailingColumns(FileConstants.DEPARTMENTS_FILE,
                                                        DEPARTMENTS_COLUMNS_BEFORE_DOCTOR_IDS,
                                                        Department.getColumns().length, "");
        // Each billing column starts with a different value, so an old bill
        // is brought forward one layout at a time.
        boolean billing = addMissingTrailingColumns(FileConstants.BILLING_FILE,
                                                    BILLING_COLUMNS_BEFORE_DOCTOR_ID,
                                                    BILLING_COLUMNS_BEFORE_MEDICINE_COST, "")
                && addMissingTrailingColumns(FileConstants.BILLING_FILE,
                                             BILLING_COLUMNS_BEFORE_MEDICINE_COST,
                                             BILLING_COLUMNS_BEFORE_APPOINTMENT_ID, "0.0")
                && addMissingTrailingColumns(FileConstants.BILLING_FILE,
                                             BILLING_COLUMNS_BEFORE_APPOINTMENT_ID,
                                             Billing.getColumns().length, "");
        boolean users = addMissingTrailingColumns(FileConstants.USERS_FILE,
                                                  USERS_COLUMNS_BEFORE_MUST_CHANGE_PASSWORD,
                                                  User.getColumns().length, "false");
        boolean insurance = addMissingTrailingColumns(FileConstants.INSURANCE_FILE,
                                                      INSURANCE_COLUMNS_BEFORE_MEDICINE_IDS,
                                                      Insurance.getColumns().length, "");
        boolean prescriptions = addMissingTrailingColumns(FileConstants.PRESCRIPTIONS_FILE,
                                                          PRESCRIPTIONS_COLUMNS_BEFORE_MEDICINE_ID,
                                                          Prescription.getColumns().length, "");
        return departments && billing && users && insurance && prescriptions;
    }

    /**
     * Appends the trailing columns a file's rows have grown since they were
     * written. Only rows with exactly the old column count are rewritten -
     * a row that is short for any other reason is left for selfCheck to report
     * rather than quietly padded into a valid-looking one.
     * @param filePath The file to migrate.
     * @param oldColumns The column count the rows were written with.
     * @param newColumns The column count the model expects now.
     * @param value The value each new column starts with.
     * @return true if every row that needed rewriting was rewritten.
     */
    private static boolean addMissingTrailingColumns(String filePath, int oldColumns, int newColumns, String value) {
        if (newColumns <= oldColumns) return true;

        boolean allRewritten = true;
        for (String line : FileManager.readLines(filePath)) {
            if (line.split("\\|", -1).length != oldColumns) continue;

            String migrated = line + ("|" + value).repeat(newColumns - oldColumns);
            if (!FileManager.editLine(filePath, line, migrated)) {
                allRewritten = false;
            }
        }
        return allRewritten;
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
            // splitLine is the one place that knows how a row is split and
            // decoded. Going through it means the values checked here are the
            // same ones the model's fromLine will see - a cell holding an
            // escaped '|' is validated as '|', not as the literal "%7C".
            String[] line = FileManager.splitLine(lines.get(lineNumber), columns.length);

            if (line == null){
                int found = lines.get(lineNumber).split("\\|", -1).length;
                report.add(new SelfCheckIssue(filePath, lineNumber + 1, "expected " + columns.length + " columns, found " + found));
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
        boolean defaultTaken = false;
        for (String line : FileManager.readLines(FileConstants.USERS_FILE)) {
            User existing = User.fromLine(line);
            if (existing == null) continue; // a malformed row is not a usable admin
            if (existing.getRole().equals("ADMIN")) {
                return true;
            }
            if (existing.getUsername().equalsIgnoreCase("admin") || existing.getEmail().equalsIgnoreCase("admin@gmail.com")) {
                defaultTaken = true;
            }
        }
        if (defaultTaken) {
            return false;
        }

        String id = CreateNewID.newID(FileConstants.USERS_FILE, "U");
        User admin = new AdminStaff(id, "admin", EncryptionService.hash("admin"), "Admin", "M", "0000000000", "admin@gmail.com", "ADMIN");
        admin.setMustChangePassword(true);
        return FileManager.addLine(FileConstants.USERS_FILE, admin.toLine());
    }
}
