package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Ward {
    private String wardId;
    private String name;
    private int capacity;
    private int occupancy;

    public Ward(String wardId, String name, int capacity, int occupancy) {
        this.wardId = wardId;
        this.name = name;
        this.capacity = capacity;
        this.occupancy = occupancy;
    }   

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

    public static Ward fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Ward(f[0], f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toLine() {
        return FileManager.joinLine(wardId, name, String.valueOf(capacity), String.valueOf(occupancy));
    }
}
