package admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.AdminStaff;
import admin.model.Facility;
import admin.model.FacilityType;
import admin.model.Insurance;
import admin.model.Medicine;
import admin.repository.MedicineRepository;
import admin.model.Ward;
import common.constants.FileConstants;
import common.session.SessionManager;
import doctor.model.Doctor;

class WardInsuranceFacilityServiceFunctionalTest {

    @BeforeEach
    void reset() throws IOException {
        Files.createDirectories(Path.of(FileConstants.WARDS_FILE).getParent());
        Files.deleteIfExists(Path.of(FileConstants.WARDS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.INSURANCE_FILE));
        Files.deleteIfExists(Path.of(FileConstants.FACILITIES_FILE));
        Files.deleteIfExists(Path.of(FileConstants.MEDICINES_FILE));
        SessionManager.setCurrentUser(new AdminStaff("U001", "admin", "x", "Admin", "M", "0123456789", "admin@example.com", "ADMIN"));
    }

    @Test
    void wardRulesAreCheckedByTheService() {
        WardService wards = new WardService();

        assertThrows(IllegalArgumentException.class, () -> wards.addWard("", "10", "0"));
        assertThrows(IllegalArgumentException.class, () -> wards.addWard("Ward A", "ten", "0"));
        assertThrows(IllegalArgumentException.class, () -> wards.addWard("Ward A", "10", "-1"));
        assertThrows(IllegalArgumentException.class, () -> wards.addWard("Ward A", "10", "11"));

        Ward ward = wards.addWard("Ward A", "10", "4");
        assertNotNull(ward);
        assertThrows(IllegalArgumentException.class, () -> wards.updateWard(ward.getWardId(), "Ward A", "10", "4"),
                "Saving with no changes is reported");
        assertTrue(wards.updateWard(ward.getWardId(), "Ward A", "12", "4"));
        assertEquals(12, wards.getWard(ward.getWardId()).getCapacity());
    }

    @Test
    void insuranceCoverageMustBeANonNegativeNumber() {
        InsuranceService insurance = new InsuranceService();

        assertThrows(IllegalArgumentException.class, () -> insurance.addPlan("Basic", "-1", List.of()));
        assertThrows(IllegalArgumentException.class, () -> insurance.addPlan(" ", "100", List.of()));
        assertNotNull(insurance.addPlan("Basic", "100", List.of()));
        assertEquals(1, insurance.getAllPlans().size());
    }

    @Test
    void aPlanCoversOnlyMedicinesFromTheList() {
        InsuranceService insurance = new InsuranceService();
        MedicineRepository medicines = new MedicineRepository();
        medicines.addMedicine(new Medicine("M001", "Paracetamol 500mg", 5.5));
        medicines.addMedicine(new Medicine("M002", "Loratadine 10mg", 12.0));

        assertThrows(IllegalArgumentException.class, () -> insurance.addPlan("Basic", "30", List.of("M009")));
        Insurance plan = insurance.addPlan("Basic", "30", List.of("M001"));
        assertEquals(List.of("M001"), insurance.getPlan(plan.getInsuranceId()).getMedicineIds());

        assertThrows(IllegalArgumentException.class,
                () -> insurance.updatePlan(plan.getInsuranceId(), "Basic", "30.0", List.of("M001")),
                "Saving with no changes is reported");
        assertTrue(insurance.updatePlan(plan.getInsuranceId(), "Basic", "30", List.of("M001", "M002")));
        assertEquals(List.of("M001", "M002"), insurance.getPlan(plan.getInsuranceId()).getMedicineIds());
        assertTrue(insurance.updatePlan(plan.getInsuranceId(), "Basic", "30", List.of()));
        assertTrue(insurance.getPlan(plan.getInsuranceId()).getMedicineIds().isEmpty());
    }

    @Test
    void facilitiesAreKeptApartByType() {
        FacilityService facilities = new FacilityService();

        Facility lab = facilities.addFacility(FacilityType.LAB, "Blood Lab", "AVAILABLE");
        facilities.addFacility(FacilityType.XRAY_ROOM, "X-Ray 1", "IN_USE");
        assertThrows(IllegalArgumentException.class, () -> facilities.addFacility(FacilityType.LAB, "Bad", "BROKEN"));

        assertEquals(1, facilities.getFacilities(FacilityType.LAB).size());
        assertTrue(facilities.deleteFacilities(new String[]{lab.getFacilityId()}));
        assertTrue(facilities.getFacilities(FacilityType.LAB).isEmpty());
    }

    @Test
    void theseScreensAreForAdminsOnly() {
        SessionManager.setCurrentUser(new Doctor("U002", "drtan", "x", "Dr Tan", "M", "0123456789", "tan@example.com", "DOCTOR"));

        assertThrows(SecurityException.class, () -> new WardService().getAllWards());
        assertThrows(SecurityException.class, () -> new InsuranceService().addPlan("Basic", "100", List.of()));
        assertThrows(SecurityException.class, () -> new FacilityService().getFacilities(FacilityType.LAB));
    }
}
