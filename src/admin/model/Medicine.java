package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A medicine doctors can prescribe and its price, as stored in medicines.txt.
 */
public class Medicine {
    // medicineId TEXT · name TEXT · price NUMBER

    private String medicineId;
    private String name;
    private double price;

    /**
     * Creates a medicine.
     * @param medicineId The medicine's unique ID.
     * @param name The medicine name, including its strength.
     * @param price How much one prescription of it costs.
     */
    public Medicine(String medicineId, String name, double price) {
        this.medicineId = medicineId;
        this.name = name;
        this.price = price;
    }

    // Getters and Setters

    // cannot change the id after medicine is created
    public String getMedicineId() {
        return medicineId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // medicineId
        ColumnType.TEXT,     // name
        ColumnType.NUMBER    // price
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a Medicine from a line of text.
     * The expected format is:
     * medicineId|name|price
     * @param line The line of text representing a medicine.
     * @return A Medicine, or null if the line does not have exactly 3 fields
     *         or the price cannot be parsed.
     */
    public static Medicine fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Medicine(f[0], f[1], Double.parseDouble(f[2]));
        } catch (NumberFormatException e) {
            return null; // corrupt number, skip the row rather than crash
        }
    }

    /**
     * Converts the Medicine object into a line of text suitable for saving to a file.
     * The format is:
     * medicineId|name|price
     * @return the line of text representing the medicine
     */
    public String toLine() {
        return FileManager.joinLine(medicineId, name, String.valueOf(price));
    }
}
