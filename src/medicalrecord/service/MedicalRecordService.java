package medicalrecord.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import common.utils.FileManager;
import medicalrecord.model.MedicalRecord;
import medicalrecord.repository.MedicalRecordRepository;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;
import shared.validation.Validator;

/** Validates and manages clinical records created by doctors. */
public class MedicalRecordService {
    private static final Pattern VITALS = Pattern.compile(
            "BP (\\d+)/(\\d+), Temp (\\d+(?:\\.\\d+)?)C, HR (\\d+)");

    private final MedicalRecordRepository repository = new MedicalRecordRepository();
    private final UserRepository userRepository = new UserRepository();
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();

    public MedicalRecord createRecord(String patientId, String doctorId, String visitDate,
            String vitalSigns, String diagnosis, String consultNotes,
            String labRequests, String imagingRequests) {
        doctorId = requireDoctor(doctorId);
        patientId = required(patientId, "Patient ID");
        visitDate = required(visitDate, "Visit date");
        vitalSigns = required(vitalSigns, "Vital signs");
        diagnosis = required(diagnosis, "Diagnosis");
        consultNotes = required(consultNotes, "Consultation notes");
        validateDate(visitDate);
        checkVitalSigns(vitalSigns);
        requirePatient(patientId);
        requireAppointment(patientId, doctorId);

        synchronized (FileManager.getFileLock(FileConstants.MEDICAL_RECORDS_FILE)) {
            String recordId = CreateNewID.newID(FileConstants.MEDICAL_RECORDS_FILE, "MR");
            MedicalRecord record = new MedicalRecord(recordId, patientId, doctorId,
                    visitDate, vitalSigns, diagnosis, consultNotes, "",
                    optional(labRequests), optional(imagingRequests));
            if (!repository.save(record)) {
                throw new IllegalStateException("Medical record could not be saved.");
            }
            return record;
        }
    }

    public MedicalRecord createRecordForToday(String patientId, String doctorId,
            String vitalSigns, String diagnosis, String consultNotes,
            String labRequests, String imagingRequests) {
        return createRecord(patientId, doctorId, LocalDate.now().toString(), vitalSigns,
                diagnosis, consultNotes, labRequests, imagingRequests);
    }

    public String formatVitalSigns(String systolic, String diastolic, String temperature, String heartRate) {
        int high = wholeNumber(systolic, "Systolic blood pressure", 50, 250);
        int low = wholeNumber(diastolic, "Diastolic blood pressure", 30, 150);
        if (low >= high) {
            throw new IllegalArgumentException("Systolic blood pressure must be higher than diastolic.");
        }
        temperature = required(temperature, "Temperature");
        if (!temperature.matches("\\d+(\\.\\d+)?")) {
            throw new IllegalArgumentException("Temperature must be a number in \u00B0C, e.g. 36.8.");
        }
        double temp = Double.parseDouble(temperature);
        if (temp < 30 || temp > 45) {
            throw new IllegalArgumentException("Temperature must be between 30 and 45 \u00B0C.");
        }
        int pulse = wholeNumber(heartRate, "Heart rate", 20, 250);
        return "BP " + high + "/" + low + ", Temp " + temp + "C, HR " + pulse;
    }

    public String formatImagingRequests(String xRay, String imaging) {
        checkImagingText(xRay, "X-Ray request");
        checkImagingText(imaging, "Imaging request");
        List<String> parts = new ArrayList<>();
        if (!Validator.isEmpty(xRay)) parts.add(MedicalRecord.XRAY_LABEL + xRay.trim());
        if (!Validator.isEmpty(imaging)) parts.add(MedicalRecord.IMAGING_LABEL + imaging.trim());
        return String.join("; ", parts);
    }

    public void linkPrescriptions(String doctorId, MedicalRecord record, List<String> prescriptionIds) {
        doctorId = requireDoctor(doctorId);
        if (record == null || !doctorId.equals(record.getDoctorId())) {
            throw new SecurityException("The medical record belongs to another doctor.");
        }
        String ids = String.join(";", prescriptionIds);
        MedicalRecord updated = new MedicalRecord(record.getRecordId(), record.getPatientId(),
                record.getDoctorId(), record.getVisitDate(), record.getVitalSigns(),
                record.getDiagnosis(), record.getConsultNotes(), ids,
                record.getLabRequests(), record.getImagingRequests());
        if (!repository.update(record, updated)) {
            throw new IllegalStateException("Prescriptions could not be linked to the medical record.");
        }
        record.setPrescription(ids);
    }

