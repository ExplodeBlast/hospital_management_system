package billing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.ConsultationRate;
import admin.model.Insurance;
import admin.model.Medicine;
import admin.repository.ConsultationRateRepository;
import admin.repository.InsuranceRepository;
import admin.repository.MedicineRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import common.utils.FileManager;
import medicalrecord.model.MedicalRecord;
import medicalrecord.repository.MedicalRecordRepository;
import notification.model.Notification;
import notification.service.NotificationService;
import prescription.model.Prescription;
import prescription.repository.PrescriptionRepository;
import shared.model.User;
import shared.repository.UserRepository;

class BillingServiceFunctionalTest {
    private final BillingService billing = new BillingService(new BillingRepository());
    private final AppointmentRepository appointments = new AppointmentRepository();
    private final MedicalRecordRepository records = new MedicalRecordRepository();
    private final PrescriptionRepository prescriptions = new PrescriptionRepository();
    private int prescriptionCount;

    private final User doctor = user("U001", "DOCTOR");
    private final User manager = user("U010", "MANAGER");
    private final User patient = user("P001", "PATIENT");

    @BeforeEach
    void resetFiles() throws IOException {
        Path billingFile = Path.of(FileConstants.BILLING_FILE);
        Files.createDirectories(billingFile.getParent());
        for (String file : new String[]{FileConstants.BILLING_FILE, FileConstants.CONSULTATION_RATES_FILE,
                FileConstants.INSURANCE_FILE, FileConstants.USERS_FILE, FileConstants.NOTIFICATIONS_FILE,
                FileConstants.MEDICINES_FILE, FileConstants.APPOINTMENTS_FILE, FileConstants.MEDICAL_RECORDS_FILE,
                FileConstants.PRESCRIPTIONS_FILE}) {
            Files.deleteIfExists(Path.of(file));
        }
        UserRepository users = new UserRepository();
        users.addUser(doctor);
        users.addUser(patient);
        users.addUser(user("P002", "PATIENT"));
        users.addUser(manager);
        new ConsultationRateRepository().add(new ConsultationRate("U001", 150.0));
        MedicineRepository medicines = new MedicineRepository();
        medicines.addMedicine(new Medicine("M001", "Paracetamol 500mg", 5.5));
        medicines.addMedicine(new Medicine("M002", "Loratadine 10mg", 12.0));
        medicines.addMedicine(new Medicine("M003", "Amoxicillin 250mg", 18.5));
        InsuranceRepository insurances = new InsuranceRepository();
        insurances.addInsurance(new Insurance("I001", "Basic Plan", 100.0, List.of("M001")));
        insurances.addInsurance(new Insurance("I002", "Full Plan", 5000.0, List.of("M001", "M002")));
        visit("APT001", "MR001", "P001", "U001");
        visit("APT002", "MR002", "P002", "U001");
        visit("APT003", "MR003", "P001", "U002");
        SessionManager.setCurrentUser(doctor);
    }

    @AfterEach
    void logOut() {
        SessionManager.logout();
    }

    private static User user(String id, String role) {
        return User.create(id, id.toLowerCase(), "x", "Name " + id, "M", "0123456789", id + "@h.com", role);
    }

    private void visit(String appointmentId, String recordId, String patientId, String doctorId) {
        appointments.addAppointment(new Appointment(appointmentId, patientId, doctorId, "2026-08-12", "09:00", "BOOKED"));
        records.save(new MedicalRecord(recordId, patientId, doctorId, "2026-08-12",
                "BP 120/80, Temp 36.8C, HR 72", "Flu", "Rest", "", "", ""));
    }

    private void prescribe(String recordId, String medicineId) {
        prescriptionCount++;
        prescriptions.save(new Prescription("PR00" + prescriptionCount, recordId, "Medicine " + medicineId,
                "1 tablet", "3 days", "", medicineId));
    }

