package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * An insurance plan and how much it covers, as stored in insurance.txt.
 */
public class Insurance {
    // insuranceId TEXT · name TEXT · coverage NUMBER

    private String insuranceId;
    private String name;
    private double coverage;

    /**
     * Creates an insurance plan.
     * @param insuranceId The plan's unique ID.
     * @param name The plan name.
     * @param coverage How much of a bill the plan covers.
     */
    public Insurance(String insuranceId, String name, double coverage) {
        this.insuranceId = insuranceId;
        this.name = name;
        this.coverage = coverage;
    }

    // Getters and Setters

    // cannot change the id after insurance is created
    public String getInsuranceId() {
        return insuranceId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getCoverage() {
        return coverage;
    }

    public void setCoverage(double coverage) {
        this.coverage = coverage;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // insuranceId
        ColumnType.TEXT,     // name
        ColumnType.NUMBER    // coverage
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates an Insurance from a line of text.
     * The expected format is:
     * insuranceId|name|coverage
     * @param line The line of text representing an insurance plan.
     * @return An Insurance, or null if the line does not have exactly 3 fields
     *         or the coverage cannot be parsed.
     */
    public static Insurance fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Insurance(f[0], f[1], Double.parseDouble(f[2]));
        } catch (NumberFormatException e) {
            return null; // corrupt number, skip the row rather than crash
        }
    }

    /**
     * Converts the Insurance object into a line of text suitable for saving to a file.
     * The format is:
     * insuranceId|name|coverage
     * @return the line of text representing the insurance
     */
    public String toLine(){
        return FileManager.joinLine(insuranceId, name, String.valueOf(coverage));
    }
}
