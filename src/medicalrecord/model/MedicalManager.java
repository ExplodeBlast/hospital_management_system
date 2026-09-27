package medicalrecord.model;

import shared.model.User;

public class MedicalManager extends User {

    public MedicalManager(String userID, String username, String password, String fullName, String gender, String phone, String email, String role) {
        super(userID, username, password, fullName, gender, phone, email, role);
    }

    @Override
    public String getDashboardTitle(){
        return "MedicalManager Dashboard";
    }
}
