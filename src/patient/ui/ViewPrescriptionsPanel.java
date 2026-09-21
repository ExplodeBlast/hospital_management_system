package patient.ui;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.table.DefaultTableModel;

import patient.model.Patient;
import patient.service.PatientService;
import prescription.model.Prescription;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Read-only view of every prescription a doctor has issued to the patient.
 */
public class ViewPrescriptionsPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final PatientService patientService = new PatientService();
    private DefaultTableModel tableModel;

    public ViewPrescriptionsPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(new JLabel("My Prescriptions"), BorderLayout.NORTH);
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
        tableModel.addColumn("Prescription ID");
        tableModel.addColumn("Medical Record");
        tableModel.addColumn("Medicine");
        tableModel.addColumn("Dosage");
        tableModel.addColumn("Duration");
        tableModel.addColumn("Instructions");

        refreshTable();

        JTable table = new JTable(tableModel);
        table.setEnabled(false); // read-only
        return table;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<Prescription> prescriptions = patientService.getPrescriptions(patient.getUserID());
        for (Prescription prescription : prescriptions) {
            tableModel.addRow(new Object[]{
                prescription.getPrescriptionId(),
                prescription.getRecordId(),
                prescription.getMedicine(),
                prescription.getDosage(),
                prescription.getDuration(),
                prescription.getNotes()
            });
        }
    }
}