    public List<MedicalRecord> getRecordsForDoctor(String doctorId) {
        User user = SessionManager.requireRole("DOCTOR", "MANAGER");
        doctorId = required(doctorId, "Doctor ID");
        if ("DOCTOR".equals(user.getRole()) && !doctorId.equals(user.getUserID())) {
            throw new SecurityException("Doctors can only view their own medical records.");
        }
        return repository.findByDoctorId(doctorId);
    }

    public List<MedicalRecord> getRecordsForPatient(String patientId) {
        User user = SessionManager.requireRole("PATIENT", "MANAGER");
        patientId = required(patientId, "Patient ID");
        if ("PATIENT".equals(user.getRole()) && !patientId.equals(user.getUserID())) {
            throw new SecurityException("Patients can only view their own medical records.");
        }
        return repository.findByPatientId(patientId);
    }

    public MedicalRecord findById(String recordId) {
        User user = SessionManager.requireRole("DOCTOR", "PATIENT", "MANAGER");
        if (Validator.isEmpty(recordId)) return null;
        MedicalRecord record = repository.findById(recordId.trim());
        if (record == null) return null;
        if ("DOCTOR".equals(user.getRole()) && !user.getUserID().equals(record.getDoctorId())) {
            throw new SecurityException("The medical record belongs to another doctor.");
        }
        if ("PATIENT".equals(user.getRole()) && !user.getUserID().equals(record.getPatientId())) {
            throw new SecurityException("The medical record belongs to another patient.");
        }
        return record;
    }

    public void deleteRecord(String doctorId, MedicalRecord record) {
        doctorId = requireDoctor(doctorId);
        if (record == null || !doctorId.equals(record.getDoctorId())) {
            throw new SecurityException("The medical record belongs to another doctor.");
        }
        if (!repository.delete(record)) {
            throw new IllegalStateException("Medical record could not be removed.");
        }
    }

    private String requireDoctor(String doctorId) {
        User user = SessionManager.requireRole("DOCTOR");
        doctorId = required(doctorId, "Doctor ID");
        if (!doctorId.equals(user.getUserID())) {
            throw new SecurityException("Doctors can only record consultations under their own ID.");
        }
        return doctorId;
    }

    private void requirePatient(String patientId) {
        User patient = userRepository.findById(patientId);
        if (patient == null || !"PATIENT".equals(patient.getRole())) {
            throw new IllegalArgumentException("Patient " + patientId + " was not found.");
        }
    }

    private void requireAppointment(String patientId, String doctorId) {
        for (Appointment appointment : appointmentRepository.findByPatientId(patientId)) {
            String status = appointment.getStatus();
            boolean held = status.equals("BOOKED") || status.equals("RESCHEDULED") || status.equals("COMPLETED");
            if (held && appointment.getDoctorId().equals(doctorId) && Validator.isValidDate(appointment.getDate())
                    && !LocalDate.parse(appointment.getDate()).isAfter(LocalDate.now())) {
                return;
            }
        }
        throw new IllegalArgumentException("Patient " + patientId
                + " has no appointment with you dated today or earlier.");
    }

    private void checkImagingText(String value, String label) {
        if (value == null) return;
        String lower = value.toLowerCase();
        if (value.contains(";") || lower.contains("x-ray:") || lower.contains("imaging:")) {
            throw new IllegalArgumentException(label + " cannot contain ';', 'X-Ray:' or 'Imaging:'.");
        }
    }

    private void checkVitalSigns(String vitalSigns) {
        Matcher m = VITALS.matcher(vitalSigns);
        if (!m.matches()) {
            throw new IllegalArgumentException("Vital signs must look like BP 120/80, Temp 36.8C, HR 72.");
        }
        formatVitalSigns(m.group(1), m.group(2), m.group(3), m.group(4));
    }

    private int wholeNumber(String value, String label, int min, int max) {
        int number;
        try {
            number = Integer.parseInt(required(value, label));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a whole number.");
        }
        if (number < min || number > max) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max + ".");
        }
        return number;
    }

    private String required(String value, String label) {
        if (Validator.isEmpty(value)) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim();
    }

    private String optional(String value) {
        return value == null ? "" : value.trim();
    }

    private void validateDate(String value) {
        if (!Validator.isValidDate(value)) {
            throw new IllegalArgumentException("Visit date must use YYYY-MM-DD.");
        }
        if (LocalDate.parse(value).isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Visit date cannot be in the future.");
        }
    }
}
