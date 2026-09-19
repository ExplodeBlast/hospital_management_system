package doctor.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;

import appointment.model.Appointment;
import doctor.model.Doctor;
import shared.model.User;

class DoctorPanelsConstructionTest {
    private final User doctor = new Doctor("U001", "doctor", "encrypted",
            "Dr Tan", "M", "0123456789", "doctor@example.com", "DOCTOR");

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
        JTextField vitalSigns = field(consultation, "vitalSigns");

        vitalSigns.setText("Previous patient's vital signs");
        consultation.loadAppointment(new Appointment("A002", "P002", "U001",
                "2026-08-13", "10:00", "BOOKED"));

        assertEquals("P002", field(consultation, "patient").getText());
        assertEquals("2026-08-13", field(consultation, "date").getText());
        assertEquals("", vitalSigns.getText());
        assertFalse(field(consultation, "patient").isEditable());
        assertFalse(field(consultation, "date").isEditable());
    }

    private JTextField field(DoctorConsultationPanel consultation, String name) throws Exception {
        Field field = DoctorConsultationPanel.class.getDeclaredField(name);
        field.setAccessible(true);
        return (JTextField) field.get(consultation);
    }
}
