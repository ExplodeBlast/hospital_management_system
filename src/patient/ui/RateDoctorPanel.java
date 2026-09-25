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

import patient.model.Feedback;
import patient.model.Patient;
import patient.service.FeedbackService;
import shared.model.User;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.Box;
import shared.ui.Forms;

/**
 * Panel for rating doctors based on completed appointments.
 */
public class RateDoctorPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final FeedbackService feedbackService = new FeedbackService();
    
    private JComboBox<String> doctorCombo;
    private JSpinner ratingSpinner;
    private JTextArea commentArea;

    public RateDoctorPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;
        
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel titleLabel = new JLabel("Rate a Doctor");
        
        // Doctor selection - only show doctors the patient has seen
        doctorCombo = new JComboBox<>();
        loadDoctorsPatientHasSeen();
        ratingSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 5, 1));
        commentArea = new JTextArea(5, 30);
        commentArea.setLineWrap(true);
        commentArea.setWrapStyleWord(true);

        JButton submitButton = new JButton("Submit Feedback");
        submitButton.addActionListener(e -> submitFeedback());
        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.goHome());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(submitButton);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(backButton);

        // NORTH keeps the form at its natural height instead of stretching it to fill the page
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.add(titleLabel, BorderLayout.NORTH);
        top.add(Forms.stack(
                Forms.row("Select Doctor:", doctorCombo),
                Forms.row("Rating (1-5):", ratingSpinner),
                Forms.row("Comments:", new JScrollPane(commentArea)),
                buttons), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                loadDoctorsPatientHasSeen();
            }
        });
    }

    private void loadDoctorsPatientHasSeen() {
        doctorCombo.removeAllItems();
        for (User doctor : feedbackService.getDoctorsToRate(patient.getUserID())) {
            doctorCombo.addItem(doctor.getUserID() + " - " + doctor.getFullName());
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

        Feedback feedback = new Feedback(patient.getUserID(), doctorId, rating, comment);
        boolean success;
        try {
            success = feedbackService.addFeedback(feedback);
        } catch (IllegalArgumentException | SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return;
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
