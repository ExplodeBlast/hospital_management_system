package common.session;

import shared.model.User;

/**
 * Holds the user who is currently logged in.
 * There is one session for the whole application, so this is all static.
 */
public class SessionManager {

    private SessionManager() {
        throw new AssertionError("no instances");
    }

    private static User currentUser;

    /**
     * Records who has just logged in.
     * @param user The user to make current.
     */
    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    /**
     * Returns the user who is logged in.
     * @return The current user, or null if nobody is logged in.
     */
    public static User getCurrentUser() {
        return currentUser;
    }

    /**
     * Clears the current user.
     */
    public static void logout() {
        currentUser = null;
    }

    /**
     * Checks whether anyone is logged in.
     * @return true if a user is logged in.
     */
    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    /** Returns the logged-in user, or throws SecurityException if their role is not allowed. */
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
