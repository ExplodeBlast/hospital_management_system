package manager.ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Date;
import java.util.List;

import shared.ui.BaseDashboard;
import shared.model.User;

import manager.model.DoctorShift;
import manager.repository.DoctorShiftRepository;
import manager.service.DoctorShiftService;

import billing.repository.BillingRepository;
import billing.service.BillingService;

import report.HospitalReport;
import report.ReportService;

public class ManagerDashboard extends BaseDashboard {

    private final DoctorShiftRepository shiftRepository;
    private final BillingRepository billingRepository;

    private final DoctorShiftService shiftService;
    private final BillingService billingService;
    private final ReportService reportService;

    // Doctor Shifts page components
    private JTable shiftTable;
    private DefaultTableModel shiftTableModel;
    private JTextField doctorIdField;
    private DatePickerField datePickerField;
    private TimePickerField startTimePicker;
    private TimePickerField endTimePicker;
    private String selectedShiftID; // null when no row is selected (add mode)

    public ManagerDashboard(User user) {
        super(user);

        this.shiftRepository = new DoctorShiftRepository();
        this.billingRepository = new BillingRepository();

        this.shiftService = new DoctorShiftService(shiftRepository);
        this.billingService = new BillingService(billingRepository);
        this.reportService = new ReportService(billingRepository, shiftRepository);

        addHomePage("Home", buildHomePage());
        addPage("Doctor Shifts", buildDoctorShiftPage());
        addPage("Revenue", buildRevenuePage());
        addPage("Reports", buildReportsPage());

        showPage("Home");
    }

    // ---------- Shared helper ----------

    private JButton createBackButton() {
        JButton backButton = new JButton("\u2190 Back");
        backButton.addActionListener(e -> showPage("Home"));
        return backButton;
    }

    // ---------- Home page ----------

    private JPanel buildHomePage() {
        JPanel homePage = new JPanel(new BorderLayout());
        homePage.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // Center column holding both the title and the buttons, stacked together
        JPanel centerWrapper = new JPanel(new GridBagLayout());

        JPanel group = new JPanel();
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Manager Menu");
        title.setFont(new Font("Arial", Font.BOLD, 26));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel menuPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        menuPanel.setPreferredSize(new Dimension(220, 130));
        menuPanel.setMaximumSize(new Dimension(220, 130));
        menuPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton shiftsButton = new JButton("Doctor Shifts");
        JButton revenueButton = new JButton("Revenue");
        JButton reportsButton = new JButton("Reports");

        Font buttonFont = new Font("Arial", Font.PLAIN, 14);
        shiftsButton.setFont(buttonFont);
        revenueButton.setFont(buttonFont);
        reportsButton.setFont(buttonFont);

        shiftsButton.addActionListener(e -> showPage("Doctor Shifts"));
        revenueButton.addActionListener(e -> showPage("Revenue"));
        reportsButton.addActionListener(e -> showPage("Reports"));

        menuPanel.add(shiftsButton);
        menuPanel.add(revenueButton);
        menuPanel.add(reportsButton);

        group.add(title);
        group.add(Box.createVerticalStrut(20)); // gap between title and buttons
        group.add(menuPanel);

        centerWrapper.add(group); // GridBagLayout with no constraints centers it both ways
        homePage.add(centerWrapper, BorderLayout.CENTER);

        return homePage;
    }

    // ---------- Doctor Shifts page ----------

    private JPanel buildDoctorShiftPage() {
        JPanel page = new JPanel(new BorderLayout(10, 10));
        page.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        page.add(buildShiftTablePanel(), BorderLayout.CENTER);

        JPanel southWrapper = new JPanel(new BorderLayout());
        southWrapper.add(buildShiftFormPanel(), BorderLayout.CENTER);

        JPanel backRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        backRow.add(createBackButton());
        southWrapper.add(backRow, BorderLayout.SOUTH);

        page.add(southWrapper, BorderLayout.SOUTH);

        refreshShiftTable();
        return page;
    }

    private JPanel buildShiftTablePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Doctor Shift Roster"));

