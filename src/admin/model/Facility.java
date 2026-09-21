package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A consultation room, lab or X-ray room, as stored in facilities.txt.
 */
public class Facility {
    // facilityId TEXT · type TEXT · name TEXT · status TEXT

    /** The statuses a facility can be in. */
    public static final String[] STATUSES = {"AVAILABLE", "IN_USE", "MAINTENANCE"};

    private String facilityId;
    private FacilityType type;
    private String name;
    private String status;

    /**
     * Creates a facility.
     * @param facilityId The facility's unique ID.
     * @param type Whether it is a consultation room, lab or X-ray room.
     * @param name The room or lab name.
     * @param status One of AVAILABLE, IN_USE or MAINTENANCE.
     */
    public Facility(String facilityId, FacilityType type, String name, String status) {
        this.facilityId = facilityId;
        this.type = type;
        this.name = name;
        this.status = status;
    }

    // Getters and Setters

    // ID and type cannot change once set - a lab does not become an X-ray room
    public String getFacilityId() {
        return facilityId;
    }

    public FacilityType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,     // facilityId
        ColumnType.TEXT,     // type
        ColumnType.TEXT,     // name
        ColumnType.TEXT      // status
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a Facility from a line of text.
     * The expected format is:
     * facilityId|type|name|status
     * @param line The line of text representing a facility.
     * @return A Facility, or null if the line does not have exactly 4 fields or
     *         the type is not one we know.
     */
    public static Facility fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Facility(f[0], FacilityType.valueOf(f[1]), f[2], f[3]);
        } catch (IllegalArgumentException e) {
            return null; // unknown type, skip the row rather than crash
        }
    }

    /**
     * Converts the Facility object into a line of text suitable for saving to a file.
     * The format is:
     * facilityId|type|name|status
     * @return the line of text representing the facility
     */
    public String toLine() {
        return FileManager.joinLine(facilityId, type.name(), name, status);
    }
}
