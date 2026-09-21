package billing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.ConsultationRate;
import admin.model.Insurance;
import admin.repository.ConsultationRateRepository;
import admin.repository.InsuranceRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;

class BillingServiceFunctionalTest {
    private final BillingService billing = new BillingService(new BillingRepository());
    private final ConsultationRateRepository rates = new ConsultationRateRepository();
    private final InsuranceRepository insurances = new InsuranceRepository();

    @BeforeEach
    void resetFiles() throws IOException {
        Path billingFile = Path.of(FileConstants.BILLING_FILE);
        Files.createDirectories(billingFile.getParent());
        Files.deleteIfExists(billingFile);
        Files.deleteIfExists(Path.of(FileConstants.CONSULTATION_RATES_FILE));
        Files.deleteIfExists(Path.of(FileConstants.INSURANCE_FILE));
        rates.add(new ConsultationRate("U001", 150.0));
        insurances.addInsurance(new Insurance("I001", "Basic Plan", 100.0));
        insurances.addInsurance(new Insurance("I002", "Full Plan", 5000.0));
    }

    @Test
    void createsBillUsingDoctorsRateAndInsuranceCoverage() {
        Billing bill = billing.createBill("P001", "U001", "I001");

        assertEquals("B001", bill.getBillId());
        assertEquals("P001", bill.getPatientId());
        assertEquals(150.0, bill.getConsultFee());
        assertEquals(100.0, bill.getInsuranceDeduction());
        assertEquals(50.0, bill.getFinalAmount());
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
        assertThrows(IllegalStateException.class, () -> billing.createBill("P001", "U999", null));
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

        assertNull(billing.getBillingById(bill.getBillId()));
    }
}
