package billing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.ConsultationRate;
import admin.model.Insurance;
import admin.repository.ConsultationRateRepository;
import admin.repository.InsuranceRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import common.utils.FileManager;
import shared.model.User;
import shared.repository.UserRepository;

class BillingServiceFunctionalTest {
    private final BillingService billing = new BillingService(new BillingRepository());
    private final ConsultationRateRepository rates = new ConsultationRateRepository();
    private final InsuranceRepository insurances = new InsuranceRepository();

    private final User doctor = user("U001", "DOCTOR");
    private final User manager = user("U010", "MANAGER");
    private final User patient = user("P001", "PATIENT");

    @BeforeEach
    void resetFiles() throws IOException {
        Path billingFile = Path.of(FileConstants.BILLING_FILE);
        Files.createDirectories(billingFile.getParent());
        Files.deleteIfExists(billingFile);
        Files.deleteIfExists(Path.of(FileConstants.CONSULTATION_RATES_FILE));
        Files.deleteIfExists(Path.of(FileConstants.INSURANCE_FILE));
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        UserRepository users = new UserRepository();
        users.addUser(doctor);
        users.addUser(patient);
        users.addUser(user("P002", "PATIENT"));
        rates.add(new ConsultationRate("U001", 150.0));
        insurances.addInsurance(new Insurance("I001", "Basic Plan", 100.0));
        insurances.addInsurance(new Insurance("I002", "Full Plan", 5000.0));
        SessionManager.setCurrentUser(doctor);
    }

    @AfterEach
    void logOut() {
        SessionManager.logout();
    }

    private static User user(String id, String role) {
        return User.create(id, id.toLowerCase(), "x", "Name " + id, "M", "0123456789", id + "@h.com", role);
    }

    @Test
    void createsBillUsingDoctorsRateAndInsuranceCoverage() {
        Billing bill = billing.createBill("P001", "U001", "I001");

        assertEquals("B001", bill.getBillId());
        assertEquals("P001", bill.getPatientId());
        assertEquals(150.0, bill.getConsultFee());
        assertEquals(100.0, bill.getInsuranceDeduction());
        assertEquals(50.0, bill.getFinalAmount());
        SessionManager.setCurrentUser(manager);
        assertEquals(1, billing.getAllBillings().size());
    }

    @Test
    void chargesFullFeeWhenPatientHasNoInsurance() {
        Billing bill = billing.createBill("P001", "U001", null);

        assertEquals(0.0, bill.getInsuranceDeduction());
        assertEquals(150.0, bill.getFinalAmount());
    }

    @Test
    void deductionNeverExceedsTheFee() {
        Billing bill = billing.createBill("P001", "U001", "I002");

        assertEquals(150.0, bill.getInsuranceDeduction());
        assertEquals(0.0, bill.getFinalAmount());
    }

    @Test
    void rejectsDoctorWithoutConsultationRate() {
        SessionManager.setCurrentUser(user("U999", "DOCTOR"));
        assertThrows(IllegalStateException.class, () -> billing.createBill("P001", "U999", null));
        SessionManager.setCurrentUser(manager);
        assertEquals(0, billing.getAllBillings().size());
    }

    @Test
    void rejectsUnknownInsurance() {
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("P001", "U001", "I999"));
    }

    @Test
    void deleteBillRemovesItForRollback() {
        Billing bill = billing.createBill("P001", "U001", null);

        billing.deleteBill(bill.getBillId());

        SessionManager.setCurrentUser(manager);
        assertNull(billing.getBillingById(bill.getBillId()));
    }

    @Test
    void aDoctorCanOnlyBillForThemselvesAndAnExistingPatient() {
        assertThrows(SecurityException.class, () -> billing.createBill("P001", "U002", null));
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("P999", "U001", null));
        assertThrows(IllegalArgumentException.class, () -> billing.createBill("U010", "U001", null),
                "A manager is not a patient");

        Billing bill = billing.createBill("P001", "U001", null);
        assertEquals("U001", bill.getDoctorId());
        assertEquals("U001", new BillingRepository().findById(bill.getBillId()).getDoctorId());
    }

    @Test
    void onlyTheBillsOwnDoctorCanDeleteIt() {
        Billing bill = billing.createBill("P001", "U001", null);
        FileManager.addLine(FileConstants.BILLING_FILE, "B050|P001|80.0|0.0|80.0|");

        SessionManager.setCurrentUser(user("U002", "DOCTOR"));
        assertThrows(SecurityException.class, () -> billing.deleteBill(bill.getBillId()));
        assertThrows(SecurityException.class, () -> billing.deleteBill("B050"), "An old bill has no owner to delete it");

        SessionManager.setCurrentUser(manager);
        assertEquals(2, billing.getTotalBillCount());
    }

    @Test
    void onlyDoctorsCanCreateBills() {
        SessionManager.setCurrentUser(manager);
        assertThrows(SecurityException.class, () -> billing.createBill("P001", "U001", null));

        SessionManager.setCurrentUser(patient);
        assertThrows(SecurityException.class, () -> billing.createBill("P001", "U001", null));
    }

    @Test
    void onlyManagersAndAdminsSeeEveryBill() {
        billing.createBill("P001", "U001", null);
        assertThrows(SecurityException.class, () -> billing.getAllBillings());

        SessionManager.setCurrentUser(patient);
        assertThrows(SecurityException.class, () -> billing.getAllBillings());
        assertThrows(SecurityException.class, () -> billing.getTotalRevenue());

        SessionManager.setCurrentUser(user("U020", "ADMIN"));
        assertEquals(1, billing.getAllBillings().size());
    }

    @Test
    void patientGetsOnlyTheirOwnBills() {
        billing.createBill("P001", "U001", null);
        billing.createBill("P002", "U001", null);

        SessionManager.setCurrentUser(patient);
        List<Billing> own = billing.getBillsForPatient("P001");

        assertEquals(1, own.size());
        assertEquals("P001", own.get(0).getPatientId());
        assertThrows(SecurityException.class, () -> billing.getBillsForPatient("P002"));

        SessionManager.setCurrentUser(manager);
        assertEquals(1, billing.getBillsForPatient("P002").size());
    }

    @Test
    void revenueIsAllFeesSplitIntoInsuranceAndPatientParts() {
        billing.createBill("P001", "U001", "I001");
        billing.createBill("P002", "U001", null);

        SessionManager.setCurrentUser(manager);

        assertEquals(2, billing.getTotalBillCount());
        assertEquals(300.0, billing.getTotalRevenue(), 0.001);
        assertEquals(300.0, billing.getTotalConsultationFees(), 0.001);
        assertEquals(100.0, billing.getTotalInsuranceDeduction(), 0.001);
        assertEquals(200.0, billing.getTotalPatientPaid(), 0.001);
    }
}
