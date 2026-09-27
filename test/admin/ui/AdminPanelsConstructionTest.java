package admin.ui;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import common.session.SessionManager;
import medicalrecord.model.MedicalManager;
import patient.model.Patient;

class AdminPanelsConstructionTest {

    private final AdminStaff admin = new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN");

    @Test
    void everyAdminScreenBuildsForAnAdminWithoutOpeningAWindow() {
        SessionManager.setCurrentUser(admin);

        List<JPanel> screens = List.of(new UserManagement(admin), new DepartmentManagement(), new WardManagement(),
                new InsuranceManagement(), new MedicineManagement(), new ConsultationRateManagement(), new DoctorDepartmentManagement(),
                new DoctorManagerManagement());

        for (JPanel screen : screens) {
            assertTrue(screen.getComponentCount() > 0, screen.getClass().getSimpleName() + " is empty");
        }
    }

    @Test
    void theManagerDashboardCanStillBuildTheDepartmentScreen() {
        SessionManager.setCurrentUser(new MedicalManager("U003", "mgr", "x", "Manager", "F", "0123456789", "mgr@example.com", "MANAGER"));

        assertTrue(new DepartmentManagement().getComponentCount() > 0);
        assertThrows(SecurityException.class, () -> new UserManagement(admin));
    }

    @Test
    void aPatientCannotOpenAnAdminScreen() {
        SessionManager.setCurrentUser(new Patient("U004", "pat", "x", "Patient", "F", "0123456789", "pat@example.com", "PATIENT"));

        assertThrows(SecurityException.class, () -> new WardManagement());
    }
}
