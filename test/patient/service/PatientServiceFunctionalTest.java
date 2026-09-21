package patient.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import common.constants.FileConstants;
import medicalrecord.model.MedicalRecord;
import medicalrecord.service.MedicalRecordService;
import prescription.model.Prescription;
import prescription.service.PrescriptionService;

class PatientServiceFunctionalTest {
    private final PatientService patients = new PatientService();
    private final MedicalRecordService records = new MedicalRecordService();
    private final PrescriptionService prescriptions = new PrescriptionService();

    @BeforeEach
    void resetFiles() throws IOException {
        Path recordsFile = Path.of(FileConstants.MEDICAL_RECORDS_FILE);
        Files.createDirectories(recordsFile.getParent());
        Files.deleteIfExists(recordsFile);
        Files.deleteIfExists(Path.of(FileConstants.PRESCRIPTIONS_FILE));
    }

    @Test
    void medicalHistoryShowsOnlyThisPatientsRecords() {
        records.createRecord("P001", "U001", "2026-08-12", "Normal", "Flu", "Rest", "", "");
        records.createRecord("P002", "U001", "2026-08-12", "Normal", "Cold", "Fluids", "", "");
        records.createRecord("P001", "U002", "2026-08-20", "High BP", "Hypertension", "Monitor", "Blood test", "");

        List<MedicalRecord> history = patients.getMedicalHistory("P001");

        assertEquals(2, history.size());
        assertEquals("Flu", history.get(0).getDiagnosis());
        assertEquals("Hypertension", history.get(1).getDiagnosis());
    }

    @Test
    void prescriptionsComeFromAllOfThePatientsRecords() {
        MedicalRecord first = records.createRecord("P001", "U001", "2026-08-12", "Normal", "Flu", "Rest", "", "");
        MedicalRecord second = records.createRecord("P001", "U002", "2026-08-20", "High BP", "Hypertension", "Monitor", "", "");
        MedicalRecord other = records.createRecord("P002", "U001", "2026-08-12", "Normal", "Cold", "Fluids", "", "");
        prescriptions.createPrescription("U001", first.getRecordId(), "Paracetamol", "500 mg", "5 days", "");
        prescriptions.createPrescription("U002", second.getRecordId(), "Amlodipine", "5 mg", "30 days", "Morning");
        prescriptions.createPrescription("U001", other.getRecordId(), "Cough syrup", "10 ml", "3 days", "");

        List<Prescription> mine = patients.getPrescriptions("P001");

        assertEquals(2, mine.size());
        assertEquals("Paracetamol", mine.get(0).getMedicine());
        assertEquals("Amlodipine", mine.get(1).getMedicine());
    }
}
