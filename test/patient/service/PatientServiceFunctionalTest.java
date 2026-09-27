package patient.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Medicine;
import admin.repository.MedicineRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import patient.model.Patient;
import prescription.model.Prescription;
import prescription.service.PrescriptionService;
import shared.model.User;
import shared.repository.UserRepository;

class PatientServiceFunctionalTest {
    private static final String VITALS = "BP 120/80, Temp 36.8C, HR 72";

    private final PatientService patients = new PatientService();
    private final MedicalRecordService records = new MedicalRecordService();
    private final PrescriptionService prescriptions = new PrescriptionService();
    private final UserRepository users = new UserRepository();

    private final User doctorTan = new Doctor("U001", "tan", "x", "Dr Tan", "M", "0123456789", "tan@h.com", "DOCTOR");
    private final User doctorLim = new Doctor("U002", "lim", "x", "Dr Lim", "F", "0123456789", "lim@h.com", "DOCTOR");
    private final User ali = new Patient("P001", "ali", "x", "Ali", "M", "0123456789", "ali@h.com", "PATIENT");
    private final User siti = new Patient("P002", "siti", "x", "Siti", "F", "0123456789", "siti@h.com", "PATIENT");

    @BeforeEach
    void resetFiles() throws IOException {
        Path recordsFile = Path.of(FileConstants.MEDICAL_RECORDS_FILE);
        Files.createDirectories(recordsFile.getParent());
        Files.deleteIfExists(recordsFile);
        Files.deleteIfExists(Path.of(FileConstants.PRESCRIPTIONS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.BILLING_FILE));
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.MEDICINES_FILE));
        MedicineRepository medicines = new MedicineRepository();
        medicines.addMedicine(new Medicine("M001", "Paracetamol 500mg", 5.5));
        medicines.addMedicine(new Medicine("M002", "Cough syrup", 7.0));
        medicines.addMedicine(new Medicine("M003", "Amlodipine 5mg", 25.0));

        users.addUser(doctorTan);
        users.addUser(doctorLim);
        users.addUser(ali);
        users.addUser(siti);
        Files.deleteIfExists(Path.of(FileConstants.APPOINTMENTS_FILE));
        AppointmentRepository appointments = new AppointmentRepository();
        appointments.addAppointment(new Appointment("APT001", "P001", "U001", "2026-08-12", "09:00", "COMPLETED"));
        appointments.addAppointment(new Appointment("APT002", "P002", "U001", "2026-08-12", "09:30", "COMPLETED"));
        appointments.addAppointment(new Appointment("APT003", "P001", "U002", "2026-08-12", "09:00", "COMPLETED"));
        appointments.addAppointment(new Appointment("APT004", "P002", "U002", "2026-08-12", "09:30", "COMPLETED"));
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void medicalHistoryShowsOnlyThisPatientsRecords() {
        SessionManager.setCurrentUser(doctorTan);
        records.createRecord("P001", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", "");
        records.createRecord("P002", "U001", "2026-08-12", VITALS, "Cold", "Fluids", "", "");
        SessionManager.setCurrentUser(doctorLim);
        records.createRecord("P001", "U002", "2026-08-20", VITALS, "Hypertension", "Monitor", "Blood test", "");

        SessionManager.setCurrentUser(ali);
        List<MedicalRecord> history = patients.getMedicalHistory("P001");

        assertEquals(2, history.size());
        assertEquals("Flu", history.get(0).getDiagnosis());
        assertEquals("Hypertension", history.get(1).getDiagnosis());
    }

    @Test
    void prescriptionsComeFromAllOfThePatientsRecords() {
        SessionManager.setCurrentUser(doctorTan);
        MedicalRecord first = records.createRecord("P001", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", "");
        MedicalRecord other = records.createRecord("P002", "U001", "2026-08-12", VITALS, "Cold", "Fluids", "", "");
        prescriptions.createPrescription("U001", first.getRecordId(), "M001", "500 mg", "5 days", "");
        prescriptions.createPrescription("U001", other.getRecordId(), "M002", "10 ml", "3 days", "");
        SessionManager.setCurrentUser(doctorLim);
        MedicalRecord second = records.createRecord("P001", "U002", "2026-08-20", VITALS, "Hypertension", "Monitor", "", "");
        prescriptions.createPrescription("U002", second.getRecordId(), "M003", "5 mg", "30 days", "Morning");

        SessionManager.setCurrentUser(ali);
        List<Prescription> mine = patients.getPrescriptions("P001");

        assertEquals(2, mine.size());
        assertEquals("Paracetamol 500mg", mine.get(0).getMedicine());
        assertEquals("Amlodipine 5mg", mine.get(1).getMedicine());
    }

    @Test
    void patientCannotReadAnotherPatientsRecords() {
        SessionManager.setCurrentUser(siti);

        assertThrows(SecurityException.class, () -> patients.getMedicalHistory("P001"));
        assertThrows(SecurityException.class, () -> patients.getPrescriptions("P001"));
    }

    @Test
    void patientSeesOnlyTheirOwnBills() {
        BillingRepository bills = new BillingRepository();
        bills.add(new Billing("B001", "P001", 100.0, 40.0, 60.0, "U001", 0.0, "APT001"));
        bills.add(new Billing("B002", "P002", 80.0, 0.0, 80.0, "U001", 0.0, "APT002"));
        bills.add(new Billing("B003", "P001", 50.0, 0.0, 50.0, "U001", 0.0, ""));

        SessionManager.setCurrentUser(ali);
        List<Billing> mine = patients.getMyBills();

        assertEquals(2, mine.size());
        assertEquals("B001", mine.get(0).getBillId());
        assertEquals("B003", mine.get(1).getBillId());

        SessionManager.setCurrentUser(doctorTan);
        assertThrows(SecurityException.class, () -> patients.getMyBills());
    }
}
