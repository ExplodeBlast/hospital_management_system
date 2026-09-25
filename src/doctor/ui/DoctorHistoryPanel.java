package doctor.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import common.utils.FileOperationException;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.model.Prescription;
import prescription.service.PrescriptionService;
import shared.model.User;

/** Shows the logged-in Doctor's consultation and prescription history. */
public class DoctorHistoryPanel extends JPanel {
    private final User doctor;
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final PrescriptionService prescriptionService = new PrescriptionService();
    private final DefaultTableModel recordsModel = readOnlyModel(new String[]{
            "Record ID", "Patient", "Date", "Vital Signs", "Diagnosis", "Notes", "Lab", "X-Ray", "Imaging",
            "Prescriptions"});
    private final DefaultTableModel prescriptionsModel = readOnlyModel(new String[]{
            "Prescription ID", "Medicine", "Dosage", "Duration", "Instructions"});
    private final JTable recordsTable = new JTable(recordsModel);
    private List<MedicalRecord> records = List.of();

    public DoctorHistoryPanel(User doctor) {
        this.doctor = doctor;
        setLayout(new BorderLayout(8, 8));
        JPanel tables = new JPanel(new GridLayout(2, 1, 8, 8));
        tables.add(labelled("Medical Records", new JScrollPane(recordsTable)));
        tables.add(labelled("Prescriptions for Selected Record", new JScrollPane(new JTable(prescriptionsModel))));
        add(tables, BorderLayout.CENTER);
        JButton refresh = new JButton("Refresh History");
        refresh.addActionListener(e -> refreshHistory());
        add(refresh, BorderLayout.SOUTH);
        recordsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        recordsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadPrescriptions();
        });
        refreshHistory();
    }

    public void refreshHistory() {
        try {
            records = recordService.getRecordsForDoctor(doctor.getUserID());
            recordsModel.setRowCount(0);
            prescriptionsModel.setRowCount(0);
            for (MedicalRecord r : records) {
                recordsModel.addRow(new Object[]{r.getRecordId(), r.getPatientId(), r.getVisitDate(),
                        r.getVitalSigns(), r.getDiagnosis(), r.getConsultNotes(),
                        r.getLabRequests(), r.getXRayRequest(), r.getOtherImagingRequest(),
                        r.getPrescription()});
            }
        } catch (IllegalArgumentException | SecurityException | FileOperationException e) {
            showError(e.getMessage());
        }
    }

    private void loadPrescriptions() {
        prescriptionsModel.setRowCount(0);
        int row = recordsTable.getSelectedRow();
        if (row < 0) return;
        MedicalRecord record = records.get(recordsTable.convertRowIndexToModel(row));
        try {
            for (Prescription p : prescriptionService.getPrescriptionsForRecord(
                    doctor.getUserID(), record.getRecordId())) {
                prescriptionsModel.addRow(new Object[]{p.getPrescriptionId(), p.getMedicine(),
                        p.getDosage(), p.getDuration(), p.getNotes()});
            }
        } catch (IllegalArgumentException | SecurityException | FileOperationException e) {
            showError(e.getMessage());
        }
    }

    private JPanel labelled(String label, JScrollPane content) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel(label), BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Medical History", JOptionPane.ERROR_MESSAGE);
    }
}
