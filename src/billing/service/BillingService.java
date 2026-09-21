package billing.service;

import admin.model.ConsultationRate;
import admin.model.Insurance;
import admin.repository.ConsultationRateRepository;
import admin.repository.InsuranceRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import shared.service.CreateNewID;

import java.util.List;

/**
 * Service responsible for billing-related operations
 * and revenue calculations.
 */
public class BillingService {

    private final BillingRepository repository;
    private final ConsultationRateRepository rateRepository = new ConsultationRateRepository();
    private final InsuranceRepository insuranceRepository = new InsuranceRepository();

    public BillingService(BillingRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException(
                    "Billing repository cannot be null."
            );
        }

        this.repository = repository;
    }

    /**
     * Bills a patient for one consultation.
     * The fee is the doctor's configured consultation rate; insurance pays up
     * to its coverage amount, and the patient pays the rest.
     * @param patientId The patient being billed.
     * @param doctorId The doctor who held the consultation.
     * @param insuranceId The patient's insurance plan, or null/blank if none.
     * @return The saved bill.
     * @throws IllegalStateException if Admin has not set a rate for this doctor.
     * @throws IllegalArgumentException if the insurance ID is not a known plan.
     */
    public Billing createBill(String patientId, String doctorId, String insuranceId) {
        ConsultationRate rate = rateRepository.findByDoctorId(doctorId);
        if (rate == null) {
            throw new IllegalStateException(
                    "No consultation rate has been set for doctor " + doctorId + ". Ask Admin to configure one."
            );
        }
        double fee = rate.getAmount();

        double deduction = 0.0;
        if (insuranceId != null && !insuranceId.trim().isEmpty()) {
            Insurance insurance = insuranceRepository.findById(insuranceId.trim());
            if (insurance == null) {
                throw new IllegalArgumentException("Unknown insurance plan: " + insuranceId);
            }
            deduction = Math.min(fee, insurance.getCoverage()); // insurance never pays more than the fee
        }

        String billId = CreateNewID.newID(FileConstants.BILLING_FILE, "B");
        Billing bill = new Billing(billId, patientId, fee, deduction, fee - deduction);
        repository.add(bill);
        return bill;
    }

    /**
     * Removes a bill. Used to undo a bill when the rest of the consultation
     * could not be saved.
     */
    public void deleteBill(String billId) {
        repository.delete(billId);
    }

    /**
     * The insurance plans a patient can be billed under.
     */
    public List<Insurance> getInsuranceOptions() {
        return insuranceRepository.findAll();
    }

    /**
     * Returns all billing records.
     */
    public List<Billing> getAllBillings() {
        return repository.getAll();
    }

    /**
     * Finds a billing record by ID.
     */
    public Billing getBillingById(String billId) {
        return repository.findById(billId);
    }

    /**
     * Calculates total consultation fees.
     */
    public double getTotalConsultationFees() {
        double total = 0.0;

        for (Billing billing : repository.getAll()) {
            total += billing.getConsultFee();
        }

        return total;
    }

    /**
     * Calculates total insurance deductions.
     */
    public double getTotalInsuranceDeduction() {
        double total = 0.0;

        for (Billing billing : repository.getAll()) {
            total += billing.getInsuranceDeduction();
        }

        return total;
    }

    /**
     * Calculates total revenue based on the final amount
     * actually paid by patients.
     */
    public double getTotalRevenue() {
        double total = 0.0;

        for (Billing billing : repository.getAll()) {
            total += billing.getFinalAmount();
        }

        return total;
    }

    /**
     * Returns the total number of bills.
     */
    public int getTotalBillCount() {
        return repository.getAll().size();
    }
}