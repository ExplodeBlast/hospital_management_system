package medicalrecord.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import common.constants.FileConstants;
import medicalrecord.model.MedicalRecord;

class MedicalRecordServiceFunctionalTest {
    private static final Path RECORDS_FILE = Path.of(FileConstants.MEDICAL_RECORDS_FILE);
    private final MedicalRecordService service = new MedicalRecordService();

    @BeforeEach
    void resetRecordsFile() throws IOException {
        Files.createDirectories(RECORDS_FILE.getParent());
        Files.deleteIfExists(RECORDS_FILE);
    }

    @Test
    void createsAndReloadsAValidRecord() {
        MedicalRecord saved = service.createRecord("P001", "U001", "2026-08-12",
                "BP 120/80; pulse 72", "Migraine", "Rest and monitor", "Blood test", "None");

        assertEquals("MR001", saved.getRecordId());
        assertEquals("U001", service.findById(saved.getRecordId()).getDoctorId());
        assertEquals("", saved.getPrescription());
    }

    @Test
    void rejectsMissingClinicalDataAndInvalidDate() {
        assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "P001", "U001", "2026-08-12", "", "", "", "", ""));
        assertThrows(IllegalArgumentException.class, () -> service.createRecord(
                "P001", "U001", "12/08/2026", "Normal", "Flu", "Rest", "", ""));
    }

    @Test
    void doctorHistoryDoesNotLeakAnotherDoctorsRecords() {
        service.createRecord("P001", "U001", "2026-08-12", "Normal", "Flu", "Rest", "", "");
        service.createRecord("P002", "U002", "2026-08-12", "Normal", "Cold", "Rest", "", "");

        assertEquals(1, service.getRecordsForDoctor("U001").size());
        assertEquals("P001", service.getRecordsForDoctor("U001").get(0).getPatientId());
        assertNull(service.findById("MR999"));
    }

    @Test
    void simultaneousRecordsReceiveUniqueIds() throws Exception {
        int recordCount = 12;
        ExecutorService executor = Executors.newFixedThreadPool(recordCount);
        CountDownLatch ready = new CountDownLatch(recordCount);
        CountDownLatch start = new CountDownLatch(1);
        Set<String> recordIds = new HashSet<>();

        try {
            List<Future<MedicalRecord>> results = new ArrayList<>();
            for (int i = 0; i < recordCount; i++) {
                int index = i;
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return service.createRecord("P" + index, "U001", "2026-08-12",
                            "Normal", "Flu", "Rest", "", "");
                }));
            }

            ready.await();
            start.countDown();
            for (Future<MedicalRecord> result : results) {
                recordIds.add(result.get().getRecordId());
            }
        } finally {
            executor.shutdownNow();
        }

        assertEquals(recordCount, recordIds.size());
    }

    @Test
    void doctorCanRemoveANewRecordWhenTheConsultationCannotFinish() {
        MedicalRecord saved = service.createRecord("P001", "U001", "2026-08-12",
                "Normal", "Flu", "Rest", "", "");

        service.deleteRecord("U001", saved);

        assertNull(service.findById(saved.getRecordId()));
    }
}
