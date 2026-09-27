package admin.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

public class Department {
    private static final String DOCTOR_ID_DELIMITER = ";";

    private String departmentId;
    private String name;
    private String description;
    private List<String> doctorIds;

    public Department(String departmentId, String name, String description) {
        this(departmentId, name, description, new ArrayList<>());
    }

    public Department(String departmentId, String name, String description, List<String> doctorIds) {
        this.departmentId = departmentId;
        this.name = name;
        this.description = description;
        setDoctorIds(doctorIds);
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getDoctorIds() {
        return doctorIds;
    }

    public void setDoctorIds(List<String> doctorIds) {
        this.doctorIds = doctorIds == null ? new ArrayList<>() : new ArrayList<>(doctorIds);
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,   // departmentId
        ColumnType.TEXT,   // name
        ColumnType.TEXT,   // description
        ColumnType.ANY     // doctorIds
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static Department fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        List<String> doctorIds = f[3].isEmpty()
            ? new ArrayList<>()
            : new ArrayList<>(Arrays.asList(f[3].split(DOCTOR_ID_DELIMITER)));
        return new Department(f[0], f[1], f[2], doctorIds);
    }

    public String toLine() {
        return FileManager.joinLine(departmentId, name, description, String.join(DOCTOR_ID_DELIMITER, doctorIds));
    }
}
