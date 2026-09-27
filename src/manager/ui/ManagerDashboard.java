package manager.ui;

import admin.ui.DepartmentManagement;
import billing.model.Billing;
import billing.service.BillingService;
import java.awt.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import manager.model.DoctorShift;
import manager.service.DoctorShiftService;
import report.DepartmentStatistic;
import report.DoctorRating;
import report.HospitalReport;
import report.ReportService;
import shared.model.User;
import shared.ui.BaseDashboard;

public class ManagerDashboard extends BaseDashboard {

    private final DoctorShiftService shiftService = new DoctorShiftService();
    private final BillingService billingService = new BillingService();
    private final ReportService reportService = new ReportService();

    // Controls used on the doctor shifts page.
    private JTable shiftTable;
    private DefaultTableModel shiftTableModel;
    private JLabel shiftMessageLabel;
    private JComboBox<String> doctorCombo;
    private List<User> myDoctors = new ArrayList<>();
    private List<DoctorShift> shownShifts = new ArrayList<>();
    private DatePickerField datePickerField;
    private TimePickerField startTimePicker;
    private TimePickerField endTimePicker;
    private JButton updateButton;
    private String selectedShiftID; // null when no row is selected (add mode)

    public ManagerDashboard(User user) {
        super(user);

        addHomePage("Home", buildHomePage());
        addPage("Departments", buildDepartmentsPage());
        addPage("Doctor Shifts", buildDoctorShiftPage());
        addPage("Revenue", buildRevenuePage());
        addPage("Reports", buildReportsPage());

        showPage("Home");
    }

    // Small helpers shared by the different pages.

    private JButton createBackButton() {
        JButton backButton = new JButton("\u2190 Back");
        backButton.addActionListener(e -> showPage("Home"));
        return backButton;
    }

