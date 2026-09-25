package medicalrecord.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * One consultation's clinical record, as stored in medical_records.txt.
 */
public class MedicalRecord {
    public static final String XRAY_LABEL = "X-Ray: ";
    public static final String IMAGING_LABEL = "Imaging: ";

    private String recordId;
    private String patientId;
    private String doctorId;
    private String visitDate;
    private String vitalSigns;
    private String diagnosis;
    private String consultNotes;
    private String prescription;
    private String labRequests;
    private String imagingRequests;

    /**
     * Creates a medical record.
     * @param recordId The record's unique ID.
     * @param patientId The patient seen.
     * @param doctorId The doctor who saw them.
     * @param visitDate The date of the visit.
     * @param vitalSigns The vital signs taken.
     * @param diagnosis The diagnosis made.
     * @param consultNotes The doctor's notes.
     * @param prescription What was prescribed.
     * @param labRequests Any lab tests ordered.
     * @param imagingRequests Any scans ordered.
     */
    public MedicalRecord(String recordId, String patientId, String doctorId, String visitDate, String vitalSigns, String diagnosis, String consultNotes, String prescription, String labRequests, String imagingRequests) {
        this.recordId = recordId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.visitDate = visitDate;
        this.vitalSigns = vitalSigns;
        this.diagnosis = diagnosis;
        this.consultNotes = consultNotes;
        this.prescription = prescription;
        this.labRequests = labRequests;
        this.imagingRequests = imagingRequests;
    }

    // Getters and Setters

    // cannot be changed after medical record is created
    public String getRecordId() {
        return recordId;
    }

    // cannot be changed after medical record is created
    public String getPatientId() {
        return patientId;
    }

    // cannot be changed after medical record is created
    public String getDoctorId() {
        return doctorId;
    }

    // cannot be changed after medical record is created
    public String getVisitDate() {
        return visitDate;
    }

    public String getVitalSigns() {
        return vitalSigns;
    }

    public void setVitalSigns(String vitalSigns) {
        this.vitalSigns = vitalSigns;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getConsultNotes() {
        return consultNotes;
    }

    public void setConsultNotes(String consultNotes) {
        this.consultNotes = consultNotes;
    }

    public String getPrescription() {
        return prescription;
    }

    public void setPrescription(String prescription) {
        this.prescription = prescription;
    }

    public String getLabRequests() {
        return labRequests;
    }

    public void setLabRequests(String labRequests) {
        this.labRequests = labRequests;
    }

    public String getImagingRequests() {
        return imagingRequests;
    }

    public void setImagingRequests(String imagingRequests) {
        this.imagingRequests = imagingRequests;
    }

    public String getXRayRequest() {
        if (imagingRequests == null || !imagingRequests.startsWith(XRAY_LABEL)) return "";
        int end = imagingRequests.indexOf("; " + IMAGING_LABEL);
        return end < 0 ? imagingRequests.substring(XRAY_LABEL.length())
                : imagingRequests.substring(XRAY_LABEL.length(), end);
    }

    public String getOtherImagingRequest() {
        if (imagingRequests == null) return "";
        if (imagingRequests.startsWith(IMAGING_LABEL)) {
            return imagingRequests.substring(IMAGING_LABEL.length());
        }
        int start = imagingRequests.indexOf("; " + IMAGING_LABEL);
        if (start >= 0) {
            return imagingRequests.substring(start + 2 + IMAGING_LABEL.length());
        }
        // older rows have no label, so they count as imaging
        return imagingRequests.startsWith(XRAY_LABEL) ? "" : imagingRequests;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,   // recordId
        ColumnType.TEXT,   // patientId
        ColumnType.TEXT,   // doctorId
        ColumnType.DATE,   // visitDate
        ColumnType.TEXT,   // vitalSigns
        ColumnType.TEXT,   // diagnosis
        ColumnType.TEXT,   // consultNotes
        ColumnType.ANY,    // prescription
        ColumnType.ANY,    // labRequests
        ColumnType.ANY     // imagingRequests
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a MedicalRecord from a line of text.
     * The expected format is:
     * recordId|patientId|doctorId|visitDate|vitalSigns|diagnosis|consultNotes|prescription|labRequests|imagingRequests
     * @param line The line of text representing a medical record.
     * @return A MedicalRecord, or null if the line does not have exactly 10 fields.
     */
    public static MedicalRecord fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new MedicalRecord(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9]);
    }

    /**
     * Converts the MedicalRecord object into a line of text suitable for saving to a file.
     * The format is:
     * recordId|patientId|doctorId|visitDate|vitalSigns|diagnosis|consultNotes|prescription|labRequests|imagingRequests
     * @return the line of text representing the medical record
     */
    public String toLine() {
        return FileManager.joinLine(recordId, patientId, doctorId, visitDate, vitalSigns, diagnosis, consultNotes, prescription, labRequests, imagingRequests);
    }
}
