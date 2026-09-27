package admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import admin.model.Insurance;
import admin.model.Medicine;
import admin.repository.InsuranceRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;
import patient.model.Patient;
import prescription.model.Prescription;
import prescription.repository.PrescriptionRepository;

class MedicineServiceFunctionalTest {

    private final MedicineService service = new MedicineService();
    private final AdminStaff admin = new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN");

    @BeforeEach
    void resetFiles() throws IOException {
        Files.createDirectories(Path.of(FileConstants.MEDICINES_FILE).getParent());
        Files.deleteIfExists(Path.of(FileConstants.MEDICINES_FILE));
        Files.deleteIfExists(Path.of(FileConstants.INSURANCE_FILE));
        Files.deleteIfExists(Path.of(FileConstants.PRESCRIPTIONS_FILE));
        SessionManager.setCurrentUser(admin);
    }

    @AfterEach
    void logout() {
        SessionManager.logout();
    }

    @Test
    void anAdminCanAddEditAndDeleteAMedicine() {
        Medicine added = service.addMedicine(" Paracetamol 500mg ", "5.50");

        assertEquals("M001", added.getMedicineId());
        assertEquals("Paracetamol 500mg", added.getName());
        assertEquals(5.5, added.getPrice());

        assertTrue(service.updateMedicine("M001", "Paracetamol 500mg", "6.00"));
        assertEquals(6.0, service.getMedicine("M001").getPrice());

        assertTrue(service.deleteMedicines(new String[]{"M001"}));
        assertNull(service.getMedicine("M001"));
    }

    @Test
    void theNameIsRequiredAndUniqueAndThePriceMustBeAboveZero() {
        service.addMedicine("Paracetamol 500mg", "5.50");

        assertThrows(IllegalArgumentException.class, () -> service.addMedicine(" ", "5"));
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine("Ibuprofen", ""));
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine("Ibuprofen", "abc"));
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine("Ibuprofen", "0"));
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine("Ibuprofen", "-2"));
        assertThrows(IllegalArgumentException.class, () -> service.addMedicine(" PARACETAMOL 500MG", "4"));
        assertEquals(1, service.getAllMedicines().size());
    }

    @Test
    void anEditMustChangeSomethingAndCannotTakeAnotherMedicinesName() {
        service.addMedicine("Paracetamol 500mg", "5.50");
        service.addMedicine("Ibuprofen 400mg", "8");

        assertThrows(IllegalArgumentException.class, () -> service.updateMedicine("M002", "Ibuprofen 400mg", "8.0"));
        assertThrows(IllegalArgumentException.class, () -> service.updateMedicine("M002", "paracetamol 500mg", "8"));
        assertThrows(IllegalArgumentException.class, () -> service.updateMedicine("M009", "Aspirin", "3"));
        assertTrue(service.updateMedicine("M002", "IBUPROFEN 400mg", "8"), "A medicine may change the case of its own name");
    }

    @Test
    void aMedicineAnInsurancePlanCoversOrThatWasPrescribedCannotBeDeleted() {
        service.addMedicine("Paracetamol 500mg", "5.50");
        service.addMedicine("Loratadine 10mg", "12");
        service.addMedicine("Ibuprofen 400mg", "8");
        new InsuranceRepository().addInsurance(new Insurance("I001", "Basic", 30.0, List.of("M001")));
        new PrescriptionRepository().save(new Prescription("PR001", "MR001", "Loratadine 10mg", "1 tablet", "5 days", "", "M002"));

        assertThrows(IllegalArgumentException.class, () -> service.deleteMedicines(new String[]{"M003", "M001"}));
        assertThrows(IllegalArgumentException.class, () -> service.deleteMedicines(new String[]{"M002"}));
        assertNotNull(service.getMedicine("M003"), "A refused delete removes nothing");

        assertTrue(service.deleteMedicines(new String[]{"M003"}));
        assertEquals(2, service.getAllMedicines().size());
    }

    @Test
    void doctorsCanReadTheListButOnlyAdminsCanChangeIt() {
        service.addMedicine("Paracetamol 500mg", "5.50");

        SessionManager.setCurrentUser(new Doctor("U002", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR"));
        assertEquals(1, service.getAllMedicines().size());
        assertThrows(SecurityException.class, () -> service.addMedicine("Ibuprofen", "8"));
        assertThrows(SecurityException.class, () -> service.updateMedicine("M001", "Paracetamol", "5"));
        assertThrows(SecurityException.class, () -> service.deleteMedicines(new String[]{"M001"}));

        SessionManager.setCurrentUser(new Patient("U003", "ali", "x", "Ali", "M", "0123456789", "ali@example.com", "PATIENT"));
        assertThrows(SecurityException.class, () -> service.getAllMedicines());
    }

    @Test
    void aMedicineSurvivesARoundTripThroughItsLine() {
        Medicine medicine = new Medicine("M001", "Cough syrup | 100ml", 9.9);

        Medicine loaded = Medicine.fromLine(medicine.toLine());

        assertEquals("M001", loaded.getMedicineId());
        assertEquals("Cough syrup | 100ml", loaded.getName());
        assertEquals(9.9, loaded.getPrice());
        assertNull(Medicine.fromLine("M001|Paracetamol|cheap"));
    }
}
