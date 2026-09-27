package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.Department;
import common.constants.FileConstants;
import common.utils.FileManager;

public class DepartmentRepository {

    private static final String FILE_PATH = FileConstants.DEPARTMENTS_FILE;

    public List<Department> findAll() {
        List<Department> departments = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            Department department = Department.fromLine(line);
            if (department == null) continue;
            departments.add(department);
        }
        return departments;
    }

    public Department findById(String departmentId) {
        for (Department department : findAll()) {
            if (department.getDepartmentId().equals(departmentId)) {
                return department;
            }
        }
        return null;
    }

    public boolean addDepartment(Department department) {
        return FileManager.addLine(FILE_PATH, department.toLine());
    }

    public boolean updateDepartment(Department department) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Department existing = Department.fromLine(line);
            if (existing == null) continue;
            if (existing.getDepartmentId().equals(department.getDepartmentId())) {
                return FileManager.editLine(FILE_PATH, line, department.toLine());
            }
        }
        return false;
    }

    public boolean deleteDepartment(String departmentId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Department existing = Department.fromLine(line);
            if (existing == null) continue;
            if (existing.getDepartmentId().equals(departmentId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
