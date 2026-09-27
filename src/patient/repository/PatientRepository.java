package patient.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import patient.model.Patient;
import shared.model.User;

public class PatientRepository {

    private static final String FILE_PATH = FileConstants.USERS_FILE;

    public Patient findById(String userId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue;
            if (user.getUserID().equals(userId) && user.getRole().equals("PATIENT")) {
                return (Patient) user;
            }
        }
        return null;
    }

    public Patient findByUsername(String username) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue;
            if (user.getUsername().equals(username) && user.getRole().equals("PATIENT")) {
                return (Patient) user;
            }
        }
        return null;
    }

    public List<Patient> getAllPatients() {
        List<Patient> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue;
            if (user.getRole().equals("PATIENT")) {
                result.add((Patient) user);
            }
        }
        return result;
    }
}
