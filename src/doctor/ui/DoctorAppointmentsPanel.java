package doctor.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Consumer;
import common.utils.FileOperationException;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import appointment.model.Appointment;
import doctor.service.DoctorAppointmentService;
import shared.model.User;

/** Read-only view of appointments assigned to the logged-in Doctor. */
public class DoctorAppointmentsPanel extends JPanel {
    private final User doctor;
    private final Consumer<Appointment> startConsultation;
    private final DoctorAppointmentService service = new DoctorAppointmentService();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Appointment ID", "Patient ID", "Date", "Time", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private List<Appointment> appointments = List.of();

    public DoctorAppointmentsPanel(User doctor, Consumer<Appointment> startConsultation) {
        this.doctor = doctor;
        this.startConsultation = startConsultation;
        setLayout(new BorderLayout(10, 10));
        add(new JLabel("My Appointments"), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refresh = new JButton("Refresh");
        JButton start = new JButton("Start Consultation");
        refresh.addActionListener(e -> refreshAppointments());
        start.addActionListener(e -> startSelected());
        actions.add(refresh);
        actions.add(start);
        add(actions, BorderLayout.SOUTH);
        refreshAppointments();
    }

    public void refreshAppointments() {
        try {
            appointments = service.getAppointmentsForDoctor(doctor.getUserID());
            model.setRowCount(0);
            for (Appointment a : appointments) {
                model.addRow(new Object[]{a.getAppointmentId(), a.getPatientId(),
                        a.getDate(), a.getTime(), a.getStatus()});
            }
        } catch (IllegalArgumentException | SecurityException | FileOperationException e) {
            showError(e.getMessage());
        }
    }

    private void startSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Select an appointment first.");
            return;
        }
        Appointment appointment = appointments.get(table.convertRowIndexToModel(row));
        if (!service.canStartConsultation(appointment)) {
            showError("Only booked or rescheduled appointments can start a consultation.");
            return;
        }
        try {
            service.checkReadyForConsultation(doctor.getUserID(), appointment);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException
                | FileOperationException e) {
            showError(e.getMessage());
            return;
        }
        startConsultation.accept(appointment);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Doctor Appointments", JOptionPane.ERROR_MESSAGE);
    }
}
