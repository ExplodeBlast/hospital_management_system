package admin.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.ConsultationRate;
import common.constants.FileConstants;

/**
 * Functional tests: drive the real ConsultationRateRepository against the
 * real consultation_rates.txt. No mocks - runs against
 * data/consultation_rates.txt under test-sandbox/.
 */
class ConsultationRateRepositoryFunctionalTest {

    private static final Path CONSULTATION_RATES_FILE = Path.of(FileConstants.CONSULTATION_RATES_FILE);
    private final ConsultationRateRepository repository = new ConsultationRateRepository();

    @BeforeEach
    void resetConsultationRatesFile() throws IOException {
        Files.deleteIfExists(CONSULTATION_RATES_FILE);
    }

    @Test
    void findAllOnAMissingFileReturnsAnEmptyListInsteadOfThrowing() {
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void aRateAddedCanBeFoundByDoctorId() {
        repository.add(new ConsultationRate("U002", 150.0));

        ConsultationRate found = repository.findByDoctorId("U002");

        assertEquals(150.0, found.getAmount());
    }

    @Test
    void findByDoctorIdReturnsNullWhenNoSuchRate() {
        assertNull(repository.findByDoctorId("U999"));
    }

    @Test
    void updatingARateChangesTheAmountButKeepsTheDoctorId() {
        repository.add(new ConsultationRate("U002", 150.0));
        ConsultationRate toUpdate = repository.findByDoctorId("U002");
        toUpdate.setAmount(200.0);

        boolean updated = repository.update(toUpdate);

        assertTrue(updated);
        assertEquals(200.0, repository.findByDoctorId("U002").getAmount());
    }

    @Test
    void updateReturnsFalseWhenNoSuchRate() {
        assertFalse(repository.update(new ConsultationRate("U999", 0.0)));
    }

    @Test
    void deleteRemovesTheRate() {
        repository.add(new ConsultationRate("U002", 150.0));

        boolean deleted = repository.delete("U002");

        assertTrue(deleted);
        assertNull(repository.findByDoctorId("U002"));
    }

    @Test
    void deleteReturnsFalseWhenNoSuchRate() {
        assertFalse(repository.delete("U999"));
    }
}
