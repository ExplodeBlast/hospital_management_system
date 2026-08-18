package auth.ui;

import patient.ui.PatientDashboard;
import doctor.ui.DoctorDashboard;
import admin.ui.AdminDashboard;
import manager.ui.ManagerDashboard;
import shared.model.User;

public class DashboardRouter {

    private DashboardRouter() {
        throw new AssertionError("no instances");
    }

    /**
     * Opens the dashboard matching the user's role.
     * @param user The user who just logged in.
     * @return true if a window was opened; false if the role was unknown.
     */
    public static boolean open(User user) {
        switch (user.getRole()) {
            case "PATIENT": new PatientDashboard(user).setVisible(true); return true;
            case "DOCTOR":  new DoctorDashboard(user).setVisible(true);  return true;
            case "ADMIN":   new AdminDashboard(user).setVisible(true);   return true;
            case "MANAGER": new ManagerDashboard(user).setVisible(true); return true;
            default: return false;
        }
    }
}
