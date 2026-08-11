package doctor.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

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
}