    @Test
    void createsBillUsingDoctorsRateAndInsuranceCoverage() {
        Billing bill = billing.createBill("APT001", "MR001", "I001");

        assertEquals("B001", bill.getBillId());
        assertEquals("P001", bill.getPatientId());
        assertEquals("U001", bill.getDoctorId());
        assertEquals(150.0, bill.getConsultFee());
        assertEquals(0.0, bill.getMedicineCost());
        assertEquals(100.0, bill.getInsuranceDeduction());
        assertEquals(50.0, bill.getFinalAmount());
        assertEquals("APT001", new BillingRepository().findById("B001").getAppointmentId());
        SessionManager.setCurrentUser(manager);
        assertEquals(1, billing.getAllBillings().size());
    }

    @Test
    void thePatientIsToldAboutTheirNewBill() {
        prescribe("MR001", "M003");
        billing.createBill("APT001", "MR001", "I001");

        assertTrue(new NotificationService().getInbox("U001").isEmpty());
        SessionManager.setCurrentUser(patient);
        List<Notification> inbox = new NotificationService().getInbox("P001");
        assertEquals(1, inbox.size());
        assertEquals("BILLING", inbox.get(0).getType());
        assertEquals("New bill B001 for your consultation with Name U001 (APT001): RM 168.50 in total, RM 68.50 to pay.",
                inbox.get(0).getMessage());
    }

    @Test
    void chargesTheFullFeeAndEveryMedicineWhenPatientHasNoInsurance() {
        prescribe("MR001", "M001");
        prescribe("MR001", "M002");

        Billing bill = billing.createBill("APT001", "MR001", null);

        assertEquals(17.5, bill.getMedicineCost());
        assertEquals(0.0, bill.getInsuranceDeduction());
        assertEquals(167.5, bill.getFinalAmount());
    }

    @Test
    void insurancePaysUpToItsAmountOfTheFeeAndTheWholePriceOfMedicinesItCovers() {
        prescribe("MR001", "M001");
        prescribe("MR001", "M003");

        Billing bill = billing.createBill("APT001", "MR001", "I001");

        assertEquals(24.0, bill.getMedicineCost());
        assertEquals(105.5, bill.getInsuranceDeduction(), "RM 100 of the fee plus the covered Paracetamol");
        assertEquals(68.5, bill.getFinalAmount(), "The rest of the fee plus the uncovered Amoxicillin");
    }

    @Test
    void theAmountToPayIsNeverNegative() {
        prescribe("MR001", "M001");

        Billing bill = billing.createBill("APT001", "MR001", "I002");

        assertEquals(155.5, bill.getInsuranceDeduction());
        assertEquals(0.0, bill.getFinalAmount());
    }

    @Test
    void anAppointmentIsBilledOnlyOnce() {
        Billing first = billing.createBill("APT001", "MR001", null);

        assertThrows(IllegalArgumentException.class, () -> billing.createBill("APT001", "MR001", "I001"));

        billing.deleteBill(first.getBillId());
        assertEquals("APT001", billing.createBill("APT001", "MR001", null).getAppointmentId(),
                "After a rollback the appointment can be billed again");
    }

    @Test
    void rejectsDoctorWithoutConsultationRate() {
        visit("APT009", "MR009", "P001", "U999");
        SessionManager.setCurrentUser(user("U999", "DOCTOR"));
        assertThrows(IllegalStateException.class, () -> billing.createBill("APT009", "MR009", null));
        SessionManager.setCurrentUser(manager);
        assertEquals(0, billing.getAllBillings().size());
    }

