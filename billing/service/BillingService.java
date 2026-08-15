package billing.service;

import billing.model.Billing;
import billing.repository.BillingRepository;

import java.util.List;

/**
 * Service responsible for billing-related operations
 * and revenue calculations.
 */
public class BillingService {

    private final BillingRepository repository;

    public BillingService(BillingRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException(
                    "Billing repository cannot be null."
            );
        }

        this.repository = repository;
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