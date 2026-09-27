package patient.ui;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import appointment.model.Appointment;
import appointment.service.AppointmentService;
import patient.model.Patient;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/**
 * Panel for viewing and managing patient appointments.
 */
public class ViewAppointmentsPanel extends JPanel {

    private final PatientDashboard dashboard;
    private final Patient patient;
    private final AppointmentService appointmentService = new AppointmentService();
    private JTable appointmentTable;
    private DefaultTableModel tableModel;
    private JButton cancelButton;
    private JButton rescheduleButton;

    public ViewAppointmentsPanel(PatientDashboard dashboard, Patient patient) {
        this.dashboard = dashboard;
        this.patient = patient;
        
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JLabel titleLabel = new JLabel("My Appointments");
        add(titleLabel, BorderLayout.NORTH);
        
        // Create table
        appointmentTable = buildAppointmentTable();
        JScrollPane scrollPane = new JScrollPane(appointmentTable);
        add(scrollPane, BorderLayout.CENTER);
        
        // Action buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refreshTable());
        
        cancelButton = new JButton("Cancel Selected");
        cancelButton.addActionListener(e -> cancelSelectedAppointment());

        rescheduleButton = new JButton("Reschedule Selected");
        rescheduleButton.addActionListener(e -> rescheduleSelectedAppointment());
        
        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.goHome());
        
        buttonPanel.add(refreshButton);
        buttonPanel.add(cancelButton);
        buttonPanel.add(rescheduleButton);
        buttonPanel.add(backButton);
        add(buttonPanel, BorderLayout.SOUTH);

        appointmentTable.getSelectionModel().addListSelectionListener(e -> updateButtons());
        refreshTable();

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshTable();
            }
        });
    }

    private JTable buildAppointmentTable() {
        tableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableModel.addColumn("Appointment ID");
        tableModel.addColumn("Doctor ID");
        tableModel.addColumn("Date");
        tableModel.addColumn("Time");
        tableModel.addColumn("Status");

        JTable table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<Appointment> appointments = appointmentService.getPatientAppointments(patient.getUserID());
        for (Appointment app : appointments) {
            tableModel.addRow(new Object[]{
                app.getAppointmentId(),
                app.getDoctorId(),
                app.getDate(),
                app.getTime(),
                app.getStatus()
            });
        }
        updateButtons();
    }

    private void updateButtons() {
        int selectedRow = appointmentTable.getSelectedRow();
        boolean active = false;
        if (selectedRow != -1) {
            String status = (String) tableModel.getValueAt(selectedRow, 4);
            active = status.equals("BOOKED") || status.equals("RESCHEDULED");
        }
        cancelButton.setEnabled(active);
        rescheduleButton.setEnabled(active);
    }

    private void cancelSelectedAppointment() {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an appointment to cancel.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String appointmentId = (String) tableModel.getValueAt(selectedRow, 0);

        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to cancel this appointment?", 
            "Confirm", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                if (appointmentService.cancelAppointment(appointmentId)) {
                    JOptionPane.showMessageDialog(this, "Appointment cancelled successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to cancel appointment.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IllegalArgumentException | SecurityException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
            refreshTable();
        }
    }

    private void rescheduleSelectedAppointment() {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an appointment to reschedule.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String appointmentId = (String) tableModel.getValueAt(selectedRow, 0);
        String doctorId = (String) tableModel.getValueAt(selectedRow, 1);

        List<String> dates = appointmentService.getAvailableDates(doctorId);
        if (dates.isEmpty()) {
            JOptionPane.showMessageDialog(this, "This doctor has no upcoming shifts.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String newDate = (String) JOptionPane.showInputDialog(this, "New date:", "Reschedule",
                JOptionPane.QUESTION_MESSAGE, null, dates.toArray(), dates.get(0));
        if (newDate == null) return; // user pressed Cancel

        List<String> times = appointmentService.getAvailableTimes(doctorId, newDate);
        if (times.isEmpty()) {
            JOptionPane.showMessageDialog(this, "There are no free times on " + newDate + ".", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String newTime = (String) JOptionPane.showInputDialog(this, "New time:", "Reschedule",
                JOptionPane.QUESTION_MESSAGE, null, times.toArray(), times.get(0));
        if (newTime == null) return;

        try {
            if (appointmentService.rescheduleAppointment(appointmentId, newDate, newTime)) {
                JOptionPane.showMessageDialog(this, "Appointment rescheduled successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to reschedule appointment.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IllegalArgumentException | SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
