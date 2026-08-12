package patient.repository;

import java.util.ArrayList;
import java.util.List;

import common.constants.FileConstants;
import common.utils.FileManager;
import patient.model.Patient;
import shared.model.User;

/**
 * Reads and writes patients from users.txt (filter by PATIENT role).
 */
public class PatientRepository {

    private static final String FILE_PATH = FileConstants.USERS_FILE;

    /**
     * Finds a patient by their user ID.
     * @param userId The user ID to search for.
     * @return The patient, or null if not found or is not a PATIENT role.
     */
    public Patient findById(String userId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue; // skip malformed row
            if (user.getUserID().equals(userId) && user.getRole().equals("PATIENT")) {
                return (Patient) user;
            }
        }
        return null;
    }

    /**
     * Finds a patient by their username.
     * @param username The username to search for.
     * @return The patient, or null if not found or is not a PATIENT role.
     */
    public Patient findByUsername(String username) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue; // skip malformed row
            if (user.getUsername().equals(username) && user.getRole().equals("PATIENT")) {
                return (Patient) user;
            }
        }
        return null;
    }

    /**
     * Retrieves all patients in the system.
     * @return A list of all patients.
     */
    public List<Patient> getAllPatients() {
        List<Patient> result = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue; // skip malformed row
            if (user.getRole().equals("PATIENT")) {
                result.add((Patient) user);
            }
        }
        return result;
    }
}
