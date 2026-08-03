package admin.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import common.utils.FileManager;

/**
 * A hospital department, as stored in departments.txt.
 */
public class Department {
    //departmentId TEXT · name TEXT · description TEXT

    private String departmentId;
    private String name;
    private String description;

    /**
     * Creates a department.
     * @param departmentId The department's unique ID.
     * @param name The department name.
     * @param description What the department does.
     */
    public Department(String departmentId, String name, String description) {
        this.departmentId = departmentId;
        this.name = name;
        this.description = description;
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

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,   // departmentId
        ColumnType.TEXT,   // name
        ColumnType.TEXT    // description
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    /**
     * Creates a Department from a line of text.
     * The expected format is:
     * departmentId|name|description
     * @param line The line of text representing a department.
     * @return A Department, or null if the line does not have exactly 3 fields.
     */
    public static Department fromLine(String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        return new Department(f[0], f[1], f[2]);
    }

    /**
     * Converts the Department object into a line of text suitable for saving to a file.
     * The format is:
     * departmentId|name|description
     * @return the line of text representing the department
     */
    public String toLine() {
        return FileManager.joinLine(departmentId, name, description);
    }
}
