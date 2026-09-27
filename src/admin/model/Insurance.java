package admin.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * An insurance plan and how much it covers, as stored in insurance.txt.
 */
public class Insurance {
    // insuranceId TEXT · name TEXT · coverage NUMBER · medicineIds ANY (semicolon-separated, may be empty)

    private static final String MEDICINE_ID_DELIMITER = ";";

    private String insuranceId;
    private String name;
    private double coverage;
    private List<String> medicineIds;

    /**
     * Creates an insurance plan that covers no medicines.
     * @param insuranceId The plan's unique ID.
     * @param name The plan name.
     * @param coverage How much of the consultation fee the plan covers.
     */
    public Insurance(String insuranceId, String name, double coverage) {
        this(insuranceId, name, coverage, new ArrayList<>());
    }

    /**
     * Creates an insurance plan.
     * @param insuranceId The plan's unique ID.
     * @param name The plan name.
     * @param coverage How much of the consultation fee the plan covers.
     * @param medicineIds The medicines the plan pays for in full; null is treated as none.
     */
    public Insurance(String insuranceId, String name, double coverage, List<String> medicineIds) {
        this.insuranceId = insuranceId;
        this.name = name;
        this.coverage = coverage;
        setMedicineIds(medicineIds);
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

    public List<String> getMedicineIds() {
        return medicineIds;
    }

    public void setMedicineIds(List<String> medicineIds) {
        this.medicineIds = medicineIds == null ? new ArrayList<>() : new ArrayList<>(medicineIds);
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // insuranceId
        ColumnType.TEXT,     // name
        ColumnType.NUMBER,   // coverage
        ColumnType.ANY       // medicineIds
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates an Insurance from a line of text.
     * The expected format is:
     * insuranceId|name|coverage|medicineIds
     * @param line The line of text representing an insurance plan.
     * @return An Insurance, or null if the line does not have exactly 4 fields
     *         or the coverage cannot be parsed.
     */
    public static Insurance fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        List<String> medicineIds = f[3].isEmpty()
            ? new ArrayList<>()
            : new ArrayList<>(Arrays.asList(f[3].split(MEDICINE_ID_DELIMITER)));
        try {
            return new Insurance(f[0], f[1], Double.parseDouble(f[2]), medicineIds);
        } catch (NumberFormatException e) {
            return null; // corrupt number, skip the row rather than crash
        }
    }

    /**
     * Converts the Insurance object into a line of text suitable for saving to a file.
     * The format is:
     * insuranceId|name|coverage|medicineIds
     * @return the line of text representing the insurance
     */
    public String toLine(){
        return FileManager.joinLine(insuranceId, name, String.valueOf(coverage),
                String.join(MEDICINE_ID_DELIMITER, medicineIds));
    }
}
