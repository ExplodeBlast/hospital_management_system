package billing.repository;

import billing.model.Billing;
import common.utils.FileManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository responsible for reading and writing Billing records
 * to the billing.txt text file.
 */
public class BillingRepository {

    private static final String FILE_PATH = "data/billing.txt";

    /**
     * Returns all billing records stored in billing.txt.
     */
    public List<Billing> getAll() {
        List<Billing> billings = new ArrayList<>();

        List<String> lines = FileManager.readLines(FILE_PATH);

        for (String line : lines) {
            if (line == null || line.trim().isEmpty()) {
                continue;
            }

            Billing billing = Billing.fromLine(line);

            if (billing != null) {
                billings.add(billing);
            }
        }

        return billings;
    }

    /**
     * Finds a billing record by its bill ID.
     */
    public Billing findById(String billId) {
        if (billId == null) {
            return null;
        }

        for (Billing billing : getAll()) {
            if (billId.equals(billing.getBillId())) {
                return billing;
            }
        }

        return null;
    }

    /**
     * Adds a new billing record.
     */
    public void add(Billing billing) {
        if (billing == null) {
            throw new IllegalArgumentException("Billing cannot be null.");
        }

        if (findById(billing.getBillId()) != null) {
            throw new IllegalArgumentException(
                    "Billing ID already exists: " + billing.getBillId()
            );
        }

        boolean saved = FileManager.addLine(FILE_PATH, billing.toLine());
        if (!saved) {
            throw new IllegalArgumentException("Failed to save billing record.");
        }
    }

    /**
     * Updates an existing billing record.
     * FileManager.editLine matches on the exact OLD line, so we look the
     * record up first to get its exact stored line before replacing it.
     */
    public void update(Billing updatedBilling) {
        if (updatedBilling == null) {
            throw new IllegalArgumentException("Billing cannot be null.");
        }

        Billing existing = findById(updatedBilling.getBillId());
        if (existing == null) {
            throw new IllegalArgumentException(
                    "Billing record not found: " + updatedBilling.getBillId()
            );
        }

        boolean edited = FileManager.editLine(FILE_PATH, existing.toLine(), updatedBilling.toLine());
        if (!edited) {
            throw new IllegalArgumentException("Failed to update billing record.");
        }
    }

    /**
     * Deletes a billing record by ID.
     * FileManager.deleteLine matches on exact line text, so we look the
     * record up first to get its exact stored line.
     */
    public void delete(String billId) {
        Billing existing = findById(billId);
        if (existing == null) {
            throw new IllegalArgumentException(
                    "Billing record not found: " + billId
            );
        }

        boolean deleted = FileManager.deleteLine(FILE_PATH, existing.toLine());
        if (!deleted) {
            throw new IllegalArgumentException(
                    "Billing record not found: " + billId
            );
        }
    }
}