        String[] columns = {"Shift ID", "Doctor ID", "Date", "Start", "End"};
        shiftTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // table is read-only; editing happens through the form below
            }
        };
        shiftTable = new JTable(shiftTableModel);
        shiftTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        shiftTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedRowIntoForm();
            }
        });

        panel.add(new JScrollPane(shiftTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildShiftFormPanel() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Add / Edit Shift"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        doctorIdField = new JTextField(10);
        datePickerField = new DatePickerField();
        startTimePicker = new TimePickerField();
        endTimePicker = new TimePickerField();

        // Row 0: Doctor ID, Date
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Doctor ID:"), gbc);
        gbc.gridx = 1;
        formPanel.add(doctorIdField, gbc);
        gbc.gridx = 2;
        formPanel.add(new JLabel("Date:"), gbc);
        gbc.gridx = 3;
        formPanel.add(datePickerField, gbc);

        // Row 1: Start, End
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Start:"), gbc);
        gbc.gridx = 1;
        formPanel.add(startTimePicker, gbc);
        gbc.gridx = 2;
        formPanel.add(new JLabel("End:"), gbc);
        gbc.gridx = 3;
        formPanel.add(endTimePicker, gbc);

        // Row 2: Buttons
        JButton addButton = new JButton("Add Shift");
        JButton updateButton = new JButton("Update Selected");
        JButton deleteButton = new JButton("Delete Selected");
        JButton clearButton = new JButton("Clear Form");

        addButton.addActionListener(e -> handleAddShift());
        updateButton.addActionListener(e -> handleUpdateShift());
        deleteButton.addActionListener(e -> handleDeleteShift());
        clearButton.addActionListener(e -> clearForm());

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonRow.add(addButton);
        buttonRow.add(updateButton);
        buttonRow.add(deleteButton);
        buttonRow.add(clearButton);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 4;
        formPanel.add(buttonRow, gbc);

        return formPanel;
    }

    // ---------- Table <-> Form wiring ----------

    private void refreshShiftTable() {
        shiftTableModel.setRowCount(0);
        List<DoctorShift> shifts = shiftService.getAllShifts();
        for (DoctorShift shift : shifts) {
            shiftTableModel.addRow(new Object[]{
                    shift.getShiftId(),
                    shift.getDoctorId(),
                    shift.getDay(),
                    shift.getStartTime(),
                    shift.getEndTime()
            });
        }
    }

    private void loadSelectedRowIntoForm() {
        int row = shiftTable.getSelectedRow();
        if (row == -1) {
            return;
        }
        selectedShiftID = (String) shiftTableModel.getValueAt(row, 0);
        doctorIdField.setText((String) shiftTableModel.getValueAt(row, 1));
        datePickerField.setDateFromString((String) shiftTableModel.getValueAt(row, 2));
        startTimePicker.setTimeString((String) shiftTableModel.getValueAt(row, 3));
        endTimePicker.setTimeString((String) shiftTableModel.getValueAt(row, 4));
    }

    private void clearForm() {
        selectedShiftID = null;
        doctorIdField.setText("");
        datePickerField.setDate(new Date());
        startTimePicker.setSelectedIndex(0);
        endTimePicker.setSelectedIndex(0);
        shiftTable.clearSelection();
    }

    // ---------- Button handlers (delegate to the service; never touch the repository directly) ----------

    private void handleAddShift() {
        try {
            shiftService.createShift(
                    doctorIdField.getText().trim(),
                    datePickerField.getDateString(),
                    startTimePicker.getTimeString(),
                    endTimePicker.getTimeString()
            );
            refreshShiftTable();
            clearForm();
            JOptionPane.showMessageDialog(this, "Shift added.");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Shift", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdateShift() {
        if (selectedShiftID == null) {
            JOptionPane.showMessageDialog(this, "Select a shift from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            shiftService.updateShift(
                    selectedShiftID,
                    doctorIdField.getText().trim(),
                    datePickerField.getDateString(),
                    startTimePicker.getTimeString(),
                    endTimePicker.getTimeString()
            );
            refreshShiftTable();
            clearForm();
            JOptionPane.showMessageDialog(this, "Shift updated.");
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Shift", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeleteShift() {
        if (selectedShiftID == null) {
            JOptionPane.showMessageDialog(this, "Select a shift from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete shift " + selectedShiftID + "?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            shiftService.deleteShift(selectedShiftID);
            refreshShiftTable();
            clearForm();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Delete Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------- Revenue page ----------

    private JPanel buildRevenuePage() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Revenue Report");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        panel.add(title, BorderLayout.NORTH);

        JPanel summaryPanel = new JPanel(new GridLayout(4, 1, 10, 10));
        JLabel totalBillsLabel = new JLabel();
        JLabel consultationLabel = new JLabel();
        JLabel insuranceLabel = new JLabel();
        JLabel revenueLabel = new JLabel();

        totalBillsLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        consultationLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        insuranceLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        revenueLabel.setFont(new Font("Arial", Font.BOLD, 20));

        summaryPanel.add(totalBillsLabel);
        summaryPanel.add(consultationLabel);
        summaryPanel.add(insuranceLabel);
        summaryPanel.add(revenueLabel);
        panel.add(summaryPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshButton = new JButton("Refresh");
        bottomPanel.add(refreshButton);
        bottomPanel.add(createBackButton());
        panel.add(bottomPanel, BorderLayout.SOUTH);

        Runnable refreshRevenue = () -> {
            int totalBills = billingService.getTotalBillCount();
            double consultationFees = billingService.getTotalConsultationFees();
            double insurance = billingService.getTotalInsuranceDeduction();
            double revenue = billingService.getTotalRevenue();

            totalBillsLabel.setText("Total Bills: " + totalBills);
            consultationLabel.setText(String.format("Total Consultation Fees: RM %.2f", consultationFees));
            insuranceLabel.setText(String.format("Total Insurance Deduction: RM %.2f", insurance));
            revenueLabel.setText(String.format("Total Revenue: RM %.2f", revenue));
        };

        refreshButton.addActionListener(e -> refreshRevenue.run());
        refreshRevenue.run();

        return panel;
    }

    // ---------- Reports page ----------

    private JPanel buildReportsPage() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Hospital Reports");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        panel.add(title, BorderLayout.NORTH);

        JPanel reportPanel = new JPanel(new GridLayout(0, 1, 8, 8));

        JLabel patientsLabel = new JLabel();
        JLabel doctorsLabel = new JLabel();
        JLabel appointmentsLabel = new JLabel();
        JLabel shiftsLabel = new JLabel();

        JLabel billsLabel = new JLabel();
        JLabel consultationLabel = new JLabel();
        JLabel insuranceLabel = new JLabel();
        JLabel revenueLabel = new JLabel();

        Font normalFont = new Font("Arial", Font.PLAIN, 17);
        Font revenueFont = new Font("Arial", Font.BOLD, 19);

        patientsLabel.setFont(normalFont);
        doctorsLabel.setFont(normalFont);
        appointmentsLabel.setFont(normalFont);
        shiftsLabel.setFont(normalFont);
        billsLabel.setFont(normalFont);
        consultationLabel.setFont(normalFont);
        insuranceLabel.setFont(normalFont);
        revenueLabel.setFont(revenueFont);

        reportPanel.add(createSectionLabel("Hospital Metrics"));
        reportPanel.add(patientsLabel);
        reportPanel.add(doctorsLabel);
        reportPanel.add(appointmentsLabel);
        reportPanel.add(shiftsLabel);

        reportPanel.add(createSectionLabel("Revenue Summary"));
        reportPanel.add(billsLabel);
        reportPanel.add(consultationLabel);
        reportPanel.add(insuranceLabel);
        reportPanel.add(revenueLabel);

        panel.add(reportPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshButton = new JButton("Refresh Report");
        bottomPanel.add(refreshButton);
        bottomPanel.add(createBackButton());
        panel.add(bottomPanel, BorderLayout.SOUTH);

        Runnable refreshReport = () -> {
            HospitalReport report = reportService.generateReport();

            patientsLabel.setText("Total Patients: " + report.getTotalPatients());
            doctorsLabel.setText("Total Doctors: " + report.getTotalDoctors());
            appointmentsLabel.setText("Total Appointments: " + report.getTotalAppointments());
            shiftsLabel.setText("Total Doctor Shifts: " + report.getTotalDoctorShifts());

            billsLabel.setText("Total Bills: " + report.getTotalBills());
            consultationLabel.setText(String.format("Consultation Fees: RM %.2f", report.getTotalConsultationFees()));
            insuranceLabel.setText(String.format("Insurance Deduction: RM %.2f", report.getTotalInsuranceDeduction()));
            revenueLabel.setText(String.format("Total Revenue: RM %.2f", report.getTotalRevenue()));
        };

        refreshButton.addActionListener(e -> refreshReport.run());
        refreshReport.run();

        return panel;
    }

    private JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 19));
        return label;
    }
}