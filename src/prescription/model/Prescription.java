package prescription.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * One prescribed medicine from a consultation, as stored in prescriptions.txt.
 */
public class Prescription {
    // prescriptionId TEXT · recordId TEXT · medicine TEXT · dosage TEXT · duration TEXT · notes TEXT

    private String prescriptionId;
    private String recordId;
    private String medicine;
    private String dosage;
    private String duration;
    private String notes;

    /**
     * Creates a prescription.
     * @param prescriptionId The prescription's unique ID.
     * @param recordId The medical record this was prescribed at.
     * @param medicine The medicine prescribed.
     * @param dosage How much to take.
     * @param duration How long to take it for.
     * @param notes Any extra instructions.
     */
    public Prescription(String prescriptionId, String recordId, String medicine, String dosage, String duration, String notes) {
        this.prescriptionId = prescriptionId;
        this.recordId = recordId;
        this.medicine = medicine;
        this.dosage = dosage;
        this.duration = duration;
        this.notes = notes;
    }

    // Getters and Setters

    // cannot change the id after prescription is created
    public String getPrescriptionId() {
        return prescriptionId;
    }

    // the visit this prescription was issued at, cannot be reassigned
    public String getRecordId() {
        return recordId;
    }

    public String getMedicine() {
        return medicine;
    }

    public void setMedicine(String medicine) {
        this.medicine = medicine;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,   // prescriptionId
        ColumnType.TEXT,   // recordId
        ColumnType.TEXT,   // medicine
        ColumnType.TEXT,   // dosage
        ColumnType.TEXT,   // duration
        ColumnType.TEXT    // notes
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a Prescription from a line of text.
     * The expected format is:
     * prescriptionId|recordId|medicine|dosage|duration|notes
     * @param line The line of text representing a prescription.
     * @return A Prescription, or null if the line does not have exactly 6 fields.
     */
    public static Prescription fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new Prescription(f[0], f[1], f[2], f[3], f[4], f[5]);
    }

    /**
     * Converts the Prescription object into a line of text suitable for saving to a file.
     * The format is:
     * prescriptionId|recordId|medicine|dosage|duration|notes
     * @return the line of text representing the prescription
     */
    public String toLine() {
        return FileManager.joinLine(prescriptionId, recordId, medicine, dosage, duration, notes);
    }

}
