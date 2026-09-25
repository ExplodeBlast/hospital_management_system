package admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import admin.model.ConsultationRate;
import admin.repository.ConsultationRateRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import shared.repository.UserRepository;

class ConsultationRateServiceFunctionalTest {

    private final ConsultationRateService service = new ConsultationRateService();

    @BeforeEach
    void seed() throws IOException {
        Files.createDirectories(Path.of(FileConstants.USERS_FILE).getParent());
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.CONSULTATION_RATES_FILE));
        new UserRepository().addUser(new Doctor("U002", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR"));
        SessionManager.setCurrentUser(new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN"));
    }

    @Test
    void aRateNeedsADoctorAndAValidAmount() {
        assertThrows(IllegalArgumentException.class, () -> service.addRate("U002", "-5"));
        assertThrows(IllegalArgumentException.class, () -> service.addRate("U002", ""));
        assertThrows(IllegalArgumentException.class, () -> service.addRate("U001", "50"));

        assertTrue(service.addRate("U002", "80"));
        assertThrows(IllegalArgumentException.class, () -> service.addRate("U002", "90"), "One rate per doctor");
        assertEquals(80.0, service.getRate("U002").getAmount());
    }

    @Test
    void anExistingDoctorsRateCannotBeDeletedButAnOrphanedOneCan() {
        service.addRate("U002", "80");
        new ConsultationRateRepository().add(new ConsultationRate("U050", 60));

        assertThrows(IllegalArgumentException.class, () -> service.deleteRates(new String[]{"U050", "U002"}));
        assertEquals(2, service.getAllRates().size());

        assertTrue(service.deleteRates(new String[]{"U050"}));
        assertEquals(1, service.getAllRates().size());
    }

    @Test
    void deletingAMissingRateNamesTheDoctorId() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.deleteRates(new String[]{"U050"}));

        assertTrue(e.getMessage().contains("U050"));
    }
}
