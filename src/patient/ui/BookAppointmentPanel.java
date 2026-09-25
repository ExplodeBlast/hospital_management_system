package patient.ui;

import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import appointment.model.Appointment;
import appointment.service.AppointmentService;
import manager.model.DoctorShift;
import patient.model.Patient;
import patient.service.PatientService;
import shared.model.User;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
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
    private JTextField dateField;
    private JTextField timeField;
    private JLabel shiftLabel;

    public BookAppointmentPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Book an Appointment");

        doctorCombo = new JComboBox<>();
        dateField = new JTextField();
        timeField = new JTextField();
        shiftLabel = new JLabel(" ");
        loadDoctors();

        doctorCombo.addActionListener(e -> showShifts());
        dateField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { showShifts(); }
            public void removeUpdate(DocumentEvent e) { showShifts(); }
            public void changedUpdate(DocumentEvent e) { showShifts(); }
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
                Forms.row("Date (YYYY-MM-DD):", dateField),
                Forms.row("Doctor's shifts:", shiftLabel),
                Forms.row("Time (HH:MM):", timeField),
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
        showShifts();
    }

    private String selectedDoctorId() {
        String doctorSelection = (String) doctorCombo.getSelectedItem();
        return doctorSelection == null ? null : doctorSelection.split(" - ")[0];
    }

    private void showShifts() {
        String doctorId = selectedDoctorId();
        String date = dateField.getText().trim();
        if (doctorId == null || date.isEmpty()) {
            shiftLabel.setText("Choose a doctor and enter a date to see their shifts.");
            return;
        }

        List<DoctorShift> shifts = appointmentService.getDoctorShifts(doctorId, date);
        if (shifts.isEmpty()) {
            shiftLabel.setText("Not on shift on this date.");
            return;
        }
        StringBuilder text = new StringBuilder();
        for (DoctorShift shift : shifts) {
            if (text.length() > 0) text.append(", ");
            text.append(shift.getStartTime()).append(" - ").append(shift.getEndTime());
        }
        text.append(" (each appointment is ").append(AppointmentService.SLOT_MINUTES).append(" minutes)");
        shiftLabel.setText(text.toString());
    }

    private void bookAppointment() {
        String doctorId = selectedDoctorId();
        String date = dateField.getText().trim();
        String time = timeField.getText().trim();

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
            dateField.setText("");
            timeField.setText("");
        } catch (IllegalArgumentException | SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
