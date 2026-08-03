package admin.model;

import shared.validation.ColumnValidator;
import shared.validation.ColumnType;
import common.utils.FileManager;

/**
 * What one doctor charges for a consultation, as stored in consultation_rates.txt.
 */
public class ConsultationRate {
    private String doctorId;
    private double amount;

    /**
     * Creates a consultation rate.
     * @param doctorId The doctor this rate belongs to.
     * @param amount The fee charged per consultation.
     */
    public ConsultationRate(String doctorId, double amount) {
        this.doctorId = doctorId;
        this.amount = amount;
    }

    // Getters and Setters
    
    // Cannot set doctorId as it is unique and should not be changed once set
    public String getDoctorId() {
        return doctorId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,    // doctorId
        ColumnType.NUMBER   // amount
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a ConsultationRate from a line of text.
     * The expected format is:
     * doctorId|amount
     * @param line The line of text representing a consultation rate.
     * @return A ConsultationRate, or null if the line does not have exactly 2
     *         fields or the amount cannot be parsed.
     */
    public static ConsultationRate fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new ConsultationRate(f[0], Double.parseDouble(f[1]));
        } catch (NumberFormatException e) {
            return null; // corrupt number, skip the row rather than crash
        }
    }

    /**
     * Converts the ConsultationRate object into a line of text suitable for saving to a file.
     * The format is:
     * doctorId|amount
     * @return the line of text representing the consultation rate
     */
    public String toLine() {
        return FileManager.joinLine(doctorId, String.valueOf(amount));
    }
}
