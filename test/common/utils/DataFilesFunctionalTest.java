package common.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import admin.model.Department;
import admin.model.Insurance;
import admin.repository.DepartmentRepository;
import admin.repository.InsuranceRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import prescription.model.Prescription;
import prescription.repository.PrescriptionRepository;
import shared.model.User;
import shared.repository.UserRepository;

/**
 * Functional tests: drive the real DataFiles.ensureAdminUserExists the way
 * Main does on startup, and check the outcome against the real users.txt.
 * No mocks - runs against data/users.txt under test-sandbox/.
 */
class DataFilesFunctionalTest {

    private static final Path USERS_FILE = Path.of(FileConstants.USERS_FILE);
    private static final Path DEPARTMENTS_FILE = Path.of(FileConstants.DEPARTMENTS_FILE);

    @BeforeEach
    void resetUsersFile() throws IOException {
        Files.deleteIfExists(USERS_FILE);
    }

    @BeforeEach
    void resetDepartmentsFile() throws IOException {
        Files.deleteIfExists(DEPARTMENTS_FILE);
    }

    @AfterEach
    void clearWhatThisClassWrote() throws IOException {
        // selfCheck() walks every data file, so leaving rows behind would make
        // an unrelated test class's assertions depend on run order.
        Files.deleteIfExists(USERS_FILE);
        Files.deleteIfExists(DEPARTMENTS_FILE);
    }

