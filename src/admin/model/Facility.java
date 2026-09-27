package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Facility {
    public static final String[] STATUSES = {"AVAILABLE", "IN_USE", "MAINTENANCE"};

    private String facilityId;
    private FacilityType type;
    private String name;
    private String status;

    public Facility(String facilityId, FacilityType type, String name, String status) {
        this.facilityId = facilityId;
        this.type = type;
        this.name = name;
        this.status = status;
    }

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

    public static Facility fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        try {
            return new Facility(f[0], FacilityType.valueOf(f[1]), f[2], f[3]);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public String toLine() {
        return FileManager.joinLine(facilityId, type.name(), name, status);
    }
}
