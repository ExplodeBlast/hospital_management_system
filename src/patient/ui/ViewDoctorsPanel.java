package patient.ui;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.BorderFactory;
import javax.swing.JLabel;

import patient.model.Patient;
import patient.service.FeedbackService;
import shared.model.User;
import common.utils.FileManager;
import common.constants.FileConstants;

import java.awt.BorderLayout;

/**
 * Panel for viewing available doctors and their ratings.
 */
public class ViewDoctorsPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final FeedbackService feedbackService = new FeedbackService();

    public ViewDoctorsPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;
        
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("Available Doctors");
        add(titleLabel, BorderLayout.NORTH);
        
        JTable doctorTable = buildDoctorTable();
        JScrollPane scrollPane = new JScrollPane(doctorTable);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JTable buildDoctorTable() {
        DefaultTableModel model = new DefaultTableModel();
        model.addColumn("Doctor ID");
        model.addColumn("Name");
        model.addColumn("Email");
        model.addColumn("Phone");
        model.addColumn("Average Rating");
        model.addColumn("Feedback Count");
        
        // Read all doctors from users.txt
        for (String line : FileManager.readLines(FileConstants.USERS_FILE)) {
            User user = User.fromLine(line);
            if (user != null && user.getRole().equals("DOCTOR")) {
                double avgRating = feedbackService.getAverageRating(user.getUserID());
                int feedbackCount = feedbackService.countDoctorFeedback(user.getUserID());
                String rating = feedbackCount > 0 ? String.format("%.2f", avgRating) : "No ratings";
                
                model.addRow(new Object[]{
                    user.getUserID(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPhone(),
                    rating,
                    feedbackCount
                });
            }
        }
        
        JTable table = new JTable(model);
        table.setEnabled(false);
        return table;
    }
}
