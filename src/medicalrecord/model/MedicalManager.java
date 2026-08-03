package medicalrecord.model;

import shared.model.User;

/**
 * A user with the MANAGER role.
 */
public class MedicalManager extends User {

    /**
     * Creates a medical manager. See {@link User} for what each field means.
     * @param userID The user's unique ID.
     * @param username The name they log in with.
     * @param password The encrypted password.
     * @param fullName The manager's full name.
     * @param gender M or F.
     * @param phone The contact number.
     * @param email The email address.
     * @param role Always MANAGER.
     */
    public MedicalManager(String userID, String username, String password, String fullName, String gender, String phone, String email, String role) {
        super(userID, username, password, fullName, gender, phone, email, role);
    }

    @Override
    public String getDashboardTitle(){
        return "MedicalManager Dashboard";
    }
}

