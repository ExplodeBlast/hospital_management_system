package admin.model;

import shared.validation.ColumnValidator;
import shared.validation.ColumnType;
import common.utils.FileManager;

public class DoctorManagerAssignment {
    private final String doctorId;
    private final String managerId;

    public DoctorManagerAssignment(String doctorId, String managerId) {
        this.doctorId = doctorId;
        this.managerId = managerId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getManagerId() {
        return managerId;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,   // doctorId
        ColumnType.TEXT    // managerId
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static DoctorManagerAssignment fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;
        return new DoctorManagerAssignment(f[0], f[1]);
    }

    public String toLine() {
        return FileManager.joinLine(doctorId, managerId);
    }
}
