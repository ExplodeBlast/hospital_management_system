package admin.repository;

import java.util.ArrayList;
import java.util.List;

import admin.model.DoctorManagerAssignment;
import common.constants.FileConstants;
import common.utils.FileManager;

public class DoctorManagerRepository {

    private static final String FILE_PATH = FileConstants.DOCTOR_MANAGERS_FILE;

    public List<DoctorManagerAssignment> findAll() {
        List<DoctorManagerAssignment> assignments = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            DoctorManagerAssignment assignment = DoctorManagerAssignment.fromLine(line);
            if (assignment == null) continue;
            assignments.add(assignment);
        }
        return assignments;
    }

    public DoctorManagerAssignment findByDoctorId(String doctorId) {
        for (DoctorManagerAssignment assignment : findAll()) {
            if (assignment.getDoctorId().equals(doctorId)) {
                return assignment;
            }
        }
        return null;
    }

    public boolean add(DoctorManagerAssignment assignment) {
        return FileManager.addLine(FILE_PATH, assignment.toLine());
    }

    public boolean update(DoctorManagerAssignment assignment) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            DoctorManagerAssignment existing = DoctorManagerAssignment.fromLine(line);
            if (existing == null) continue;
            if (existing.getDoctorId().equals(assignment.getDoctorId())) {
                return FileManager.editLine(FILE_PATH, line, assignment.toLine());
            }
        }
        return false;
    }

    public boolean deleteByDoctorId(String doctorId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            DoctorManagerAssignment existing = DoctorManagerAssignment.fromLine(line);
            if (existing == null) continue;
            if (existing.getDoctorId().equals(doctorId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
