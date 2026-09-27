package prescription.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Prescription {
    private String prescriptionId;
    private String recordId;
    private String medicine;
    private String dosage;
    private String duration;
    private String notes;
    private String medicineId;

    public Prescription(String prescriptionId, String recordId, String medicine, String dosage, String duration, String notes,
                        String medicineId) {
        this.prescriptionId = prescriptionId;
        this.recordId = recordId;
        this.medicine = medicine;
        this.dosage = dosage;
        this.duration = duration;
        this.notes = notes;
        this.medicineId = medicineId;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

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

    public String getMedicineId() {
        return medicineId;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,   // prescriptionId
        ColumnType.TEXT,   // recordId
        ColumnType.TEXT,   // medicine
        ColumnType.TEXT,   // dosage
        ColumnType.TEXT,   // duration
        ColumnType.ANY,    // notes
        ColumnType.ANY     // medicineId
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static Prescription fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new Prescription(f[0], f[1], f[2], f[3], f[4], f[5], f[6]);
    }

    public String toLine() {
        return FileManager.joinLine(prescriptionId, recordId, medicine, dosage, duration, notes, medicineId);
    }

}
