package shared.model;

import shared.validation.ColumnType;
import shared.validation.ColumnValidator;
import admin.model.AdminStaff;
import common.utils.FileManager;
import doctor.model.Doctor;
import medicalrecord.model.MedicalManager;
import patient.model.Patient;

public abstract class User {
    private String userID;
    private String username;
    private String password;
    private String fullName;
    private String gender;
    private String phone;
    private String email;
    private String role;
    private boolean mustChangePassword;

    public static final String[] ROLES = {"DOCTOR", "PATIENT", "ADMIN", "MANAGER"};
    public static final String[] GENDERS = {"M", "F"};

    public User (String userID, String username, String password, String fullName, String gender, String phone, String email, String role){
        this.userID = userID;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.gender = gender;
        this.phone = phone;
        this.email = email;
        this.role = role;
    }

    public String getUserID() {
        return userID;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    private static final ColumnValidator[] COLUMNS = {
        ColumnType.TEXT,                                              // userID
        ColumnType.TEXT,                                              // username
        ColumnType.TEXT,                                              // password
        ColumnType.TEXT,                                              // fullName
        ColumnValidator.oneOf(User.GENDERS),                          // gender
        ColumnType.PHONE,                                             // phone
        ColumnType.EMAIL,                                             // email
        ColumnValidator.oneOf(User.ROLES),                            // role
        ColumnType.BOOLEAN                                            // mustChangePassword
    };

    public static ColumnValidator[] getColumns() {
        return COLUMNS;
    }

    public static User fromLine (String line) {
        String[] f = FileManager.splitLine(line, COLUMNS.length);
        if (f == null) return null;

        User user = create(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]);
        if (user != null) {
            user.setMustChangePassword(Boolean.parseBoolean(f[8]));
        }
        return user;
    }

    public static User create(String userID, String username, String password, String fullName, String gender, String phone, String email, String role) {
        if (role == null) return null;
        switch (role) {
            case "DOCTOR":
                return new Doctor(userID, username, password, fullName, gender, phone, email, role);
            case "PATIENT":
                return new Patient(userID, username, password, fullName, gender, phone, email, role);
            case "ADMIN":
                return new AdminStaff(userID, username, password, fullName, gender, phone, email, role);
            case "MANAGER":
                return new MedicalManager(userID, username, password, fullName, gender, phone, email, role);
            default:
                return null;
        }
    }

    public String toLine () {
        return FileManager.joinLine(userID, username, password, fullName, gender, phone, email, role,
                String.valueOf(mustChangePassword));
    }

    public abstract String getDashboardTitle();
}
