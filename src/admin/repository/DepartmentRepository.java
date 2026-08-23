package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Department;
import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes departments.txt.
 */
public class DepartmentRepository {

    private static final String FILE_PATH = FileConstants.DEPARTMENTS_FILE;

    /**
     * Loads every department in the file.
     * @return A list of all departments; empty if the file has none or only malformed rows.
     */
    public List<Department> findAll() {
        List<Department> departments = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Department department = Department.fromLine(line);
            if (department == null) continue; // skip a malformed row rather than crash
            departments.add(department);
        }
        return departments;
    }

    /**
     * Finds the department with a given ID.
     * @param departmentId The department ID to look for.
     * @return The matching department, or null if there is none.
     */
    public Department findById(String departmentId) {
        for (Department department : findAll()) {
            if (department.getDepartmentId().equals(departmentId)) {
                return department;
            }
        }
        return null;
    }

    /**
     * Adds a department to the file.
     * @param department The department to save.
     * @return true if the department was written.
     */
    public boolean addDepartment(Department department) {
        return FileManager.addLine(FILE_PATH, department.toLine());
    }

    /**
     * Updates a department in the file.
     * @param department The department to update.
     * @return true if the department was updated; false if there is no such department.
     */
    public boolean updateDepartment(Department department) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Department existing = Department.fromLine(line);
            if (existing == null) continue;
            if (existing.getDepartmentId().equals(department.getDepartmentId())) {
                return FileManager.editLine(FILE_PATH, line, department.toLine());
            }
        }
        return false; // no such department
    }

    /**
     * Removes a department from the file.
     * @param departmentId The ID of the department to remove.
     * @return true if the department was removed; false if there is no such department.
     */
    public boolean deleteDepartment(String departmentId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Department existing = Department.fromLine(line);
            if (existing == null) continue;
            if (existing.getDepartmentId().equals(departmentId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false; // no such department
    }
}
