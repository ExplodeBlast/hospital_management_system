package patient.ui;

import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JOptionPane;

import appointment.model.Appointment;
import appointment.service.AppointmentService;
import patient.model.Patient;
import shared.model.User;
import common.utils.FileManager;
import common.constants.FileConstants;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.Box;
import shared.ui.Forms;

/**
 * Panel for booking appointments with doctors.
 */
public class BookAppointmentPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final AppointmentService appointmentService = new AppointmentService();
    
    private JComboBox<String> doctorCombo;
    private JTextField dateField;
    private JTextField timeField;

    public BookAppointmentPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;
        
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel titleLabel = new JLabel("Book an Appointment");
        
        doctorCombo = new JComboBox<>();
        loadDoctors();
        dateField = new JTextField();
        timeField = new JTextField();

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
                Forms.row("Time (HH:MM):", timeField),
                buttons), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
    }

    private void loadDoctors() {
        doctorCombo.removeAllItems();
        for (String line : FileManager.readLines(FileConstants.USERS_FILE)) {
            User user = User.fromLine(line);
            if (user != null && user.getRole().equals("DOCTOR")) {
                doctorCombo.addItem(user.getUserID() + " - " + user.getFullName());
            }
        }
    }

    private void bookAppointment() {
        if (doctorCombo.getSelectedItem() == null || dateField.getText().isEmpty() || timeField.getText().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Extract doctor ID from combo box selection
        String doctorSelection = (String) doctorCombo.getSelectedItem();
        String doctorId = doctorSelection.split(" - ")[0];
        String date = dateField.getText().trim();
        String time = timeField.getText().trim();

        // Validate date and time format
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Use YYYY-MM-DD", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!time.matches("\\d{2}:\\d{2}")) {
            JOptionPane.showMessageDialog(this, "Invalid time format. Use HH:MM", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Try to book appointment
        Appointment appointment = appointmentService.bookAppointment(patient.getUserID(), doctorId, date, time);
        if (appointment != null) {
            JOptionPane.showMessageDialog(this, 
                "Appointment booked successfully!\nAppointment ID: " + appointment.getAppointmentId(),
                "Success", JOptionPane.INFORMATION_MESSAGE);
            // Clear fields
            dateField.setText("");
            timeField.setText("");
        } else {
            JOptionPane.showMessageDialog(this, 
                "Unable to book appointment. The doctor may be unavailable at this time.",
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
