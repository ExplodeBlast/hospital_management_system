package admin.model;

import shared.model.User;

/**
 * A user with the ADMIN role.
 */
public class AdminStaff extends User{

    /**
     * Creates an admin staff member. See {@link User} for what each field means.
     * @param userID The user's unique ID.
     * @param username The name they log in with.
     * @param password The encrypted password.
     * @param fullName The staff member's full name.
     * @param gender M or F.
     * @param phone The contact number.
     * @param email The email address.
     * @param role Always ADMIN.
     */
    public AdminStaff(String userID, String username, String password, String fullName, String gender, String phone, String email, String role) {
        super(userID, username, password, fullName, gender, phone, email, role);
    }

    @Override
    public String getDashboardTitle(){
        return "AdminStaff Dashboard";
    }
}
