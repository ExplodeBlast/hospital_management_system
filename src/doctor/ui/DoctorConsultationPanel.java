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
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.service.PrescriptionService;
import shared.model.User;

/** Form for recording a consultation and an optional digital prescription. */
public class DoctorConsultationPanel extends JPanel {
    private final User doctor;
    private final Runnable afterSave;
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final PrescriptionService prescriptionService = new PrescriptionService();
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

    public DoctorConsultationPanel(User doctor, Runnable afterSave) {
        this.doctor = doctor;
        this.afterSave = afterSave;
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
        patient.setText(appointment.getPatientId());
        date.setText(appointment.getDate());
    }

    private void addField(JPanel panel, String label, JTextField field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    private void saveConsultation() {
        try {
            MedicalRecord record = recordService.createRecord(patient.getText(), doctor.getUserID(),
                    date.getText(), vitalSigns.getText(), diagnosis.getText(), notes.getText(),
                    labRequest.getText(), imagingRequest.getText());
            if (!medicine.getText().trim().isEmpty()) {
                prescriptionService.createPrescription(doctor.getUserID(), record.getRecordId(),
                        medicine.getText(), dosage.getText(), duration.getText(), prescriptionNotes.getText());
            }
            JOptionPane.showMessageDialog(this, "Consultation saved as " + record.getRecordId(),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            afterSave.run();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Unable to Save", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        for (JTextField field : new JTextField[]{patient, date, vitalSigns, diagnosis,
                labRequest, imagingRequest, medicine, dosage, duration, prescriptionNotes}) {
            field.setText("");
        }
        notes.setText("");
    }
}
