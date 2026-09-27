package billing.repository;

import billing.model.Billing;
import common.utils.FileManager;

import java.util.ArrayList;
import java.util.List;

public class BillingRepository {

    private static final String FILE_PATH = "data/billing.txt";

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