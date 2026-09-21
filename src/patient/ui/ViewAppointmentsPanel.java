package patient.ui;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

import appointment.model.Appointment;
import appointment.service.AppointmentService;
import patient.model.Patient;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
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
        
        JButton cancelButton = new JButton("Cancel Selected");
        cancelButton.addActionListener(e -> cancelSelectedAppointment());

        JButton rescheduleButton = new JButton("Reschedule Selected");
        rescheduleButton.addActionListener(e -> rescheduleSelectedAppointment());
        
        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> dashboard.goHome());
        
        buttonPanel.add(refreshButton);
        buttonPanel.add(cancelButton);
        buttonPanel.add(rescheduleButton);
        buttonPanel.add(backButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private JTable buildAppointmentTable() {
        tableModel = new DefaultTableModel();
        tableModel.addColumn("Appointment ID");
        tableModel.addColumn("Doctor ID");
        tableModel.addColumn("Date");
        tableModel.addColumn("Time");
        tableModel.addColumn("Status");
        
        refreshTable();
        
        JTable table = new JTable(tableModel);
        table.setEnabled(true);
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
    }

    private void cancelSelectedAppointment() {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an appointment to cancel.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String appointmentId = (String) tableModel.getValueAt(selectedRow, 0);
        String status = (String) tableModel.getValueAt(selectedRow, 4);

        if (status.equals("CANCELLED")) {
            JOptionPane.showMessageDialog(this, "This appointment is already cancelled.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to cancel this appointment?", 
            "Confirm", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            if (appointmentService.cancelAppointment(appointmentId)) {
                JOptionPane.showMessageDialog(this, "Appointment cancelled successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to cancel appointment.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void rescheduleSelectedAppointment() {
        int selectedRow = appointmentTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select an appointment to reschedule.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String appointmentId = (String) tableModel.getValueAt(selectedRow, 0);
        String status = (String) tableModel.getValueAt(selectedRow, 4);

        if (!status.equals("BOOKED") && !status.equals("RESCHEDULED")) {
            JOptionPane.showMessageDialog(this, "Only booked appointments can be rescheduled.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String newDate = JOptionPane.showInputDialog(this, "New date (YYYY-MM-DD):", tableModel.getValueAt(selectedRow, 2));
        if (newDate == null) return; // user pressed Cancel
        if (!newDate.trim().matches("\\d{4}-\\d{2}-\\d{2}")) {
            JOptionPane.showMessageDialog(this, "Invalid date format. Use YYYY-MM-DD", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String newTime = JOptionPane.showInputDialog(this, "New time (HH:MM):", tableModel.getValueAt(selectedRow, 3));
        if (newTime == null) return;
        if (!newTime.trim().matches("\\d{2}:\\d{2}")) {
            JOptionPane.showMessageDialog(this, "Invalid time format. Use HH:MM", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (appointmentService.rescheduleAppointment(appointmentId, newDate.trim(), newTime.trim())) {
            JOptionPane.showMessageDialog(this, "Appointment rescheduled successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            refreshTable();
        } else {
            JOptionPane.showMessageDialog(this, "The doctor is not available at that time. Please choose another slot.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