    @Test
    void createsTheAdminUserWhenTheUsersFileIsEmpty() {
        boolean ok = DataFiles.ensureAdminUserExists();

        assertTrue(ok, "Creating the admin user for the first time should succeed");
        List<String> lines = FileManager.readLines(FileConstants.USERS_FILE);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).startsWith("U001|admin|"),
                "The admin row should use the same 3-digit ID format as every other generated user ID");
        assertTrue(lines.get(0).endsWith("|ADMIN|true"),
                "The admin row must have the ADMIN role, and admin/admin must be changed at the first login");
    }

    @Test
    void callingItAgainDoesNotCreateASecondAdminRow() {
        DataFiles.ensureAdminUserExists();

        boolean ok = DataFiles.ensureAdminUserExists();

        assertTrue(ok, "Finding an admin that already exists should still report success");
        assertEquals(1, FileManager.readLines(FileConstants.USERS_FILE).size(),
                "The admin user must not be duplicated on a second startup");
    }

    @Test
    void leavesAPreExistingAdminRowUntouched() {
        FileManager.addLine(FileConstants.USERS_FILE,
                "U001|root|somehash|Root Admin|M|0000000000|root@example.com|ADMIN|false");

        boolean ok = DataFiles.ensureAdminUserExists();

        assertTrue(ok);
        List<String> lines = FileManager.readLines(FileConstants.USERS_FILE);
        assertEquals(1, lines.size(), "An existing U001 row must not be duplicated");
        assertEquals("U001|root|somehash|Root Admin|M|0000000000|root@example.com|ADMIN|false", lines.get(0));
    }

    @Test
    void doesNotRecreateTheDefaultAdminWhenAnotherAdminStillExists() {
        FileManager.addLine(FileConstants.USERS_FILE,
                "U007|boss|somehash|Boss|F|0123456789|boss@example.com|ADMIN|false");

        boolean ok = DataFiles.ensureAdminUserExists();

        assertTrue(ok);
        assertEquals(1, FileManager.readLines(FileConstants.USERS_FILE).size(),
                "Deleting U001 must not bring admin/admin back while another admin exists");
    }

    @Test
    void doesNotCreateASecondAdminUsernameWhenAdminIsAlreadyTaken() {
        FileManager.addLine(FileConstants.USERS_FILE,
                "U002|Admin|somehash|Not An Admin|M|0123456789|someone@example.com|PATIENT|false");

        boolean ok = DataFiles.ensureAdminUserExists();

        assertFalse(ok, "With no admin and the username taken, the default admin cannot be created");
        assertEquals(1, FileManager.readLines(FileConstants.USERS_FILE).size());
    }

    @Test
    void migrateBringsADepartmentRowInTheOldThreeColumnFormatBackToLife() {
        // departments.txt was departmentId|name|description before it grew a
        // doctorIds column. Such a row fails every parse, so the department
        // silently disappears from Department Management until it is migrated.
        FileManager.addLine(FileConstants.DEPARTMENTS_FILE, "D001|Cardiology|Heart care");

        boolean migrated = DataFiles.migrate();

        assertTrue(migrated, "Migrating a readable file should succeed");
        assertEquals(List.of("D001|Cardiology|Heart care|"),
                FileManager.readLines(FileConstants.DEPARTMENTS_FILE),
                "The old row should gain the empty doctorIds column");
        Department loaded = new DepartmentRepository().findById("D001");
        assertNotNull(loaded, "The migrated department must load again");
        assertEquals("Cardiology", loaded.getName());
        assertTrue(loaded.getDoctorIds().isEmpty());
    }

    @Test
    void migrateGivesOldBillsABlankDoctorIdNoMedicinesAndNoAppointment() throws IOException {
        Files.deleteIfExists(Path.of(FileConstants.BILLING_FILE));
        FileManager.addLine(FileConstants.BILLING_FILE, "B001|P001|80.0|0.0|80.0");
        FileManager.addLine(FileConstants.BILLING_FILE, "B002|P001|90.0|0.0|90.0|U002");
        FileManager.addLine(FileConstants.BILLING_FILE, "B003|P001|90.0|0.0|95.0|U002|5.0|APT003");

        assertTrue(DataFiles.migrate());
        DataFiles.migrate();

        assertEquals(List.of("B001|P001|80.0|0.0|80.0||0.0|", "B002|P001|90.0|0.0|90.0|U002|0.0|",
                        "B003|P001|90.0|0.0|95.0|U002|5.0|APT003"),
                FileManager.readLines(FileConstants.BILLING_FILE));
        Billing old = new BillingRepository().findById("B001");
        assertNotNull(old, "The migrated bill must load again");
        assertEquals("", old.getDoctorId());
        assertEquals(0.0, old.getMedicineCost());
        assertEquals("", old.getAppointmentId());
        assertTrue(issuesIn(DataFiles.selfCheck(), FileConstants.BILLING_FILE).isEmpty());
    }

    @Test
    void migrateGivesOldInsurancePlansNoCoveredMedicines() throws IOException {
        Files.deleteIfExists(Path.of(FileConstants.INSURANCE_FILE));
        FileManager.addLine(FileConstants.INSURANCE_FILE, "I001|Basic Health Plan|30.0");
        FileManager.addLine(FileConstants.INSURANCE_FILE, "I002|Premium Health Plan|100.0|M001;M002");

        assertTrue(DataFiles.migrate());
        DataFiles.migrate();

        assertEquals(List.of("I001|Basic Health Plan|30.0|", "I002|Premium Health Plan|100.0|M001;M002"),
                FileManager.readLines(FileConstants.INSURANCE_FILE));
        Insurance old = new InsuranceRepository().findById("I001");
        assertNotNull(old, "The migrated plan must load again");
        assertTrue(old.getMedicineIds().isEmpty());
        assertTrue(issuesIn(DataFiles.selfCheck(), FileConstants.INSURANCE_FILE).isEmpty());
    }

    @Test
    void migrateGivesOldPrescriptionsABlankMedicineId() throws IOException {
        Files.deleteIfExists(Path.of(FileConstants.PRESCRIPTIONS_FILE));
        FileManager.addLine(FileConstants.PRESCRIPTIONS_FILE, "PR001|MR001|Paracetamol 500mg|1 tablet|3 days|");

        assertTrue(DataFiles.migrate());
        DataFiles.migrate();

        assertEquals(List.of("PR001|MR001|Paracetamol 500mg|1 tablet|3 days||"),
                FileManager.readLines(FileConstants.PRESCRIPTIONS_FILE));
        List<Prescription> loaded = new PrescriptionRepository().findByRecordId("MR001");
        assertEquals(1, loaded.size(), "The migrated prescription must load again");
        assertEquals("Paracetamol 500mg", loaded.get(0).getMedicine());
        assertEquals("", loaded.get(0).getMedicineId());
        assertTrue(issuesIn(DataFiles.selfCheck(), FileConstants.PRESCRIPTIONS_FILE).isEmpty());
    }

    @Test
    void theMedicineFileIsCreatedOnStartupAndChecked() throws IOException {
        Files.deleteIfExists(Path.of(FileConstants.MEDICINES_FILE));
        assertTrue(List.of(FileConstants.ALL_DATA_FILES).contains(FileConstants.MEDICINES_FILE));

        FileManager.addLine(FileConstants.MEDICINES_FILE, "M001|Paracetamol 500mg|5.5");
        FileManager.addLine(FileConstants.MEDICINES_FILE, "M002|Loratadine 10mg|cheap");
        List<SelfCheckIssue> issues = issuesIn(DataFiles.selfCheck(), FileConstants.MEDICINES_FILE);
        Files.deleteIfExists(Path.of(FileConstants.MEDICINES_FILE));

        assertEquals(1, issues.size());
        assertEquals(2, issues.get(0).getlineNumber());
    }

    @Test
    void migrateGivesAnOldEightColumnUserAFalseMustChangePasswordFlag() {
        FileManager.addLine(FileConstants.USERS_FILE, "U001|admin|somehash|Admin|M|0000000000|admin@gmail.com|ADMIN");

        assertTrue(DataFiles.migrate());
        DataFiles.migrate();

        assertEquals(List.of("U001|admin|somehash|Admin|M|0000000000|admin@gmail.com|ADMIN|false"),
                FileManager.readLines(FileConstants.USERS_FILE));
        User loaded = new UserRepository().findById("U001");
        assertNotNull(loaded, "The migrated user must still be able to log in");
        assertFalse(loaded.isMustChangePassword());
        assertTrue(issuesIn(DataFiles.selfCheck(), FileConstants.USERS_FILE).isEmpty());
    }

    @Test
    void selfCheckFlagsAShiftOrAppointmentTimeThatIsNotHHmm() throws IOException {
        Files.deleteIfExists(Path.of(FileConstants.DOCTOR_SHIFTS_FILE));
        Files.deleteIfExists(Path.of(FileConstants.APPOINTMENTS_FILE));
        FileManager.addLine(FileConstants.DOCTOR_SHIFTS_FILE, "SH001|U002|2030-01-01|09:00|12:00");
        FileManager.addLine(FileConstants.DOCTOR_SHIFTS_FILE, "SH002|U002|2030-01-01|nine|12:00");
        FileManager.addLine(FileConstants.DOCTOR_SHIFTS_FILE, "SH003|U002|someday|13:00|9:00");
        FileManager.addLine(FileConstants.APPOINTMENTS_FILE, "A001|P001|U002|2030-01-01|09:30|BOOKED");
        FileManager.addLine(FileConstants.APPOINTMENTS_FILE, "A002|P001|U002|2030-01-01|24:00|BOOKED");

        List<String> problems = new ArrayList<>();
        for (SelfCheckIssue issue : DataFiles.selfCheck().getIssues()) {
            if (issue.getfilePath().equals(FileConstants.DOCTOR_SHIFTS_FILE)
                    || issue.getfilePath().equals(FileConstants.APPOINTMENTS_FILE)) {
                problems.add(issue.getfilePath() + ":" + issue.getlineNumber() + ":" + issue.getmessage());
            }
        }

        assertEquals(4, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains(FileConstants.APPOINTMENTS_FILE + ":2:"), problems.toString());
        assertTrue(problems.get(1).contains("'nine'"), problems.toString());
    }

    @Test
    void migrateLeavesRowsThatAreAlreadyInTheCurrentFormatUntouched() {
        FileManager.addLine(FileConstants.DEPARTMENTS_FILE, "D001|Cardiology|Heart care|U002");

        DataFiles.migrate();
        DataFiles.migrate(); // running on every startup must stay idempotent

        assertEquals(List.of("D001|Cardiology|Heart care|U002"),
                FileManager.readLines(FileConstants.DEPARTMENTS_FILE));
    }

    @Test
    void migrateDoesNotPadARowThatIsShortForSomeOtherReason() {
        // Only the exact old column count is migrated - anything else is
        // corruption, and padding it would hide it from selfCheck.
        FileManager.addLine(FileConstants.DEPARTMENTS_FILE, "D001|Cardiology");

        DataFiles.migrate();

        assertEquals(List.of("D001|Cardiology"),
                FileManager.readLines(FileConstants.DEPARTMENTS_FILE));
    }

    @Test
    void selfCheckDoesNotFlagARowWhoseLastColumnIsLegitimatelyEmpty() {
        // Department's 4th column (doctorIds) is empty for a department with no
        // doctors assigned yet. String.split without a limit drops that trailing
        // empty field, which used to miscount the row as 3 columns instead of 4
        // and falsely flag it as malformed.
        FileManager.addLine(FileConstants.DEPARTMENTS_FILE, "D001|Cardiology|Heart care|");

        SelfCheckReport report = DataFiles.selfCheck();

        // Scoped to the file this test writes. selfCheck() covers all 13 data
        // files, and asserting on the whole report would fail over rows some
        // other test class happened to leave behind.
        assertTrue(issuesIn(report, FileConstants.DEPARTMENTS_FILE).isEmpty(),
                "A department with no doctors assigned should not be flagged as malformed");
    }

    @Test
    void selfCheckStillFlagsARowWithTheWrongNumberOfColumns() {
        FileManager.addLine(FileConstants.DEPARTMENTS_FILE, "D001|Cardiology");

        SelfCheckReport report = DataFiles.selfCheck();

        List<SelfCheckIssue> issues = issuesIn(report, FileConstants.DEPARTMENTS_FILE);
        assertEquals(1, issues.size());
        assertEquals("expected 4 columns, found 2", issues.get(0).getmessage());
    }

    /** The issues reported against one file, ignoring whatever is in the other 12. */
    private static List<SelfCheckIssue> issuesIn(SelfCheckReport report, String filePath) {
        List<SelfCheckIssue> matching = new ArrayList<>();
        for (SelfCheckIssue issue : report.getIssues()) {
            if (issue.getfilePath().equals(filePath)) {
                matching.add(issue);
            }
        }
        return matching;
    }
}
