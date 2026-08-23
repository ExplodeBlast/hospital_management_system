package admin.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A hospital department, as stored in departments.txt.
 */
public class Department {
    //departmentId TEXT · name TEXT · description TEXT · doctorIds ANY (semicolon-separated, may be empty)

    private static final String DOCTOR_ID_DELIMITER = ";";

    private String departmentId;
    private String name;
    private String description;
    private List<String> doctorIds;

    /**
     * Creates a department with no doctors assigned yet.
     * @param departmentId The department's unique ID.
     * @param name The department name.
     * @param description What the department does.
     */
    public Department(String departmentId, String name, String description) {
        this(departmentId, name, description, new ArrayList<>());
    }

    /**
     * Creates a department.
     * The doctor IDs are copied, so the caller may pass an immutable list
     * (List.of, Arrays.asList) and later changes to their list do not reach
     * this department.
     * @param departmentId The department's unique ID.
     * @param name The department name.
     * @param description What the department does.
     * @param doctorIds The IDs of the doctors assigned to this department; null is treated as none.
     */
    public Department(String departmentId, String name, String description, List<String> doctorIds) {
        this.departmentId = departmentId;
        this.name = name;
        this.description = description;
        setDoctorIds(doctorIds);
    }

    // Getters and Setters

    // Cannot set departmentId as it is unique and should not be changed once set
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

    /**
     * The doctors assigned to this department. The list is the department's
     * own, and is meant to be added to and removed from directly - it is
     * never the caller's list, and is never null.
     * @return The assigned doctor IDs.
     */
    public List<String> getDoctorIds() {
        return doctorIds;
    }

    /**
     * Replaces the assigned doctors with a copy of the given IDs.
     * @param doctorIds The IDs to assign; null clears the assignment.
     */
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

    /**
     * Creates a Department from a line of text.
     * The expected format is:
     * departmentId|name|description|doctorIds
     * @param line The line of text representing a department.
     * @return A Department, or null if the line does not have exactly 4 fields.
     */
    public static Department fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        List<String> doctorIds = f[3].isEmpty()
            ? new ArrayList<>()
            : new ArrayList<>(Arrays.asList(f[3].split(DOCTOR_ID_DELIMITER)));
        return new Department(f[0], f[1], f[2], doctorIds);
    }

    /**
     * Converts the Department object into a line of text suitable for saving to a file.
     * The format is:
     * departmentId|name|description|doctorIds
     * @return the line of text representing the department
     */
    public String toLine() {
        return FileManager.joinLine(departmentId, name, description, String.join(DOCTOR_ID_DELIMITER, doctorIds));
    }
}
