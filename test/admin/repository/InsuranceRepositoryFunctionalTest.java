package admin.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Insurance;
import common.constants.FileConstants;

/**
 * Functional tests: drive the real InsuranceRepository against the real
 * insurance.txt. No mocks - runs against data/insurance.txt under
 * test-sandbox/.
 */
class InsuranceRepositoryFunctionalTest {

    private static final Path INSURANCE_FILE = Path.of(FileConstants.INSURANCE_FILE);
    private final InsuranceRepository repository = new InsuranceRepository();

    @BeforeEach
    void resetInsuranceFile() throws IOException {
        Files.deleteIfExists(INSURANCE_FILE);
    }

    @Test
    void findAllOnAMissingFileReturnsAnEmptyListInsteadOfThrowing() {
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void anInsurancePlanAddedCanBeFoundById() {
        repository.addInsurance(new Insurance("I001", "Basic Plan", 5000.0));

        Insurance found = repository.findById("I001");

        assertEquals("Basic Plan", found.getName());
        assertEquals(5000.0, found.getCoverage());
    }

    @Test
    void findByIdReturnsNullWhenNoSuchPlan() {
        assertNull(repository.findById("I999"));
    }

    @Test
    void updatingAPlanChangesItsFieldsButKeepsItsId() {
        repository.addInsurance(new Insurance("I001", "Basic Plan", 5000.0));
        Insurance toUpdate = repository.findById("I001");
        toUpdate.setCoverage(7500.0);

        boolean updated = repository.updateInsurance(toUpdate);

        assertTrue(updated);
        assertEquals(7500.0, repository.findById("I001").getCoverage());
    }

    @Test
    void updateInsuranceReturnsFalseWhenNoSuchPlan() {
        assertFalse(repository.updateInsurance(new Insurance("I999", "Ghost Plan", 0.0)));
    }

    @Test
    void thePlansCoveredMedicinesAreSavedAndLoadedBack() {
        repository.addInsurance(new Insurance("I001", "Premium Plan", 100.0, List.of("M001", "M003")));
        repository.addInsurance(new Insurance("I002", "Basic Plan", 30.0));

        assertEquals(List.of("M001", "M003"), repository.findById("I001").getMedicineIds());
        assertTrue(repository.findById("I002").getMedicineIds().isEmpty());
        assertEquals("I001|Premium Plan|100.0|M001;M003", new Insurance("I001", "Premium Plan", 100.0, List.of("M001", "M003")).toLine());
        assertEquals("I002|Basic Plan|30.0|", Insurance.fromLine("I002|Basic Plan|30.0|").toLine());
    }

    @Test
    void deleteInsuranceRemovesIt() {
        repository.addInsurance(new Insurance("I001", "Basic Plan", 5000.0));

        boolean deleted = repository.deleteInsurance("I001");

        assertTrue(deleted);
        assertNull(repository.findById("I001"));
    }

    @Test
    void deleteInsuranceReturnsFalseWhenNoSuchPlan() {
        assertFalse(repository.deleteInsurance("I999"));
    }
}
