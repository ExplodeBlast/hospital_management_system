package shared.repository;

import java.util.ArrayList;
import java.util.List;

import shared.model.User;

import common.constants.FileConstants;
import common.utils.FileManager;

public class UserRepository {

    private static final String FILE_PATH = FileConstants.USERS_FILE;

    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue;
            users.add(user);
        }
        return users;
    }

    public List<User> findByRole(String role) {
        List<User> users = new ArrayList<>();
        for (User user : findAll()) {
            if (user.getRole().equals(role)) {
                users.add(user);
            }
        }
        return users;
    }

    public User findByUsername(String username) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue;
            if (user.getUsername().equals(username)) {
                return user;
            }
        }
        return null;
    }

    public User findById(String userId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue;
            if (user.getUserID().equals(userId)) {
                return user;
            }
        }
        return null;
    }

    public User findByEmail(String email) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User user = User.fromLine(line);
            if (user == null) continue;
            if (user.getEmail().equals(email)) {
                return user;
            }
        }
        return null;
    }

    public boolean addUser (User user){
        String line = user.toLine();
        return FileManager.addLine(FILE_PATH, line);
    }

    public boolean updateUser(User user) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User existing = User.fromLine(line);
            if (existing == null) continue;
            if (existing.getUserID().equals(user.getUserID())) {
                return FileManager.editLine(FILE_PATH, line, user.toLine());
            }
        }
        return false;
    }

    public boolean deleteUser(String userId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            User existing = User.fromLine(line);
            if (existing == null) continue;
            if (existing.getUserID().equals(userId)) {
                return FileManager.deleteLine(FILE_PATH, line);
            }
        }
        return false;
    }
}
