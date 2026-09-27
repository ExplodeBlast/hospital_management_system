package patient.ui;

import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JOptionPane;

import appointment.model.Appointment;
import appointment.service.AppointmentService;
import patient.model.Patient;
import patient.service.PatientService;
import shared.model.User;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import shared.ui.Forms;

/**
 * Panel for booking appointments with doctors.
 */
public class BookAppointmentPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final AppointmentService appointmentService = new AppointmentService();
    private final PatientService patientService = new PatientService();

    private JComboBox<String> doctorCombo;
    private JComboBox<String> dateCombo;
    private JComboBox<String> timeCombo;
    private boolean loadingDates;

    public BookAppointmentPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Book an Appointment");

        doctorCombo = new JComboBox<>();
        dateCombo = new JComboBox<>();
        timeCombo = new JComboBox<>();
        loadDoctors();

        doctorCombo.addActionListener(e -> loadDates());
        dateCombo.addActionListener(e -> {
            if (!loadingDates) loadTimes();
        });

        JButton bookButton = new JButton("Book Appointment");
        bookButton.addActionListener(e -> bookAppointment());
        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.goHome());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(bookButton);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(backButton);

        // NORTH keeps the form at its natural height instead of stretching it to fill the page
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.add(titleLabel, BorderLayout.NORTH);
        top.add(Forms.stack(
                Forms.row("Select Doctor:", doctorCombo),
                Forms.row("Date:", dateCombo),
                Forms.row("Time (" + AppointmentService.SLOT_MINUTES + " minutes):", timeCombo),
                buttons), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                loadDoctors();
            }
        });
    }

    private void loadDoctors() {
        Object selected = doctorCombo.getSelectedItem();
        doctorCombo.removeAllItems();
        for (User doctor : patientService.getAvailableDoctors()) {
            doctorCombo.addItem(doctor.getUserID() + " - " + doctor.getFullName());
        }
        if (selected != null) {
            doctorCombo.setSelectedItem(selected);
        }
        loadDates();
    }

    private String selectedDoctorId() {
        String doctorSelection = (String) doctorCombo.getSelectedItem();
        return doctorSelection == null ? null : doctorSelection.split(" - ")[0];
    }

    private void loadDates() {
        String doctorId = selectedDoctorId();
        List<String> dates = doctorId == null ? new ArrayList<>() : appointmentService.getAvailableDates(doctorId);
        // filling the combo fires its listener once per item, so load the times once at the end
        loadingDates = true;
        dateCombo.removeAllItems();
        for (String date : dates) {
            dateCombo.addItem(date);
        }
        if (dates.isEmpty()) {
            dateCombo.addItem("No available dates");
        }
        dateCombo.setEnabled(!dates.isEmpty());
        loadingDates = false;
        loadTimes();
    }

    private void loadTimes() {
        List<String> times = new ArrayList<>();
        if (dateCombo.isEnabled() && dateCombo.getSelectedItem() != null) {
            times = appointmentService.getAvailableTimes(selectedDoctorId(), (String) dateCombo.getSelectedItem());
        }
        timeCombo.removeAllItems();
        for (String time : times) {
            timeCombo.addItem(time);
        }
        if (times.isEmpty()) {
            timeCombo.addItem("No free times");
        }
        timeCombo.setEnabled(!times.isEmpty());
    }

    private void bookAppointment() {
        String doctorId = selectedDoctorId();
        if (!dateCombo.isEnabled()) {
            JOptionPane.showMessageDialog(this, "This doctor has no upcoming shifts. Please choose another doctor.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!timeCombo.isEnabled()) {
            JOptionPane.showMessageDialog(this, "There are no free times on this date. Please choose another date.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String date = (String) dateCombo.getSelectedItem();
        String time = (String) timeCombo.getSelectedItem();

        try {
            Appointment appointment = appointmentService.bookAppointment(patient.getUserID(), doctorId, date, time);
            if (appointment == null) {
                JOptionPane.showMessageDialog(this, "The appointment could not be saved. Please try again.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this,
                "Appointment booked successfully!\nAppointment ID: " + appointment.getAppointmentId(),
                "Success", JOptionPane.INFORMATION_MESSAGE);
            loadTimes();
        } catch (IllegalArgumentException | SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
