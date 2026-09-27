package prescription.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import notification.model.Notification;
import notification.service.NotificationService;
import patient.model.Patient;
import prescription.model.Prescription;
import shared.model.User;
import shared.repository.UserRepository;

class PrescriptionServiceFunctionalTest {
    private static final String VITALS = "BP 120/80, Temp 36.8C, HR 72";
    private final MedicalRecordService records = new MedicalRecordService();
    private final PrescriptionService prescriptions = new PrescriptionService();
    private final User doctor = new Doctor("U001", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR");
    private final User otherDoctor = new Doctor("U002", "drlee", "x", "Dr Lee", "F", "0123456788", "lee@example.com", "DOCTOR");
    private final User patient = new Patient("P001", "ali", "x", "Ali", "M", "0123456787", "ali@example.com", "PATIENT");
    private final User otherPatient = new Patient("P002", "siti", "x", "Siti", "F", "0123456786", "siti@example.com", "PATIENT");

    @BeforeEach
    void resetFiles() throws IOException {
        Path recordsFile = Path.of(FileConstants.MEDICAL_RECORDS_FILE);
        Path prescriptionsFile = Path.of(FileConstants.PRESCRIPTIONS_FILE);
        Files.createDirectories(recordsFile.getParent());
        Files.deleteIfExists(recordsFile);
        Files.deleteIfExists(prescriptionsFile);
        Files.deleteIfExists(Path.of(FileConstants.MEDICINES_FILE));
        MedicineRepository medicines = new MedicineRepository();
        medicines.addMedicine(new Medicine("M001", "Paracetamol 500mg", 5.5));
        medicines.addMedicine(new Medicine("M002", "Cetirizine 10mg", 9.5));
        medicines.addMedicine(new Medicine("M003", "Cough syrup", 7.0));
        Files.deleteIfExists(Path.of(FileConstants.NOTIFICATIONS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        UserRepository users = new UserRepository();
        for (User user : List.of(doctor, otherDoctor, patient, otherPatient)) {
            users.addUser(user);
        }
        Files.deleteIfExists(Path.of(FileConstants.APPOINTMENTS_FILE));
        AppointmentRepository appointments = new AppointmentRepository();
        appointments.addAppointment(new Appointment("APT001", "P001", "U001", "2026-08-12", "09:00", "COMPLETED"));
        appointments.addAppointment(new Appointment("APT002", "P002", "U001", "2026-08-12", "09:30", "COMPLETED"));
        appointments.addAppointment(new Appointment("APT003", "P001", "U002", "2026-08-12", "09:00", "COMPLETED"));
        appointments.addAppointment(new Appointment("APT004", "P002", "U002", "2026-08-12", "09:30", "COMPLETED"));
        SessionManager.setCurrentUser(doctor);
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void createsPrescriptionForDoctorsOwnRecord() {
        MedicalRecord record = newRecord("P001");

        Prescription saved = prescriptions.createPrescription("U001", record.getRecordId(),
                "M001", "500 mg twice daily", "5 days", "After food");

        assertEquals("PR001", saved.getPrescriptionId());
        List<Prescription> stored = prescriptions.getPrescriptionsForRecord("U001", record.getRecordId());
        assertEquals(1, stored.size());
        assertEquals("M001", stored.get(0).getMedicineId());
        assertEquals("Paracetamol 500mg", stored.get(0).getMedicine(), "The name is copied from the medicine list");
    }

    @Test
    void onlyAMedicineFromTheListCanBePrescribed() {
        MedicalRecord record = newRecord("P001");

        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "M999", "500 mg", "5 days", ""));
        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "Paracetamol 500mg", "500 mg", "5 days", ""),
                "A typed name is not a medicine ID");
        assertEquals(0, prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()).size());
    }

    @Test
    void aPrescriptionSurvivesARoundTripThroughItsLine() {
        Prescription prescription = new Prescription("PR001", "MR001", "Paracetamol 500mg", "1 tablet", "3 days", "", "M001");

        Prescription loaded = Prescription.fromLine(prescription.toLine());

        assertEquals("PR001|MR001|Paracetamol 500mg|1 tablet|3 days||M001", prescription.toLine());
        assertEquals("M001", loaded.getMedicineId());
        assertEquals("Paracetamol 500mg", loaded.getMedicine());
    }

    @Test
    void thePatientIsToldAboutANewPrescription() {
        MedicalRecord record = newRecord("P001");

        prescriptions.createPrescription("U001", record.getRecordId(), "M001", "500 mg", "5 days", "");

        assertTrue(new NotificationService().getInbox("U001").isEmpty());
        SessionManager.setCurrentUser(patient);
        List<Notification> inbox = new NotificationService().getInbox("P001");
        assertEquals(1, inbox.size());
        assertEquals("PRESCRIPTION", inbox.get(0).getType());
        assertEquals("Dr Tan prescribed Paracetamol 500mg, 500 mg for 5 days (PR001).", inbox.get(0).getMessage());
    }

    @Test
    void rejectsPrescriptionForAnotherDoctorsRecord() {
        SessionManager.setCurrentUser(otherDoctor);
        MedicalRecord record = records.createRecord("P001", "U002", "2026-08-12",
                VITALS, "Flu", "Rest", "", "");
        SessionManager.setCurrentUser(doctor);

        assertThrows(SecurityException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "M001", "500 mg", "5 days", ""));
        assertThrows(SecurityException.class, () ->
                prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()));
    }

    @Test
    void onlyTheLoggedInDoctorCanPrescribeUnderTheirOwnId() {
        MedicalRecord record = newRecord("P001");

        assertThrows(SecurityException.class, () -> prescriptions.createPrescription(
                "U002", record.getRecordId(), "M001", "500 mg", "5 days", ""));

        SessionManager.setCurrentUser(patient);
        assertThrows(SecurityException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "M001", "500 mg", "5 days", ""));
    }

    @Test
    void rejectsMissingMedicineDosageOrDuration() {
        MedicalRecord record = newRecord("P001");

        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "", "500 mg", "5 days", ""));
        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "M001", "", "5 days", ""));
        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "M001", "500 mg", "", ""));
        assertThrows(IllegalArgumentException.class, () ->
                prescriptions.validatePrescriptionDetails("M001", " ", "5 days"));
    }

    @Test
    void rejectsIncompleteOptionalPrescriptionBeforeCreatingAMedicalRecord() {
        assertThrows(IllegalArgumentException.class, () -> prescriptions.validateOptionalPrescription(
                "", "500 mg", "5 days", ""));
        assertThrows(IllegalArgumentException.class, () -> prescriptions.validateOptionalPrescription(
                "", "", "", "After food"));
    }

    @Test
    void severalMedicinesCanBePrescribedAndRolledBackForOneRecord() {
        MedicalRecord record = newRecord("P001");
        Prescription first = prescriptions.createPrescription("U001", record.getRecordId(),
                "M001", "500 mg", "5 days", "");
        Prescription second = prescriptions.createPrescription("U001", record.getRecordId(),
                "M002", "10 mg nightly", "7 days", "May cause drowsiness");
        records.linkPrescriptions("U001", record, List.of(first.getPrescriptionId(), second.getPrescriptionId()));

        assertEquals(2, prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()).size());
        assertEquals("PR001;PR002", records.findById(record.getRecordId()).getPrescription());

        prescriptions.deletePrescription("U001", first);
        prescriptions.deletePrescription("U001", second);
        assertEquals(0, prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()).size());
        records.deleteRecord("U001", record);
        assertEquals(0, records.getRecordsForDoctor("U001").size());
    }

    @Test
    void patientReadsOnlyPrescriptionsFromTheirOwnRecords() {
        MedicalRecord own = newRecord("P001");
        MedicalRecord other = newRecord("P002");
        prescriptions.createPrescription("U001", own.getRecordId(), "M001", "500 mg", "5 days", "");
        prescriptions.createPrescription("U001", other.getRecordId(), "M003", "10 ml", "3 days", "");

        SessionManager.setCurrentUser(patient);
        assertEquals(1, prescriptions.getPrescriptionsForPatient("P001", own).size());
        assertThrows(SecurityException.class, () -> prescriptions.getPrescriptionsForPatient("P001", other));
        assertThrows(SecurityException.class, () -> prescriptions.getPrescriptionsForPatient("P002", other));
        MedicalRecord forged = new MedicalRecord(other.getRecordId(), "P001", "U001", "2026-08-12",
                VITALS, "Cold", "Rest", "", "", "");
        assertThrows(SecurityException.class, () -> prescriptions.getPrescriptionsForPatient("P001", forged));
    }

    @Test
    void doctorCanRemoveANewPrescriptionWhenTheConsultationCannotFinish() {
        MedicalRecord record = newRecord("P001");
        Prescription saved = prescriptions.createPrescription("U001", record.getRecordId(),
                "M001", "500 mg", "5 days", "");

        prescriptions.deletePrescription("U001", saved);

        assertEquals(0, prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()).size());
    }

    private MedicalRecord newRecord(String patientId) {
        return records.createRecord(patientId, "U001", "2026-08-12", VITALS, "Flu", "Rest", "", "");
    }
}
