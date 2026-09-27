package patient.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import patient.model.Patient;
import shared.repository.UserRepository;

class PatientPanelsConstructionTest {
    private final Patient ali = new Patient("P001", "ali", "x", "Ali", "M", "0123456789", "ali@h.com", "PATIENT");
    private final AppointmentRepository appointmentFile = new AppointmentRepository();
    private final UserRepository users = new UserRepository();

    @BeforeEach
    void login() throws IOException {
        Path file = Path.of(FileConstants.USERS_FILE);
        Files.createDirectories(file.getParent());
        for (String name : new String[]{FileConstants.USERS_FILE, FileConstants.APPOINTMENTS_FILE,
                FileConstants.DOCTOR_SHIFTS_FILE, FileConstants.FEEDBACK_FILE, FileConstants.BILLING_FILE}) {
            Files.deleteIfExists(Path.of(name));
        }
        users.addUser(ali);
        SessionManager.setCurrentUser(ali);
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void appointmentTableIsReadOnlyAndClosedRowsCannotBeChanged() throws Exception {
        appointmentFile.addAppointment(new Appointment("APT001", "P001", "U001", "2026-08-01", "09:00", "COMPLETED"));
        appointmentFile.addAppointment(new Appointment("APT002", "P001", "U001", "2026-12-01", "09:00", "BOOKED"));
        ViewAppointmentsPanel panel = new ViewAppointmentsPanel(null, ali);
        JTable table = (JTable) value(panel, "appointmentTable");
        JButton cancel = (JButton) value(panel, "cancelButton");
        JButton reschedule = (JButton) value(panel, "rescheduleButton");

        assertFalse(table.isCellEditable(0, 0));

        table.setRowSelectionInterval(0, 0);
        assertFalse(cancel.isEnabled());
        assertFalse(reschedule.isEnabled());

        table.setRowSelectionInterval(1, 1);
        assertTrue(cancel.isEnabled());
        assertTrue(reschedule.isEnabled());

        appointmentFile.addAppointment(new Appointment("APT003", "P001", "U001", "2026-12-02", "09:00", "BOOKED"));
        shown(panel);
        assertEquals(3, table.getRowCount());
    }

    @Test
    void bookingPanelPicksUpNewDoctorsAndOffersTheirFreeSlots() throws Exception {
        BookAppointmentPanel panel = new BookAppointmentPanel(null, ali);
        JComboBox<?> doctors = (JComboBox<?>) value(panel, "doctorCombo");
        JComboBox<?> dates = (JComboBox<?>) value(panel, "dateCombo");
        JComboBox<?> times = (JComboBox<?>) value(panel, "timeCombo");
        assertEquals(0, doctors.getItemCount());
        assertEquals("No available dates", dates.getSelectedItem());
        assertFalse(dates.isEnabled());

        String day = LocalDate.now().plusDays(3).toString();
        users.addUser(new Doctor("U001", "tan", "x", "Dr Tan", "M", "0123456789", "tan@h.com", "DOCTOR"));
        new DoctorShiftRepository().create(new DoctorShift("SH001", "U001", day, "09:00", "17:00"));
        shown(panel);
        assertEquals(1, doctors.getItemCount());

        assertEquals(day, dates.getSelectedItem());
        assertEquals("09:00", times.getItemAt(0));
        assertEquals("16:30", times.getItemAt(times.getItemCount() - 1));
    }

    @Test
    void rateDoctorListsOnlyCompletedVisitsAndRefreshesWhenShown() throws Exception {
        users.addUser(new Doctor("U001", "tan", "x", "Dr Tan", "M", "0123456789", "tan@h.com", "DOCTOR"));
        appointmentFile.addAppointment(new Appointment("APT001", "P001", "U001", "2026-12-01", "09:00", "BOOKED"));
        RateDoctorPanel panel = new RateDoctorPanel(null, ali);
        JComboBox<?> doctors = (JComboBox<?>) value(panel, "doctorCombo");
        assertEquals("No doctors available", doctors.getItemAt(0));

        Appointment visit = appointmentFile.findById("APT001");
        visit.setStatus("COMPLETED");
        appointmentFile.updateAppointment(visit);
        shown(panel);
        assertEquals("U001 - Dr Tan", doctors.getItemAt(0));
    }

    @Test
    void billsPanelShowsOnlyThePatientsBillsWithATotal() throws Exception {
        BillingRepository bills = new BillingRepository();
        bills.add(new Billing("B001", "P001", 100.0, 40.0, 80.0, "U001", 20.0, "APT001"));
        bills.add(new Billing("B002", "P002", 80.0, 0.0, 80.0, "U001", 0.0, "APT002"));
        bills.add(new Billing("B003", "P001", 50.0, 0.0, 50.0, "U001", 0.0, ""));

        ViewBillsPanel panel = new ViewBillsPanel(null);

        assertEquals("Total payable: RM 130.00", ((JLabel) value(panel, "totalLabel")).getText());
        DefaultTableModel model = (DefaultTableModel) value(panel, "tableModel");
        assertEquals(2, model.getRowCount());
        assertEquals("B001", model.getValueAt(0, 0));
        assertEquals("APT001", model.getValueAt(0, 1));
        assertEquals("RM 20.00", model.getValueAt(0, model.findColumn("Medicines")));
    }

    private static void shown(JComponent panel) {
        for (ComponentListener listener : panel.getComponentListeners()) {
            listener.componentShown(new ComponentEvent(panel, ComponentEvent.COMPONENT_SHOWN));
        }
    }

    private static Object value(Object owner, String name) throws Exception {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }
}
