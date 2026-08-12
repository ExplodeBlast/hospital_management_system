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
import java.awt.GridLayout;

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
        add(titleLabel, BorderLayout.NORTH);
        
        JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        
        // Doctor selection
        JLabel doctorLabel = new JLabel("Select Doctor:");
        doctorCombo = new JComboBox<>();
        loadDoctors();
        formPanel.add(doctorLabel);
        formPanel.add(doctorCombo);
        
        // Date input
        JLabel dateLabel = new JLabel("Date (YYYY-MM-DD):");
        dateField = new JTextField();
        formPanel.add(dateLabel);
        formPanel.add(dateField);
        
        // Time input
        JLabel timeLabel = new JLabel("Time (HH:MM):");
        timeField = new JTextField();
        formPanel.add(timeLabel);
        formPanel.add(timeField);
        
        // Book button
        JButton bookButton = new JButton("Book Appointment");
        bookButton.addActionListener(e -> bookAppointment());
        formPanel.add(bookButton);
        
        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.showPage("Home"));
        formPanel.add(backButton);
        
        add(formPanel, BorderLayout.CENTER);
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
