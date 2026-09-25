package doctor.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.LocalDate;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import appointment.model.Appointment;
import common.session.SessionManager;
import doctor.model.Doctor;
import shared.model.User;

class DoctorPanelsConstructionTest {
    private final User doctor = new Doctor("U001", "doctor", "encrypted",
            "Dr Tan", "M", "0123456789", "doctor@example.com", "DOCTOR");

    @BeforeEach
    void login() {
        SessionManager.setCurrentUser(doctor);
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void doctorPanelsBuildWithoutOpeningAWindow() {
        DoctorHomePanel home = new DoctorHomePanel(() -> { }, () -> { }, () -> { });
        DoctorConsultationPanel consultation = new DoctorConsultationPanel(doctor, () -> { });
        DoctorAppointmentsPanel appointments = new DoctorAppointmentsPanel(doctor,
                consultation::loadAppointment);
        DoctorHistoryPanel history = new DoctorHistoryPanel(doctor);

        assertTrue(home.getComponentCount() > 0);
        assertTrue(appointments.getComponentCount() > 0);
        assertTrue(consultation.getComponentCount() > 0);
        assertTrue(history.getComponentCount() > 0);
    }

    @Test
    void loadingANewAppointmentClearsClinicalFieldsAndLocksAppointmentDetails() throws Exception {
        DoctorConsultationPanel consultation = new DoctorConsultationPanel(doctor, () -> { });
        JTextField systolic = field(consultation, "systolic");
        DefaultTableModel medicines = (DefaultTableModel) value(consultation, "medicines");

        systolic.setText("140");
        field(consultation, "xRayRequest").setText("Chest PA");
        medicines.addRow(new Object[]{"Paracetamol", "500 mg", "5 days", ""});
        consultation.loadAppointment(new Appointment("A002", "P002", "U001",
                "2026-08-13", "10:00", "BOOKED"));

        assertEquals("P002", field(consultation, "patient").getText());
        assertEquals(LocalDate.now().toString(), field(consultation, "date").getText());
        assertEquals("", systolic.getText());
        assertEquals("", field(consultation, "xRayRequest").getText());
        assertEquals(0, medicines.getRowCount());
        assertFalse(field(consultation, "patient").isEditable());
        assertFalse(field(consultation, "date").isEditable());
    }

    private JTextField field(DoctorConsultationPanel consultation, String name) throws Exception {
        return (JTextField) value(consultation, name);
    }

    private Object value(DoctorConsultationPanel consultation, String name) throws Exception {
        Field field = DoctorConsultationPanel.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(consultation);
    }
}
