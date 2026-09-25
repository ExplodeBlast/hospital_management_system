package patient.ui;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.table.DefaultTableModel;

import medicalrecord.model.MedicalRecord;
import patient.model.Patient;
import patient.service.PatientService;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Read-only view of the patient's past consultations.
 */
public class ViewMedicalHistoryPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final PatientService patientService = new PatientService();
    private DefaultTableModel tableModel;

    public ViewMedicalHistoryPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(new JLabel("My Medical History"), BorderLayout.NORTH);
        add(new JScrollPane(buildTable()), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refreshTable());

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.goHome());

        buttonPanel.add(refreshButton);
        buttonPanel.add(backButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private JTable buildTable() {
        tableModel = new DefaultTableModel();
        tableModel.addColumn("Visit Date");
        tableModel.addColumn("Doctor ID");
        tableModel.addColumn("Vital Signs");
        tableModel.addColumn("Diagnosis");
        tableModel.addColumn("Consultation Notes");
        tableModel.addColumn("Lab Request");
        tableModel.addColumn("Imaging Request");

        refreshTable();

        JTable table = new JTable(tableModel);
        table.setEnabled(false); // read-only
        return table;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<MedicalRecord> history = patientService.getMedicalHistory(patient.getUserID());
        for (MedicalRecord record : history) {
            tableModel.addRow(new Object[]{
                record.getVisitDate(),
                record.getDoctorId(),
                record.getVitalSigns(),
                record.getDiagnosis(),
                record.getConsultNotes(),
                record.getLabRequests(),
                record.getImagingRequests()
            });
        }
    }
}
