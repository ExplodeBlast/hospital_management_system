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

import admin.ui.DepartmentManagement;
import billing.repository.BillingRepository;
import billing.service.BillingService;

import report.DepartmentStatistic;
import report.DoctorRating;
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
        addPage("Departments", new DepartmentManagement());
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

        JPanel menuPanel = new JPanel(new GridLayout(4, 1, 10, 10));
        menuPanel.setPreferredSize(new Dimension(220, 175));
        menuPanel.setMaximumSize(new Dimension(220, 175));
        menuPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton departmentsButton = new JButton("Departments");
        JButton shiftsButton = new JButton("Doctor Shifts");
        JButton revenueButton = new JButton("Revenue");
        JButton reportsButton = new JButton("Reports");

        Font buttonFont = new Font("Arial", Font.PLAIN, 14);
        departmentsButton.setFont(buttonFont);
        shiftsButton.setFont(buttonFont);
        revenueButton.setFont(buttonFont);
        reportsButton.setFont(buttonFont);

        departmentsButton.addActionListener(e -> showPage("Departments"));
        shiftsButton.addActionListener(e -> showPage("Doctor Shifts"));
        revenueButton.addActionListener(e -> showPage("Revenue"));
        reportsButton.addActionListener(e -> showPage("Reports"));

        menuPanel.add(departmentsButton);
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

        DefaultTableModel revenueModel = createReportTableModel("Item", "Amount");
        panel.add(new JScrollPane(new JTable(revenueModel)), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshButton = new JButton("Refresh");
        bottomPanel.add(refreshButton);
        bottomPanel.add(createBackButton());
        panel.add(bottomPanel, BorderLayout.SOUTH);

        Runnable refreshRevenue = () -> {
            revenueModel.setRowCount(0);
            revenueModel.addRow(new Object[]{"Total Bills", billingService.getTotalBillCount()});
            revenueModel.addRow(new Object[]{"Total Consultation Fees", money(billingService.getTotalConsultationFees())});
            revenueModel.addRow(new Object[]{"Total Insurance Deduction", money(billingService.getTotalInsuranceDeduction())});
            revenueModel.addRow(new Object[]{"Total Revenue", money(billingService.getTotalRevenue())});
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

        // One table per section, stacked top to bottom
        DefaultTableModel summaryModel = createReportTableModel("Metric", "Value");
        DefaultTableModel ratingsModel = createReportTableModel("Doctor ID", "Doctor", "Ratings", "Average Rating");
        DefaultTableModel departmentModel = createReportTableModel("Department", "Doctors", "Appointments");

        JPanel reportPanel = new JPanel();
        reportPanel.setLayout(new BoxLayout(reportPanel, BoxLayout.Y_AXIS));
        addReportSection(reportPanel, "Hospital Summary", summaryModel);
        addReportSection(reportPanel, "Doctor Ratings", ratingsModel);
        addReportSection(reportPanel, "Department Statistics", departmentModel);
        panel.add(new JScrollPane(reportPanel), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshButton = new JButton("Refresh Report");
        bottomPanel.add(refreshButton);
        bottomPanel.add(createBackButton());
        panel.add(bottomPanel, BorderLayout.SOUTH);

        Runnable refreshReport = () -> {
            HospitalReport report = reportService.generateReport();

            summaryModel.setRowCount(0);
            summaryModel.addRow(new Object[]{"Total Patients", report.getTotalPatients()});
            summaryModel.addRow(new Object[]{"Total Doctors", report.getTotalDoctors()});
            summaryModel.addRow(new Object[]{"Total Appointments", report.getTotalAppointments()});
            summaryModel.addRow(new Object[]{"Total Doctor Shifts", report.getTotalDoctorShifts()});
            summaryModel.addRow(new Object[]{"Average Doctor Rating", String.format("%.1f / 5", report.getAverageDoctorRating())});
            summaryModel.addRow(new Object[]{"Total Bills", report.getTotalBills()});
            summaryModel.addRow(new Object[]{"Consultation Fees", money(report.getTotalConsultationFees())});
            summaryModel.addRow(new Object[]{"Insurance Deduction", money(report.getTotalInsuranceDeduction())});
            summaryModel.addRow(new Object[]{"Total Revenue", money(report.getTotalRevenue())});

            ratingsModel.setRowCount(0);
            for (DoctorRating rating : reportService.getDoctorRatings()) {
                ratingsModel.addRow(new Object[]{rating.getDoctorId(), rating.getDoctorName(),
                        rating.getRatingCount(), String.format("%.1f", rating.getAverageRating())});
            }

            departmentModel.setRowCount(0);
            for (DepartmentStatistic statistic : reportService.getDepartmentStatistics()) {
                departmentModel.addRow(new Object[]{statistic.getDepartmentName(),
                        statistic.getDoctorCount(), statistic.getAppointmentCount()});
            }
        };

        refreshButton.addActionListener(e -> refreshReport.run());
        refreshReport.run();

        return panel;
    }

    /** A read-only table model with the given column headings. */
    private DefaultTableModel createReportTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Adds a heading and a table for one section of the report. */
    private void addReportSection(JPanel reportPanel, String heading, DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setPreferredScrollableViewportSize(new Dimension(600, 160));

        reportPanel.add(createSectionLabel(heading));
        reportPanel.add(Box.createVerticalStrut(5));
        reportPanel.add(new JScrollPane(table));
        reportPanel.add(Box.createVerticalStrut(15));
    }

    private String money(double amount) {
        return String.format("RM %.2f", amount);
    }

    private JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 19));
        return label;
    }
}