package patient.ui;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.table.DefaultTableModel;

import billing.model.Billing;
import patient.service.PatientService;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

public class ViewBillsPanel extends JPanel {

    private final PatientService patientService = new PatientService();
    private DefaultTableModel tableModel;
    private JLabel totalLabel;

    public ViewBillsPanel(PatientDashboard dashboard) {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(new JLabel("My Bills"), BorderLayout.NORTH);
        add(new JScrollPane(buildTable()), BorderLayout.CENTER);

        totalLabel = new JLabel();

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refreshTable());

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.goHome());

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonPanel.add(refreshButton);
        buttonPanel.add(backButton);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(totalLabel, BorderLayout.NORTH);
        bottom.add(buttonPanel, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        refreshTable();

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshTable();
            }
        });
    }

    private JTable buildTable() {
        tableModel = new DefaultTableModel();
        tableModel.addColumn("Bill ID");
        tableModel.addColumn("Appointment");
        tableModel.addColumn("Consultation Fee");
        tableModel.addColumn("Medicines");
        tableModel.addColumn("Insurance Deduction");
        tableModel.addColumn("Final Payable");

        JTable table = new JTable(tableModel);
        table.setEnabled(false);
        return table;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        double total = 0;
        List<Billing> bills = patientService.getMyBills();
        for (Billing bill : bills) {
            tableModel.addRow(new Object[]{
                bill.getBillId(),
                bill.getAppointmentId(),
                String.format("RM %.2f", bill.getConsultFee()),
                String.format("RM %.2f", bill.getMedicineCost()),
                String.format("RM %.2f", bill.getInsuranceDeduction()),
                String.format("RM %.2f", bill.getFinalAmount())
            });
            total += bill.getFinalAmount();
        }
        totalLabel.setText(String.format("Total payable: RM %.2f", total));
    }
}
