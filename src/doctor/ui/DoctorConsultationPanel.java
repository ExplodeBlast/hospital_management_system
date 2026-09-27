package doctor.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import shared.ui.Forms;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import admin.model.Insurance;
import admin.model.Medicine;
import admin.service.MedicineService;
import appointment.model.Appointment;
import billing.model.Billing;
import billing.repository.BillingRepository;
import billing.service.BillingService;
import common.utils.FileOperationException;
import doctor.service.DoctorAppointmentService;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.model.Prescription;
import prescription.service.PrescriptionService;
import shared.model.User;

/** Form for recording a consultation and any digital prescriptions. */
public class DoctorConsultationPanel extends JPanel {
    private final User doctor;
    private final Runnable afterSave;
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final PrescriptionService prescriptionService = new PrescriptionService();
    private final DoctorAppointmentService appointmentService = new DoctorAppointmentService();
    private final BillingService billingService = new BillingService(new BillingRepository());
    private final MedicineService medicineService = new MedicineService();
    private final JTextField patient = new JTextField();
    private final JTextField date = new JTextField();
    private final JTextField systolic = new JTextField();
    private final JTextField diastolic = new JTextField();
    private final JTextField temperature = new JTextField();
    private final JTextField heartRate = new JTextField();
    private final JTextField diagnosis = new JTextField();
    private final JTextArea notes = new JTextArea(3, 20);
    private final JTextField labRequest = new JTextField();
    private final JTextField xRayRequest = new JTextField();
    private final JTextField imagingRequest = new JTextField();
    private final JComboBox<String> medicine = new JComboBox<>();
    private final List<Medicine> medicineChoices; // mirrors medicine items by index; index 0 is "Select a medicine"
    private final JTextField dosage = new JTextField();
    private final JTextField duration = new JTextField();
    private final JTextField prescriptionNotes = new JTextField();
    private final DefaultTableModel medicines = new DefaultTableModel(
            new String[]{"ID", "Medicine", "Dosage", "Duration", "Instructions"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable medicinesTable = new JTable(medicines);
    private final JComboBox<String> insurance = new JComboBox<>();
    private final List<Insurance> insuranceChoices; // mirrors insurance items by index; index 0 is "None"
    private Appointment appointment;

    public DoctorConsultationPanel(User doctor, Runnable afterSave) {
        this.doctor = doctor;
        this.afterSave = afterSave;
        insuranceChoices = billingService.getInsuranceOptions();
        insurance.addItem("None");
        for (Insurance plan : insuranceChoices) {
            insurance.addItem(plan.getName());
        }
        medicineChoices = medicineService.getAllMedicines();
        medicine.addItem("Select a medicine");
        for (Medicine choice : medicineChoices) {
            medicine.addItem(choice.getName() + " (RM " + String.format("%.2f", choice.getPrice()) + ")");
        }
        patient.setEditable(false);
        date.setEditable(false);
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JButton addMedicine = new JButton("Add Medicine");
        JButton removeMedicine = new JButton("Remove Selected");
        addMedicine.addActionListener(e -> addMedicine());
        removeMedicine.addActionListener(e -> removeMedicine());
        JPanel medicineButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        medicineButtons.add(addMedicine);
        medicineButtons.add(removeMedicine);
        JScrollPane medicineList = new JScrollPane(medicinesTable);
        medicineList.setPreferredSize(new Dimension(400, 100));
        JPanel fields = Forms.stack(
                Forms.row("Patient ID", patient),
                Forms.row("Visit Date", date),
                Forms.row("Blood Pressure Systolic (mmHg)", systolic),
                Forms.row("Blood Pressure Diastolic (mmHg)", diastolic),
                Forms.row("Temperature (\u00B0C)", temperature),
                Forms.row("Heart Rate (bpm)", heartRate),
                Forms.row("Diagnosis", diagnosis),
                Forms.row("Consultation Notes", new JScrollPane(notes)),
                Forms.row("Lab Request (optional)", labRequest),
                Forms.row("X-Ray Request (optional)", xRayRequest),
                Forms.row("Imaging Request (optional)", imagingRequest),
                Forms.row("Medicine", medicine),
                Forms.row("Dosage", dosage),
                Forms.row("Duration", duration),
                Forms.row("Instructions (optional)", prescriptionNotes),
                Forms.row("", medicineButtons),
                Forms.row("Medicines Prescribed", medicineList),
                Forms.row("Patient Insurance", insurance));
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
        date.setText(LocalDate.now().toString());
    }

    private void addMedicine() {
        try {
            prescriptionService.validatePrescriptionDetails(selectedMedicineId(), dosage.getText(), duration.getText());
            Medicine chosen = medicineChoices.get(medicine.getSelectedIndex() - 1);
            medicines.addRow(new Object[]{chosen.getMedicineId(), chosen.getName(), dosage.getText().trim(),
                    duration.getText().trim(), prescriptionNotes.getText().trim()});
            clearMedicineFields();
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Add Medicine", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void removeMedicine() {
        int row = medicinesTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a medicine to remove.", "Remove Medicine",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        medicines.removeRow(medicinesTable.convertRowIndexToModel(row));
    }

    private void saveConsultation() {
        MedicalRecord record = null;
        List<Prescription> prescriptions = new ArrayList<>();
        Billing bill = null;
        try {
            if (appointment == null) {
                throw new IllegalStateException("Select an appointment before saving a consultation.");
            }
            appointmentService.checkReadyForConsultation(doctor.getUserID(), appointment);
            if (prescriptionService.validateOptionalPrescription(selectedMedicineId(), dosage.getText(),
                    duration.getText(), prescriptionNotes.getText())) {
                throw new IllegalArgumentException(
                        "Press Add Medicine to add the medicine you chose, or clear those fields.");
            }
            String vitalSigns = recordService.formatVitalSigns(systolic.getText(), diastolic.getText(),
                    temperature.getText(), heartRate.getText());
            String imaging = recordService.formatImagingRequests(xRayRequest.getText(), imagingRequest.getText());
            record = recordService.createRecordForToday(patient.getText(), doctor.getUserID(),
                    vitalSigns, diagnosis.getText(), notes.getText(), labRequest.getText(), imaging);
            List<String> prescriptionIds = new ArrayList<>();
            for (int row = 0; row < medicines.getRowCount(); row++) {
                Prescription prescription = prescriptionService.createPrescription(doctor.getUserID(),
                        record.getRecordId(), cell(row, 0), cell(row, 2), cell(row, 3), cell(row, 4));
                prescriptions.add(prescription);
                prescriptionIds.add(prescription.getPrescriptionId());
            }
            if (!prescriptionIds.isEmpty()) {
                recordService.linkPrescriptions(doctor.getUserID(), record, prescriptionIds);
            }
            bill = billingService.createBill(appointment.getAppointmentId(), record.getRecordId(), selectedInsuranceId());
            appointmentService.completeConsultation(doctor.getUserID(), appointment);
            JOptionPane.showMessageDialog(this, "Consultation saved as " + record.getRecordId()
                    + "\nBill " + bill.getBillId() + " for appointment " + bill.getAppointmentId()
                    + "\nConsultation fee: RM " + String.format("%.2f", bill.getConsultFee())
                    + "\nMedicines: RM " + String.format("%.2f", bill.getMedicineCost())
                    + "\nInsurance pays: RM " + String.format("%.2f", bill.getInsuranceDeduction())
                    + "\nPatient pays: RM " + String.format("%.2f", bill.getFinalAmount()),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            afterSave.run();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException
                | FileOperationException e) {
            JOptionPane.showMessageDialog(this, rollback(record, prescriptions, bill, e),
                    "Unable to Save", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** The insurance ID for the selected dropdown item, or null for "None". */
    private String selectedInsuranceId() {
        int index = insurance.getSelectedIndex();
        return index <= 0 ? null : insuranceChoices.get(index - 1).getInsuranceId();
    }

    private String selectedMedicineId() {
        int index = medicine.getSelectedIndex();
        return index <= 0 ? null : medicineChoices.get(index - 1).getMedicineId();
    }

    private String cell(int row, int column) {
        return (String) medicines.getValueAt(row, column);
    }

    private String rollback(MedicalRecord record, List<Prescription> prescriptions, Billing bill,
                            RuntimeException failure) {
        try {
            if (bill != null) {
                billingService.deleteBill(bill.getBillId());
            }
            for (Prescription prescription : prescriptions) {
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
        for (JTextField field : new JTextField[]{patient, date, systolic, diastolic, temperature,
                heartRate, diagnosis, labRequest, xRayRequest, imagingRequest}) {
            field.setText("");
        }
        clearMedicineFields();
        medicines.setRowCount(0);
        notes.setText("");
        insurance.setSelectedIndex(0);
        appointment = null;
    }

    private void clearMedicineFields() {
        medicine.setSelectedIndex(0);
        for (JTextField field : new JTextField[]{dosage, duration, prescriptionNotes}) {
            field.setText("");
        }
    }
}
