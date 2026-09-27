package admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import admin.model.ConsultationRate;
import admin.repository.ConsultationRateRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import notification.model.Notification;
import notification.service.NotificationService;
import shared.repository.UserRepository;

class ConsultationRateServiceFunctionalTest {

    private final ConsultationRateService service = new ConsultationRateService();

    @BeforeEach
    void seed() throws IOException {
        Files.createDirectories(Path.of(FileConstants.USERS_FILE).getParent());
        Files.deleteIfExists(Path.of(FileConstants.USERS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.CONSULTATION_RATES_FILE));
        Files.deleteIfExists(Path.of(FileConstants.NOTIFICATIONS_FILE));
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
    void theDoctorIsToldWhenTheirRateIsSetOrChanged() {
        service.addRate("U002", "80");
        service.updateRate("U002", "95.5");

        assertTrue(new NotificationService().getInbox("U001").isEmpty());
        SessionManager.setCurrentUser(new UserRepository().findById("U002"));
        List<Notification> inbox = new NotificationService().getInbox("U002");
        assertEquals(2, inbox.size());
        assertEquals("BILLING", inbox.get(0).getType());
        assertEquals("Your consultation rate has been set to RM 80.00.", inbox.get(0).getMessage());
        assertEquals("Your consultation rate has changed to RM 95.50.", inbox.get(1).getMessage());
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
