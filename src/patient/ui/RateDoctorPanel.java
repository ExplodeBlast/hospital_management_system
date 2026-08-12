package patient.ui;

import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import javax.swing.SpinnerNumberModel;

import appointment.service.AppointmentService;
import patient.model.Feedback;
import patient.model.Patient;
import patient.service.FeedbackService;
import shared.model.User;
import common.utils.FileManager;
import common.constants.FileConstants;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Panel for rating doctors based on completed appointments.
 */
public class RateDoctorPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final FeedbackService feedbackService = new FeedbackService();
    private final AppointmentService appointmentService = new AppointmentService();
    
    private JComboBox<String> doctorCombo;
    private JSpinner ratingSpinner;
    private JTextArea commentArea;

    public RateDoctorPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;
        
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel titleLabel = new JLabel("Rate a Doctor");
        add(titleLabel, BorderLayout.NORTH);
        
        JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        
        // Doctor selection - only show doctors the patient has seen
        JLabel doctorLabel = new JLabel("Select Doctor:");
        doctorCombo = new JComboBox<>();
        loadDoctorsPatientHasSeen();
        formPanel.add(doctorLabel);
        formPanel.add(doctorCombo);
        
        // Rating spinner
        JLabel ratingLabel = new JLabel("Rating (1-5):");
        ratingSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 5, 1));
        formPanel.add(ratingLabel);
        formPanel.add(ratingSpinner);
        
        // Comment area
        JLabel commentLabel = new JLabel("Comments:");
        commentArea = new JTextArea(5, 30);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(commentArea);
        formPanel.add(commentLabel);
        formPanel.add(scrollPane);
        
        // Buttons
        JButton submitButton = new JButton("Submit Feedback");
        submitButton.addActionListener(e -> submitFeedback());
        formPanel.add(submitButton);
        
        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.showPage("Home"));
        formPanel.add(backButton);
        
        add(formPanel, BorderLayout.CENTER);
    }

    private void loadDoctorsPatientHasSeen() {
        doctorCombo.removeAllItems();
        
        // Get all doctors the patient has appointments with
        Set<String> doctorIds = new HashSet<>();
        List<String> appointments = FileManager.readLines(FileConstants.APPOINTMENTS_FILE);
        for (String line : appointments) {
            String[] parts = line.split("\\|");
            if (parts.length >= 3 && parts[1].equals(patient.getUserID())) {
                // This appointment belongs to this patient
                doctorIds.add(parts[2]); // doctorId is at index 2
            }
        }
        
        // Load doctor details
        for (String doctorId : doctorIds) {
            for (String line : FileManager.readLines(FileConstants.USERS_FILE)) {
                User user = User.fromLine(line);
                if (user != null && user.getUserID().equals(doctorId) && user.getRole().equals("DOCTOR")) {
                    doctorCombo.addItem(user.getUserID() + " - " + user.getFullName());
                    break;
                }
            }
        }
        
        if (doctorCombo.getItemCount() == 0) {
            doctorCombo.addItem("No doctors available");
        }
    }

    private void submitFeedback() {
        if (doctorCombo.getSelectedItem() == null || doctorCombo.getItemCount() == 0 || 
            doctorCombo.getSelectedItem().equals("No doctors available")) {
            JOptionPane.showMessageDialog(this, "No doctors available to rate.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String doctorSelection = (String) doctorCombo.getSelectedItem();
        String doctorId = doctorSelection.split(" - ")[0];
        int rating = (int) ratingSpinner.getValue();
        String comment = commentArea.getText().trim();

        if (comment.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a comment.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Create or update feedback
        Feedback feedback = new Feedback(patient.getUserID(), doctorId, rating, comment);
        boolean success;
        
        Feedback existing = feedbackService.getFeedback(patient.getUserID(), doctorId);
        if (existing != null) {
            success = feedbackService.updateFeedback(feedback);
        } else {
            success = feedbackService.addFeedback(feedback);
        }

        if (success) {
            JOptionPane.showMessageDialog(this, "Feedback submitted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            commentArea.setText("");
            ratingSpinner.setValue(5);
        } else {
            JOptionPane.showMessageDialog(this, "Failed to submit feedback.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
