package medicalrecord.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import medicalrecord.model.MedicalManager;
import medicalrecord.model.MedicalRecord;
import patient.model.Patient;
import shared.model.User;
import shared.repository.UserRepository;

class MedicalRecordServiceFunctionalTest {
    private static final Path RECORDS_FILE = Path.of(FileConstants.MEDICAL_RECORDS_FILE);
    private static final String VITALS = "BP 120/80, Temp 36.8C, HR 72";
    private final MedicalRecordService service = new MedicalRecordService();
    private final User doctor = new Doctor("U001", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR");
    private final User otherDoctor = new Doctor("U002", "drlee", "x", "Dr Lee", "F", "0123456788", "lee@example.com", "DOCTOR");
    private final User patient = new Patient("P001", "ali", "x", "Ali", "M", "0123456787", "ali@example.com", "PATIENT");
    private final User otherPatient = new Patient("P002", "siti", "x", "Siti", "F", "0123456786", "siti@example.com", "PATIENT");

    @BeforeEach
    void resetFiles() throws IOException {
        Files.createDirectories(RECORDS_FILE.getParent());
        Files.deleteIfExists(RECORDS_FILE);
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        UserRepository users = new UserRepository();
        for (User user : List.of(doctor, otherDoctor, patient, otherPatient)) {
            users.addUser(user);
        }
        Files.deleteIfExists(Path.of(FileConstants.APPOINTMENTS_FILE));
        AppointmentRepository appointments = new AppointmentRepository();
        appointments.addAppointment(new Appointment("APT001", "P001", "U001", "2026-08-12", "09:00", "COMPLETED"));
        appointments.addAppointment(new Appointment("APT002", "P002", "U001", "2026-08-12", "10:00", "BOOKED"));
        appointments.addAppointment(new Appointment("APT003", "P002", "U002", "2026-08-12", "10:00", "RESCHEDULED"));
        SessionManager.setCurrentUser(doctor);
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void createsAndReloadsAValidRecord() {
        MedicalRecord saved = service.createRecord("P001", "U001", "2026-08-12",
                VITALS, "Migraine", "Rest and monitor", "Blood test", "");

        assertEquals("MR001", saved.getRecordId());
        assertEquals("U001", service.findById(saved.getRecordId()).getDoctorId());
        assertEquals("", saved.getPrescription());
    }

    @Test
    void rejectsMissingClinicalDataAndInvalidDate() {
        assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "P001", "U001", "2026-08-12", "", "", "", "", ""));
        assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "P001", "U001", "12/08/2026", VITALS, "Flu", "Rest", "", ""));
        String tomorrow = LocalDate.now().plusDays(1).toString();
        assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "P001", "U001", tomorrow, VITALS, "Flu", "Rest", "", ""));
    }

    @Test
    void doctorHistoryDoesNotLeakAnotherDoctorsRecords() {
        service.createRecord("P001", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", "");
        SessionManager.setCurrentUser(otherDoctor);
        service.createRecord("P002", "U002", "2026-08-12", VITALS, "Cold", "Rest", "", "");
        SessionManager.setCurrentUser(doctor);

        assertEquals(1, service.getRecordsForDoctor("U001").size());
        assertEquals("P001", service.getRecordsForDoctor("U001").get(0).getPatientId());
        assertThrows(SecurityException.class, () -> service.getRecordsForDoctor("U002"));
        assertThrows(SecurityException.class, () -> service.findById("MR002"));
        assertNull(service.findById("MR999"));
    }

    @Test
    void onlyTheLoggedInDoctorCanCreateRecordsUnderTheirOwnId() {
        assertThrows(SecurityException.class, () -> service.createRecord(
                "P001", "U002", "2026-08-12", VITALS, "Flu", "Rest", "", ""));

        SessionManager.setCurrentUser(patient);
        assertThrows(SecurityException.class, () -> service.createRecord(
                "P001", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", ""));
        assertThrows(SecurityException.class, () -> service.getRecordsForDoctor("U001"));

        SessionManager.logout();
        assertThrows(SecurityException.class, () -> service.createRecord(
                "P001", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", ""));
    }

    @Test
    void patientMustExistAndHaveThePatientRole() {
        assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "U999", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", ""));
        assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "U002", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", ""));
    }

    @Test
    void aRecordNeedsAnAppointmentBetweenTheDoctorAndPatientDatedTodayOrEarlier() throws IOException {
        SessionManager.setCurrentUser(otherDoctor);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "P001", "U002", "2026-08-12", VITALS, "Flu", "Rest", "", ""));
        assertTrue(e.getMessage().contains("appointment"));

        AppointmentRepository appointments = new AppointmentRepository();
        appointments.addAppointment(new Appointment("APT004", "P001", "U002", "2026-08-12", "11:00", "CANCELLED"));
        appointments.addAppointment(new Appointment("APT005", "P001", "U002",
                LocalDate.now().plusDays(1).toString(), "11:00", "BOOKED"));
        assertThrows(IllegalArgumentException.class, () -> service.createRecordForToday(
                "P001", "U002", VITALS, "Flu", "Rest", "", ""));

        appointments.addAppointment(new Appointment("APT006", "P001", "U002", LocalDate.now().toString(), "11:00", "BOOKED"));
        assertEquals("U002", service.createRecordForToday("P001", "U002", VITALS, "Flu", "Rest", "", "").getDoctorId());
    }

    @Test
    void xRayAndImagingTextCannotContainTheSeparatorOrLabels() {
        assertThrows(IllegalArgumentException.class, () -> service.formatImagingRequests("Chest; Imaging: MRI", ""));
        assertThrows(IllegalArgumentException.class, () -> service.formatImagingRequests("Chest PA", "see x-ray: above"));
        assertThrows(IllegalArgumentException.class, () -> service.formatImagingRequests("Imaging: CT", ""));
        assertEquals("X-Ray: Chest PA, lateral", service.formatImagingRequests("Chest PA, lateral", null));
    }

    @Test
    void patientReadsOnlyTheirOwnRecordsAndManagerCanReadAny() {
        service.createRecord("P001", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", "");
        service.createRecord("P002", "U001", "2026-08-12", VITALS, "Cold", "Rest", "", "");

        SessionManager.setCurrentUser(patient);
        assertEquals(1, service.getRecordsForPatient("P001").size());
        assertThrows(SecurityException.class, () -> service.getRecordsForPatient("P002"));
        assertThrows(SecurityException.class, () -> service.findById("MR002"));

        SessionManager.setCurrentUser(new MedicalManager("U005", "mgr", "x", "Manager", "F",
                "0123456785", "mgr@example.com", "MANAGER"));
        assertEquals(1, service.getRecordsForPatient("P002").size());
        assertEquals(2, service.getRecordsForDoctor("U001").size());
    }

    @Test
    void formatsValidVitalSignsAndRejectsImplausibleOnes() {
        assertEquals(VITALS, service.formatVitalSigns("120", "80", "36.8", "72"));
        assertEquals("BP 110/70, Temp 37.0C, HR 60", service.formatVitalSigns(" 110", "70 ", "37", "60"));

        assertThrows(IllegalArgumentException.class, () -> service.formatVitalSigns("-50", "80", "36.8", "72"));
        assertThrows(IllegalArgumentException.class, () -> service.formatVitalSigns("120", "9999", "36.8", "72"));
        assertThrows(IllegalArgumentException.class, () -> service.formatVitalSigns("120", "80", "99", "72"));
        assertThrows(IllegalArgumentException.class, () -> service.formatVitalSigns("120", "80", "36.8", "abc"));
        assertThrows(IllegalArgumentException.class, () -> service.formatVitalSigns("120", "80", "NaN", "72"));
        assertThrows(IllegalArgumentException.class, () -> service.formatVitalSigns("90", "100", "36.8", "72"));
        assertThrows(IllegalArgumentException.class, () -> service.formatVitalSigns("", "80", "36.8", "72"));
    }

    @Test
    void recordWithFreeTextOrOutOfRangeVitalSignsIsNotSaved() {
        assertThrows(IllegalArgumentException.class, () -> service.createRecord("P001", "U001",
                "2026-08-12", "BP -50/9999, Temp 99C, HR abc", "Flu", "Rest", "", ""));
        assertThrows(IllegalArgumentException.class, () -> service.createRecord("P001", "U001",
                "2026-08-12", "Normal", "Flu", "Rest", "", ""));
        assertEquals(0, service.getRecordsForDoctor("U001").size());
    }

    @Test
    void recordForTodayUsesTodaysDate() {
        MedicalRecord saved = service.createRecordForToday("P001", "U001", VITALS, "Flu", "Rest", "", "");

        assertEquals(LocalDate.now().toString(), saved.getVisitDate());
    }

    @Test
    void xRayAndImagingRequestsShareTheImagingColumnReadably() {
        assertEquals("X-Ray: Chest PA; Imaging: MRI brain",
                service.formatImagingRequests("Chest PA", "MRI brain"));
        assertEquals("X-Ray: Left wrist", service.formatImagingRequests(" Left wrist ", " "));
        assertEquals("Imaging: CT abdomen", service.formatImagingRequests("", "CT abdomen"));
        assertEquals("", service.formatImagingRequests(null, ""));

        MedicalRecord saved = service.createRecord("P001", "U001", "2026-08-12", VITALS, "Fracture",
                "Cast", "", service.formatImagingRequests("Chest PA", "MRI brain"));
        MedicalRecord reloaded = service.findById(saved.getRecordId());
        assertEquals("Chest PA", reloaded.getXRayRequest());
        assertEquals("MRI brain", reloaded.getOtherImagingRequest());

        MedicalRecord older = new MedicalRecord("MR009", "P001", "U001", "2026-01-01", VITALS,
                "Flu", "Rest", "", "", "Ultrasound");
        assertEquals("", older.getXRayRequest());
        assertEquals("Ultrasound", older.getOtherImagingRequest());
    }

    @Test
    void linkedPrescriptionIdsAreSavedInThePrescriptionColumn() {
        MedicalRecord saved = service.createRecord("P001", "U001", "2026-08-12", VITALS, "Flu", "Rest", "", "");

        service.linkPrescriptions("U001", saved, List.of("PR001", "PR002"));

        assertEquals("PR001;PR002", saved.getPrescription());
        assertEquals("PR001;PR002", service.findById(saved.getRecordId()).getPrescription());
        service.deleteRecord("U001", saved);
        assertNull(service.findById(saved.getRecordId()));
    }

    @Test
    void simultaneousRecordsReceiveUniqueIds() throws Exception {
        int recordCount = 12;
        ExecutorService executor = Executors.newFixedThreadPool(recordCount);
        CountDownLatch ready = new CountDownLatch(recordCount);
        CountDownLatch start = new CountDownLatch(1);
        Set<String> recordIds = new HashSet<>();

        try {
            List<Future<MedicalRecord>> results = new ArrayList<>();
            for (int i = 0; i < recordCount; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return service.createRecord("P001", "U001", "2026-08-12",
                            VITALS, "Flu", "Rest", "", "");
                }));
            }

            ready.await();
            start.countDown();
            for (Future<MedicalRecord> result : results) {
                recordIds.add(result.get().getRecordId());
            }
        } finally {
            executor.shutdownNow();
        }

        assertEquals(recordCount, recordIds.size());
    }

    @Test
    void doctorCanRemoveANewRecordWhenTheConsultationCannotFinish() {
        MedicalRecord saved = service.createRecord("P001", "U001", "2026-08-12",
                VITALS, "Flu", "Rest", "", "");

        service.deleteRecord("U001", saved);

        assertNull(service.findById(saved.getRecordId()));
    }
}
