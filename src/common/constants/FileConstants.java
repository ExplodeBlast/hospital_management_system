package common.constants;

/**
 * The paths of the data files.
 * Column layouts are not here — each model owns its own, as a COLUMNS array
 * next to the fromLine and toLine that use it.
 */
public class FileConstants {

    private FileConstants() {
        throw new AssertionError("no instances");
    }

    // ========== File Paths ==========

    public static final String USERS_FILE = "data/users.txt";
    public static final String APPOINTMENTS_FILE = "data/appointments.txt";
    public static final String MEDICAL_RECORDS_FILE = "data/medical_records.txt";
    public static final String PRESCRIPTIONS_FILE = "data/prescriptions.txt";
    public static final String DEPARTMENTS_FILE = "data/departments.txt";
    public static final String WARDS_FILE = "data/wards.txt";
    public static final String FACILITIES_FILE = "data/facilities.txt";
    public static final String FEEDBACK_FILE = "data/feedback.txt";
    public static final String BILLING_FILE = "data/billing.txt";
    public static final String DOCTOR_SHIFTS_FILE = "data/doctor_shifts.txt";
    public static final String CONSULTATION_RATES_FILE = "data/consultation_rates.txt";
    public static final String INSURANCE_FILE = "data/insurance.txt";
    public static final String MEDICINES_FILE = "data/medicines.txt";
    public static final String NOTIFICATIONS_FILE = "data/notifications.txt";
    public static final String ACTIVITY_LOG_FILE = "data/activity_log.txt";
    public static final String DOCTOR_MANAGERS_FILE = "data/doctor_managers.txt";
    public static final String ID_COUNTERS_FILE = "data/id_counters.txt";

    public static final String[] ALL_DATA_FILES = {
        USERS_FILE, APPOINTMENTS_FILE, MEDICAL_RECORDS_FILE,
        PRESCRIPTIONS_FILE, DEPARTMENTS_FILE, WARDS_FILE, FACILITIES_FILE,
        FEEDBACK_FILE, BILLING_FILE, DOCTOR_SHIFTS_FILE,
        CONSULTATION_RATES_FILE, INSURANCE_FILE, MEDICINES_FILE,
        NOTIFICATIONS_FILE, ACTIVITY_LOG_FILE, DOCTOR_MANAGERS_FILE,
        ID_COUNTERS_FILE
    };

    public static final String[] SALT_FOR_ENCRYPTION = {"s@lt1", "s@lt2", "s@lt3", "s@lt4", "s@lt5"};
}