    private JLabel createMessageLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(new Color(180, 0, 0));
        return label;
    }

    private void showError(String title, RuntimeException ex) {
        String message = ex.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = "Something went wrong. Please try again.";
        }
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private JPanel buildDepartmentsPage() {
        try {
            return new DepartmentManagement();
        } catch (RuntimeException ex) {
            JPanel page = new JPanel(new BorderLayout());
            JLabel message = createMessageLabel();
            message.setText("Could not load departments: " + ex.getMessage());
            page.add(message, BorderLayout.NORTH);
            return page;
        }
    }

    // Home page with links to the manager sections.

    private JPanel buildHomePage() {
        JPanel homePage = new JPanel(new BorderLayout());
        homePage.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // Keep the title and buttons together in the middle.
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
        group.add(Box.createVerticalStrut(20)); // space between title and buttons
        group.add(menuPanel);

        centerWrapper.add(group); // GridBagLayout centers the group.
        homePage.add(centerWrapper, BorderLayout.CENTER);

        return homePage;
    }

    // Doctor shifts page.

    private JPanel buildDoctorShiftPage() {
        JPanel page = new JPanel(new BorderLayout(10, 10));
        page.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        shiftMessageLabel = createMessageLabel();
        page.add(shiftMessageLabel, BorderLayout.NORTH);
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

        String[] columns = {"Shift ID", "Doctor", "Date", "Start", "End"};
        shiftTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // changes are made using the form below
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

        doctorCombo = new JComboBox<>();
        datePickerField = new DatePickerField();
        startTimePicker = new TimePickerField();
        endTimePicker = new TimePickerField();

        // First row: doctor and date.
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Doctor:"), gbc);
        gbc.gridx = 1;
        formPanel.add(doctorCombo, gbc);
        gbc.gridx = 2;
        formPanel.add(new JLabel("Date:"), gbc);
        gbc.gridx = 3;
        formPanel.add(datePickerField, gbc);

        // Second row: start and end times.
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Start:"), gbc);
        gbc.gridx = 1;
        formPanel.add(startTimePicker, gbc);
        gbc.gridx = 2;
        formPanel.add(new JLabel("End:"), gbc);
        gbc.gridx = 3;
        formPanel.add(endTimePicker, gbc);

        // Last row: form buttons.
        JButton addButton = new JButton("Add Shift");
        updateButton = new JButton("Update Selected");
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

    // Keep the table and form values in sync.

    private void refreshShiftTable() {
        shiftTableModel.setRowCount(0);
        doctorCombo.removeAllItems();
        try {
            myDoctors = shiftService.getDoctorsForManager();
            shownShifts = shiftService.getAllShifts();
        } catch (RuntimeException ex) {
            myDoctors = new ArrayList<>();
            shownShifts = new ArrayList<>();
            shiftMessageLabel.setText("Could not load shifts: " + ex.getMessage());
            return;
        }

        for (User doctor : myDoctors) {
            doctorCombo.addItem(doctorLabel(doctor.getUserID()));
        }
        for (DoctorShift shift : shownShifts) {
            shiftTableModel.addRow(new Object[]{
                    shift.getShiftId(),
                    doctorLabel(shift.getDoctorId()),
                    shift.getDay(),
                    shift.getStartTime(),
                    shift.getEndTime()
            });
        }

        if (myDoctors.isEmpty()) {
            shiftMessageLabel.setText("You have no doctors assigned to you yet. Ask an Admin to assign doctors before adding shifts.");
        } else {
            shiftMessageLabel.setText(" ");
        }
    }

    private String doctorLabel(String doctorId) {
        for (User doctor : myDoctors) {
            if (doctor.getUserID().equals(doctorId)) {
                return doctor.getFullName() + " (" + doctorId + ")";
            }
        }
        return doctorId;
    }

    private String selectedDoctorId() {
        int index = doctorCombo.getSelectedIndex();
        return index < 0 ? null : myDoctors.get(index).getUserID();
    }

    private void loadSelectedRowIntoForm() {
        int row = shiftTable.getSelectedRow();
        if (row == -1) {
            return;
        }
        DoctorShift shift = shownShifts.get(row);
        selectedShiftID = shift.getShiftId();
        int doctorIndex = -1;
        for (int i = 0; i < myDoctors.size(); i++) {
            if (myDoctors.get(i).getUserID().equals(shift.getDoctorId())) {
                doctorIndex = i;
            }
        }
        doctorCombo.setSelectedIndex(doctorIndex);
        updateButton.setEnabled(doctorIndex >= 0);
        datePickerField.setDateFromString(shift.getDay());
        startTimePicker.setTimeString(shift.getStartTime());
        endTimePicker.setTimeString(shift.getEndTime());
        if (doctorIndex < 0) {
            JOptionPane.showMessageDialog(this, "Doctor " + shift.getDoctorId()
                    + " is not in your doctor list, so this shift cannot be updated. You can still delete it.",
                    "Doctor Not Available", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void clearForm() {
        selectedShiftID = null;
        updateButton.setEnabled(true);
        if (doctorCombo.getItemCount() > 0) {
            doctorCombo.setSelectedIndex(0);
        }
        datePickerField.setDate(new Date());
        startTimePicker.setSelectedIndex(0);
        endTimePicker.setSelectedIndex(0);
        shiftTable.clearSelection();
    }

    // Button actions call the service to do the actual work.

    private void handleAddShift() {
        try {
            shiftService.createShift(
                    selectedDoctorId(),
                    datePickerField.getDateString(),
                    startTimePicker.getTimeString(),
                    endTimePicker.getTimeString()
            );
            refreshShiftTable();
            clearForm();
            JOptionPane.showMessageDialog(this, "Shift added.");
        } catch (RuntimeException ex) {
            showError("Invalid Shift", ex);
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
                    selectedDoctorId(),
                    datePickerField.getDateString(),
                    startTimePicker.getTimeString(),
                    endTimePicker.getTimeString()
            );
            refreshShiftTable();
            clearForm();
            JOptionPane.showMessageDialog(this, "Shift updated.");
        } catch (RuntimeException ex) {
            showError("Invalid Shift", ex);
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
        } catch (RuntimeException ex) {
            showError("Delete Failed", ex);
        }
    }

    // Revenue page.

    private JPanel buildRevenuePage() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Revenue Report");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        JLabel message = createMessageLabel();
        JPanel top = new JPanel(new BorderLayout());
        top.add(title, BorderLayout.NORTH);
        top.add(message, BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);

        DefaultTableModel revenueModel = createReportTableModel("Item", "Amount");
        DefaultTableModel billsModel = createReportTableModel("Bill ID", "Appointment", "Patient ID", "Consultation Fee",
                "Medicines", "Paid by Insurance", "Paid by Patient");

        JPanel revenuePanel = new JPanel();
        revenuePanel.setLayout(new BoxLayout(revenuePanel, BoxLayout.Y_AXIS));
        addReportSection(revenuePanel, "Summary", revenueModel);
        addReportSection(revenuePanel, "Bills", billsModel);
        panel.add(new JScrollPane(revenuePanel), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshButton = new JButton("Refresh");
        bottomPanel.add(refreshButton);
        bottomPanel.add(createBackButton());
        panel.add(bottomPanel, BorderLayout.SOUTH);

        Runnable refreshRevenue = () -> {
            revenueModel.setRowCount(0);
            billsModel.setRowCount(0);
            try {
                List<Billing> bills = billingService.getAllBillings();
                revenueModel.addRow(new Object[]{"Total Bills", bills.size()});
                revenueModel.addRow(new Object[]{"Consultation fees billed", money(billingService.getTotalConsultationFees())});
                revenueModel.addRow(new Object[]{"Medicines billed", money(billingService.getTotalMedicineCost())});
                revenueModel.addRow(new Object[]{"Revenue (fees and medicines billed)", money(billingService.getTotalRevenue())});
                revenueModel.addRow(new Object[]{"  Paid by insurance", money(billingService.getTotalInsuranceDeduction())});
                revenueModel.addRow(new Object[]{"  Paid by patients", money(billingService.getTotalPatientPaid())});

                for (Billing bill : bills) {
                    billsModel.addRow(new Object[]{bill.getBillId(), bill.getAppointmentId(), bill.getPatientId(),
                            money(bill.getConsultFee()), money(bill.getMedicineCost()),
                            money(bill.getInsuranceDeduction()), money(bill.getFinalAmount())});
                }
                message.setText(" ");
            } catch (RuntimeException ex) {
                revenueModel.setRowCount(0);
                billsModel.setRowCount(0);
                message.setText("Could not load revenue: " + ex.getMessage());
            }
        };

        refreshButton.addActionListener(e -> refreshRevenue.run());
        refreshRevenue.run();

        return panel;
    }

    // Reports page.

    private JPanel buildReportsPage() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Hospital Reports");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        JLabel message = createMessageLabel();
        JPanel top = new JPanel(new BorderLayout());
        top.add(title, BorderLayout.NORTH);
        top.add(message, BorderLayout.SOUTH);
        panel.add(top, BorderLayout.NORTH);

        // Each report section gets its own table.
        DefaultTableModel summaryModel = createReportTableModel("Metric", "Value");
        DefaultTableModel ratingsModel = createReportTableModel("Doctor ID", "Doctor", "Ratings", "Average Rating");
        DefaultTableModel departmentModel = createReportTableModel("Department", "Doctors", "Appointments (not cancelled)");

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
            summaryModel.setRowCount(0);
            ratingsModel.setRowCount(0);
            departmentModel.setRowCount(0);
            try {
                HospitalReport report = reportService.generateReport();

                summaryModel.addRow(new Object[]{"Total Patients", report.getTotalPatients()});
                summaryModel.addRow(new Object[]{"Total Doctors", report.getTotalDoctors()});
                summaryModel.addRow(new Object[]{"Total Appointments (not cancelled)", report.getTotalAppointments()});
                summaryModel.addRow(new Object[]{"Total Doctor Shifts", report.getTotalDoctorShifts()});
                summaryModel.addRow(new Object[]{"Average Doctor Rating", String.format("%.1f / 5", report.getAverageDoctorRating())});
                summaryModel.addRow(new Object[]{"Total Bills", report.getTotalBills()});
                summaryModel.addRow(new Object[]{"Medicines billed", money(report.getTotalMedicineCost())});
                summaryModel.addRow(new Object[]{"Revenue (fees and medicines billed)", money(report.getTotalRevenue())});
                summaryModel.addRow(new Object[]{"  Paid by insurance", money(report.getTotalInsurancePaid())});
                summaryModel.addRow(new Object[]{"  Paid by patients", money(report.getTotalPatientPaid())});

                for (DoctorRating rating : reportService.getDoctorRatings()) {
                    ratingsModel.addRow(new Object[]{rating.getDoctorId(), rating.getDoctorName(),
                            rating.getRatingCount(), String.format("%.1f", rating.getAverageRating())});
                }

                for (DepartmentStatistic statistic : reportService.getDepartmentStatistics()) {
                    departmentModel.addRow(new Object[]{statistic.getDepartmentName(),
                            statistic.getDoctorCount(), statistic.getAppointmentCount()});
                }
                DepartmentStatistic total = reportService.getAllDepartmentsTotal();
                departmentModel.addRow(new Object[]{total.getDepartmentName(),
                        total.getDoctorCount(), total.getAppointmentCount()});
                message.setText(" ");
            } catch (RuntimeException ex) {
                summaryModel.setRowCount(0);
                ratingsModel.setRowCount(0);
                departmentModel.setRowCount(0);
                message.setText("Could not load the report: " + ex.getMessage());
            }
        };

        refreshButton.addActionListener(e -> refreshReport.run());
        refreshReport.run();

        return panel;
    }

    // Makes a table that users cannot edit directly.
    private DefaultTableModel createReportTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // Add one titled table to a report page.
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