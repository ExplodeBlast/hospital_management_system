package shared.repository;

import java.util.ArrayList;
import java.util.List;

import shared.model.User;

import common.constants.FileConstants;
import common.utils.FileManager;

/**
 * Reads and writes users.txt.
 */
public class UserRepository {

    private static final String FILE_PATH = FileConstants.USERS_FILE;

    /**
     * Loads every user in the file.
     * @return A list of all users; empty if the file has none or only malformed rows.
     */
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue; // skip a malformed row rather than crash
            users.add(user);
        }
        return users;
    }

    /**
     * Finds every user with a given role.
     * @param role The role to look for, such as "DOCTOR".
     * @return The matching users; empty if there are none.
     */
    public List<User> findByRole(String role) {
        List<User> users = new ArrayList<>();
        for (User user : findAll()) {
            if (user.getRole().equals(role)) {
                users.add(user);
            }
        }
        return users;
    }

    /**
     * Finds the user with a given username.
     * @param username The username to look for.
     * @return The matching user as their role subclass, or null if there is none.
     */
    public User findByUsername(String username) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue; // skip a malformed row rather than crash
            if (user.getUsername().equals(username)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Finds the user with a given ID.
     * @param userId The user ID to look for.
     * @return The matching user as their role subclass, or null if there is none.
     */
    public User findById(String userId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue; // skip a malformed row rather than crash
            if (user.getUserID().equals(userId)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Finds the user with a given email address.
     * @param email The email to look for.
     * @return The matching user as their role subclass, or null if there is none.
     */
    public User findByEmail(String email) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue; // skip a malformed row rather than crash
            if (user.getEmail().equals(email)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Adds a user to the file.
     * @param user The user to save.
     * @return true if the user was written.
     */
    public boolean addUser (User user){
        String line = user.toLine();
        return FileManager.addLine(FILE_PATH, line);
    }

    /**
     * Updates a user in the file.
     * @param user The user to update.
     * @return true if the user was updated.
     */
    public boolean updateUser(User user) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User existing = User.fromLine(line);
            if (existing == null) continue;
            if (existing.getUserID().equals(user.getUserID())) {
                return FileManager.editLine(FILE_PATH, line, user.toLine());
            }
        }
        return false;   // no such user
    }

    /**
     * Removes a user from the file.
     * @param userId The ID of the user to remove.
     * @return true if the user was removed; false if there is no such user.
     */
    public boolean deleteUser(String userId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User existing = User.fromLine(line);
            if (existing == null) continue; // skip a malformed row rather than crash
            if (existing.getUserID().equals(userId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;   // no such user
    }
}
