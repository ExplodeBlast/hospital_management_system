package common.session;

import shared.model.User;

public class SessionManager {

    private SessionManager() {
        throw new AssertionError("no instances");
    }

    private static User currentUser;

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void logout() {
        currentUser = null;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static User requireRole(String... allowedRoles) {
        if (currentUser == null) {
            throw new SecurityException("You must be logged in to do this.");
        }
        for (String role : allowedRoles) {
            if (role.equals(currentUser.getRole())) {
                return currentUser;
            }
        }
        throw new SecurityException("Your role (" + currentUser.getRole() + ") is not allowed to do this.");
    }

}
