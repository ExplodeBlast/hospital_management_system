package doctor.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import appointment.model.Appointment;
import common.utils.FileOperationException;
import doctor.service.DoctorAppointmentService;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.model.Prescription;
import prescription.service.PrescriptionService;
import shared.model.User;

/** Form for recording a consultation and an optional digital prescription. */
public class DoctorConsultationPanel extends JPanel {
    private final User doctor;
    private final Runnable afterSave;
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final PrescriptionService prescriptionService = new PrescriptionService();
    private final DoctorAppointmentService appointmentService = new DoctorAppointmentService();
    private final JTextField patient = new JTextField();
    private final JTextField date = new JTextField();
    private final JTextField vitalSigns = new JTextField();
    private final JTextField diagnosis = new JTextField();
    private final JTextArea notes = new JTextArea(3, 20);
    private final JTextField labRequest = new JTextField();
    private final JTextField imagingRequest = new JTextField();
    private final JTextField medicine = new JTextField();
    private final JTextField dosage = new JTextField();
    private final JTextField duration = new JTextField();
    private final JTextField prescriptionNotes = new JTextField();
    private Appointment appointment;

    public DoctorConsultationPanel(User doctor, Runnable afterSave) {
        this.doctor = doctor;
        this.afterSave = afterSave;
        patient.setEditable(false);
        date.setEditable(false);
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JPanel fields = new JPanel(new GridLayout(11, 2, 8, 8));
        addField(fields, "Patient ID", patient);
        addField(fields, "Visit Date (YYYY-MM-DD)", date);
        addField(fields, "Vital Signs", vitalSigns);
        addField(fields, "Diagnosis", diagnosis);
        fields.add(new JLabel("Consultation Notes"));
        fields.add(new JScrollPane(notes));
        addField(fields, "Lab Request (optional)", labRequest);
        addField(fields, "Imaging/X-ray Request (optional)", imagingRequest);
        addField(fields, "Medicine (optional)", medicine);
        addField(fields, "Dosage", dosage);
        addField(fields, "Duration", duration);
        addField(fields, "Prescription Instructions", prescriptionNotes);
        add(new JScrollPane(fields), BorderLayout.CENTER);
        JButton save = new JButton("Save Consultation");
        save.addActionListener(e -> saveConsultation());
        add(save, BorderLayout.SOUTH);
    }

    public void loadAppointment(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment is required.");
        }
        clearForm();
        this.appointment = appointment;
        patient.setText(appointment.getPatientId());
        date.setText(appointment.getDate());
    }

    private void addField(JPanel panel, String label, JTextField field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    private void saveConsultation() {
        MedicalRecord record = null;
        Prescription prescription = null;
        try {
            if (appointment == null) {
                throw new IllegalStateException("Select an appointment before saving a consultation.");
            }
            appointmentService.validateConsultationAppointment(doctor.getUserID(), appointment);
            boolean hasPrescription = prescriptionService.validateOptionalPrescription(
                    medicine.getText(), dosage.getText(), duration.getText(), prescriptionNotes.getText());
            record = recordService.createRecord(patient.getText(), doctor.getUserID(),
                    date.getText(), vitalSigns.getText(), diagnosis.getText(), notes.getText(),
                    labRequest.getText(), imagingRequest.getText());
            if (hasPrescription) {
                prescription = prescriptionService.createPrescription(doctor.getUserID(), record.getRecordId(),
                        medicine.getText(), dosage.getText(), duration.getText(), prescriptionNotes.getText());
            }
            appointmentService.completeConsultation(doctor.getUserID(), appointment);
            JOptionPane.showMessageDialog(this, "Consultation saved as " + record.getRecordId(),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            afterSave.run();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException
                | FileOperationException e) {
            JOptionPane.showMessageDialog(this, rollback(record, prescription, e),
                    "Unable to Save", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String rollback(MedicalRecord record, Prescription prescription, RuntimeException failure) {
        try {
            if (prescription != null) {
                prescriptionService.deletePrescription(doctor.getUserID(), prescription);
            }
            if (record != null) {
                recordService.deleteRecord(doctor.getUserID(), record);
            }
            return failure.getMessage();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException
                | FileOperationException rollbackFailure) {
            return failure.getMessage() + " Automatic cleanup could not finish: " + rollbackFailure.getMessage();
        }
    }

    public void clearForm() {
        for (JTextField field : new JTextField[]{patient, date, vitalSigns, diagnosis,
                labRequest, imagingRequest, medicine, dosage, duration, prescriptionNotes}) {
            field.setText("");
        }
        notes.setText("");
        appointment = null;
    }
}
