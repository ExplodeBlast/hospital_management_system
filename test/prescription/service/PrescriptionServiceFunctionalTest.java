package prescription.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import common.constants.FileConstants;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.model.Prescription;

class PrescriptionServiceFunctionalTest {
    private final MedicalRecordService records = new MedicalRecordService();
    private final PrescriptionService prescriptions = new PrescriptionService();

    @BeforeEach
    void resetFiles() throws IOException {
        Path recordsFile = Path.of(FileConstants.MEDICAL_RECORDS_FILE);
        Path prescriptionsFile = Path.of(FileConstants.PRESCRIPTIONS_FILE);
        Files.createDirectories(recordsFile.getParent());
        Files.deleteIfExists(recordsFile);
        Files.deleteIfExists(prescriptionsFile);
    }

    @Test
    void createsPrescriptionForDoctorsOwnRecord() {
        MedicalRecord record = records.createRecord("P001", "U001", "2026-08-12",
                "Normal", "Flu", "Rest", "", "");

        Prescription saved = prescriptions.createPrescription("U001", record.getRecordId(),
                "Paracetamol", "500 mg twice daily", "5 days", "After food");

        assertEquals("PR001", saved.getPrescriptionId());
        assertEquals(1, prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()).size());
    }

    @Test
    void rejectsPrescriptionForAnotherDoctorsRecord() {
        MedicalRecord record = records.createRecord("P001", "U002", "2026-08-12",
                "Normal", "Flu", "Rest", "", "");

        assertThrows(SecurityException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "Paracetamol", "500 mg", "5 days", ""));
        assertThrows(SecurityException.class, () ->
                prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()));
    }

    @Test
    void rejectsMissingMedicineDosageOrDuration() {
        MedicalRecord record = records.createRecord("P001", "U001", "2026-08-12",
                "Normal", "Flu", "Rest", "", "");

        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "", "500 mg", "5 days", ""));
        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "Paracetamol", "", "5 days", ""));
        assertThrows(IllegalArgumentException.class, () -> prescriptions.createPrescription(
                "U001", record.getRecordId(), "Paracetamol", "500 mg", "", ""));
    }

    @Test
    void rejectsIncompleteOptionalPrescriptionBeforeCreatingAMedicalRecord() {
        assertThrows(IllegalArgumentException.class, () -> prescriptions.validateOptionalPrescription(
                "", "500 mg", "5 days", ""));
        assertThrows(IllegalArgumentException.class, () -> prescriptions.validateOptionalPrescription(
                "", "", "", "After food"));
    }

    @Test
    void doctorCanRemoveANewPrescriptionWhenTheConsultationCannotFinish() {
        MedicalRecord record = records.createRecord("P001", "U001", "2026-08-12",
                "Normal", "Flu", "Rest", "", "");
        Prescription saved = prescriptions.createPrescription("U001", record.getRecordId(),
                "Paracetamol", "500 mg", "5 days", "");

        prescriptions.deletePrescription("U001", saved);

        assertEquals(0, prescriptions.getPrescriptionsForRecord("U001", record.getRecordId()).size());
    }
}