    @Test
    void rejectsUnknownInsurance() {
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("APT001", "MR001", "I999"));
    }

    @Test
    void deleteBillRemovesItForRollback() {
        Billing bill = billing.createBill("APT001", "MR001", null);

        billing.deleteBill(bill.getBillId());

        SessionManager.setCurrentUser(manager);
        assertNull(billing.getBillingById(bill.getBillId()));
    }

    @Test
    void aDoctorCanOnlyBillTheirOwnAppointmentWithTheRecordFromThatVisit() {
        visit("APT004", "MR004", "U010", "U001");

        assertThrows(SecurityException.class, () -> billing.createBill("APT003", "MR003", null));
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("APT999", "MR001", null));
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("APT001", "MR002", null),
                "MR002 is another patient's record");
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("APT001", null, null));
        records.save(new MedicalRecord("MR005", "P001", "U001", "2026-08-01",
                "BP 120/80, Temp 36.8C, HR 72", "Cough", "Rest", "", "", ""));
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("APT001", "MR005", null),
                "MR005 was written before the appointment, so it belongs to an earlier visit");
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("APT004", "MR004", null),
                "A manager is not a patient");

        SessionManager.setCurrentUser(manager);
        assertEquals(0, billing.getTotalBillCount());
    }

    @Test
    void onlyTheBillsOwnDoctorCanDeleteIt() {
        Billing bill = billing.createBill("APT001", "MR001", null);
        FileManager.addLine(FileConstants.BILLING_FILE, "B050|P001|80.0|0.0|80.0||0.0|");

        SessionManager.setCurrentUser(user("U002", "DOCTOR"));
        assertThrows(SecurityException.class, () -> billing.deleteBill(bill.getBillId()));
        assertThrows(SecurityException.class, () -> billing.deleteBill("B050"), "An old bill has no owner to delete it");

        SessionManager.setCurrentUser(manager);
        assertEquals(2, billing.getTotalBillCount());
    }

    @Test
    void onlyDoctorsCanCreateBills() {
        SessionManager.setCurrentUser(manager);
        assertThrows(SecurityException.class, () -> billing.createBill("APT001", "MR001", null));

        SessionManager.setCurrentUser(patient);
        assertThrows(SecurityException.class, () -> billing.createBill("APT001", "MR001", null));
    }

    @Test
    void onlyManagersAndAdminsSeeEveryBill() {
        billing.createBill("APT001", "MR001", null);
        assertThrows(SecurityException.class, () -> billing.getAllBillings());

        SessionManager.setCurrentUser(patient);
        assertThrows(SecurityException.class, () -> billing.getAllBillings());
        assertThrows(SecurityException.class, () -> billing.getTotalRevenue());

        SessionManager.setCurrentUser(user("U020", "ADMIN"));
        assertEquals(1, billing.getAllBillings().size());
    }

    @Test
    void patientGetsOnlyTheirOwnBills() {
        billing.createBill("APT001", "MR001", null);
        billing.createBill("APT002", "MR002", null);

        SessionManager.setCurrentUser(patient);
        List<Billing> own = billing.getBillsForPatient("P001");

        assertEquals(1, own.size());
        assertEquals("P001", own.get(0).getPatientId());
        assertThrows(SecurityException.class, () -> billing.getBillsForPatient("P002"));

        SessionManager.setCurrentUser(manager);
        assertEquals(1, billing.getBillsForPatient("P002").size());
    }

    @Test
    void revenueIsAllFeesAndMedicinesSplitIntoInsuranceAndPatientParts() {
        prescribe("MR001", "M001");
        prescribe("MR001", "M003");
        prescribe("MR002", "M002");
        billing.createBill("APT001", "MR001", "I001");
        billing.createBill("APT002", "MR002", null);

        SessionManager.setCurrentUser(manager);

        assertEquals(2, billing.getTotalBillCount());
        assertEquals(300.0, billing.getTotalConsultationFees(), 0.001);
        assertEquals(36.0, billing.getTotalMedicineCost(), 0.001);
        assertEquals(336.0, billing.getTotalRevenue(), 0.001);
        assertEquals(105.5, billing.getTotalInsuranceDeduction(), 0.001);
        assertEquals(230.5, billing.getTotalPatientPaid(), 0.001);
    }

    @Test
    void aBillSurvivesARoundTripThroughItsLine() {
        Billing bill = new Billing("B001", "P001", 150.0, 105.5, 68.5, "U001", 24.0, "APT001");

        Billing loaded = Billing.fromLine(bill.toLine());

        assertEquals("B001|P001|150.0|105.5|68.5|U001|24.0|APT001", bill.toLine());
        assertEquals(24.0, loaded.getMedicineCost());
        assertEquals("APT001", loaded.getAppointmentId());
    }
}
