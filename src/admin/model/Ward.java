package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A hospital ward and how full it is, as stored in wards.txt.
 */
public class Ward {
    // wardId TEXT · name TEXT · capacity NUMBER · occupancy NUMBER

    private String wardId;
    private String name;
    private int capacity;
    private int occupancy;

    /**
     * Creates a ward.
     * @param wardId The ward's unique ID.
     * @param name The ward name.
     * @param capacity How many beds the ward has.
     * @param occupancy How many beds are currently taken.
     */
    public Ward(String wardId, String name, int capacity, int occupancy) {
        this.wardId = wardId;
        this.name = name;
        this.capacity = capacity;
        this.occupancy = occupancy;
    }   

    // Getters and Setters

    // Cannot set wardId as it is unique and should not be changed once set
    public String getWardId() {
        return wardId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getOccupancy() {
        return occupancy;
    }

    public void setOccupancy(int occupancy) {
        this.occupancy = occupancy;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // wardId
        ColumnType.TEXT,     // name
        ColumnType.NUMBER,   // capacity
        ColumnType.NUMBER    // occupancy
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a Ward from a line of text.
     * The expected format is:
     * wardId|name|capacity|occupancy
     * @param line The line of text representing a ward.
     * @return A Ward, or null if the line does not have exactly 4 fields or the
     *         numbers cannot be parsed.
     */
    public static Ward fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Ward(f[0], f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]));
        } catch (NumberFormatException e) {
            return null; // corrupt number, skip the row rather than crash
        }
    }

    /**
     * Converts the Ward object into a line of text suitable for saving to a file.
     * The format is:
     * wardId|name|capacity|occupancy
     * @return the line of text representing the ward
     */
    public String toLine() {
        return FileManager.joinLine(wardId, name, String.valueOf(capacity), String.valueOf(occupancy));
    }
}
