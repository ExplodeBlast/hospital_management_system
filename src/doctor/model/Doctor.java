package doctor.model;

import shared.model.User;

/**
 * A user with the DOCTOR role.
 */
public class Doctor extends User{

    /**
     * Creates a doctor. See {@link User} for what each field means.
     * @param userID The user's unique ID.
     * @param username The name they log in with.
     * @param password The encrypted password.
     * @param fullName The doctor's full name.
     * @param gender M or F.
     * @param phone The contact number.
     * @param email The email address.
     * @param role Always DOCTOR.
     */
    public Doctor(String userID, String username, String password, String fullName, String gender, String phone, String email, String role) {
        super(userID, username, password, fullName, gender, phone, email, role);
    }

    @Override
    public String getDashboardTitle(){
        return "Doctor Dashboard";
    }
}
