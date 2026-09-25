package admin.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import admin.model.Facility;
import admin.model.FacilityType;
import admin.repository.FacilityRepository;
import common.constants.FileConstants;
import common.session.SessionManager;

class FacilityManagementConstructionTest {

    @BeforeEach
    void seedOneOfEach() throws IOException {
        Path file = Path.of(FileConstants.FACILITIES_FILE);
        Files.createDirectories(file.getParent());
        Files.deleteIfExists(file);
        SessionManager.setCurrentUser(new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN"));
        FacilityRepository repository = new FacilityRepository();
        repository.addFacility(new Facility("CR001", FacilityType.CONSULTATION_ROOM, "Room 1A", "AVAILABLE"));
        repository.addFacility(new Facility("L001", FacilityType.LAB, "Blood Lab", "IN_USE"));
        repository.addFacility(new Facility("XR001", FacilityType.XRAY_ROOM, "X-Ray 1", "MAINTENANCE"));
    }

    @Test
    void oneScreenBuildsForEachFacilityTypeWithoutOpeningAWindow() {
        for (FacilityType type : FacilityType.values()) {
            FacilityManagement screen = new FacilityManagement(type);
            assertTrue(screen.getComponentCount() > 0, type + " screen is empty");
        }
    }
}
