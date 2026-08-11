# Doctor Module Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver the required Doctor workflow for viewing appointments, recording consultations and vital signs, issuing test requests, and creating prescriptions.

**Architecture:** Swing pages call Doctor-owned services, services enforce validation and access rules, and repositories exclusively read or write the existing pipe-delimited TXT files. Appointment access is read-only and uses the existing `Appointment` model; medical records and prescriptions use their existing models and schemas.

**Tech Stack:** Java 17+, Java Swing/AWT, JUnit 5 functional tests, existing `FileManager`, `CreateNewID`, models, and TXT storage.

## Global Constraints

- Modify production code only under `src/doctor`, `src/medicalrecord`, and `src/prescription`.
- Modify tests only under matching Doctor-owned folders beneath `test`.
- Do not modify appointment data or another member's source files.
- Do not change any existing persisted column layout.
- Do not add a database, external dependency, inventory feature, report, or notification feature.
- Keep business rules out of Swing classes.

---

### Task 1: Read-only Doctor appointment access

**Files:**
- Create: `src/doctor/repository/DoctorAppointmentRepository.java`
- Create: `src/doctor/service/DoctorAppointmentService.java`
- Test: `test/doctor/service/DoctorAppointmentServiceFunctionalTest.java`

**Interfaces:**
- Consumes: `Appointment.fromLine(String)`, `FileConstants.APPOINTMENTS_FILE`, `FileManager.readLines(String)`.
- Produces: `List<Appointment> getAppointmentsForDoctor(String doctorId)` and `boolean canStartConsultation(Appointment appointment)`.

- [ ] **Step 1: Write failing functional tests**

```java
@Test
void doctorOnlySeesOwnAppointments() {
    Files.write(APPOINTMENTS_FILE, List.of(
        "A001|P001|U001|2026-08-12|09:00|BOOKED",
        "A002|P002|U002|2026-08-12|10:00|BOOKED"));
    List<Appointment> result = service.getAppointmentsForDoctor("U001");
    assertEquals(1, result.size());
    assertEquals("A001", result.get(0).getAppointmentId());
}

@Test
void cancelledAppointmentCannotStartConsultation() {
    Appointment cancelled = new Appointment("A001", "P001", "U001",
        "2026-08-12", "09:00", "CANCELLED");
    assertFalse(service.canStartConsultation(cancelled));
}
```

- [ ] **Step 2: Compile and run the test to verify RED**

Run the project test compilation and the Doctor appointment test. Expected:
compilation failure because the repository/service APIs do not exist.

- [ ] **Step 3: Implement the minimal repository and service**

```java
public List<Appointment> findByDoctorId(String doctorId)
public List<Appointment> getAppointmentsForDoctor(String doctorId)
public boolean canStartConsultation(Appointment appointment)
```

The repository skips malformed rows. The service rejects blank Doctor IDs and
returns only exact Doctor-ID matches. Consultation is allowed only for `BOOKED`
or `RESCHEDULED` appointments.

- [ ] **Step 4: Run the focused test and full existing suite to verify GREEN**

- [ ] **Step 5: Commit only Task 1 files**

```text
feat: add read-only doctor appointment access
```

### Task 2: Medical-record persistence and Doctor rules

**Files:**
- Create: `src/medicalrecord/repository/MedicalRecordRepository.java`
- Create: `src/medicalrecord/service/MedicalRecordService.java`
- Test: `test/medicalrecord/service/MedicalRecordServiceFunctionalTest.java`

**Interfaces:**
- Consumes: existing `MedicalRecord`, `FileConstants.MEDICAL_RECORDS_FILE`, `CreateNewID.newID`.
- Produces:
  - `MedicalRecord createRecord(String patientId, String doctorId, String visitDate, String vitalSigns, String diagnosis, String consultNotes, String labRequests, String imagingRequests)`
  - `List<MedicalRecord> getRecordsForDoctor(String doctorId)`
  - `MedicalRecord findById(String recordId)`

- [ ] **Step 1: Write failing functional tests**

```java
@Test
void createsAndReloadsAValidRecord() {
    MedicalRecord saved = service.createRecord("P001", "U001", "2026-08-12",
        "BP 120/80; pulse 72", "Migraine", "Rest and monitor", "Blood test", "None");
    assertEquals("MR001", saved.getRecordId());
    assertEquals("U001", service.findById(saved.getRecordId()).getDoctorId());
}

@Test
void rejectsMissingRequiredClinicalData() {
    assertThrows(IllegalArgumentException.class, () ->
        service.createRecord("P001", "U001", "2026-08-12", "", "", "", "", ""));
}

@Test
void doctorHistoryDoesNotLeakAnotherDoctorsRecords() {
    service.createRecord("P001", "U001", "2026-08-12", "Normal", "Flu", "Rest", "", "");
    service.createRecord("P002", "U002", "2026-08-12", "Normal", "Cold", "Rest", "", "");
    assertEquals(1, service.getRecordsForDoctor("U001").size());
}
```

- [ ] **Step 2: Run the focused test to verify RED because the APIs are missing**

- [ ] **Step 3: Implement repository operations**

```java
public boolean save(MedicalRecord record)
public List<MedicalRecord> findAll()
public List<MedicalRecord> findByDoctorId(String doctorId)
public MedicalRecord findById(String recordId)
```

- [ ] **Step 4: Implement service validation and creation**

Require patient ID, Doctor ID, valid ISO date, vital signs, diagnosis, and
consultation notes. Lab and imaging requests may be empty. Generate IDs with
prefix `MR`; save an empty prescription summary column.

- [ ] **Step 5: Run focused and full tests to verify GREEN**

- [ ] **Step 6: Commit only Task 2 files**

```text
feat: add doctor medical record workflow
```

### Task 3: Prescription persistence and ownership enforcement

**Files:**
- Create: `src/prescription/repository/PrescriptionRepository.java`
- Create: `src/prescription/service/PrescriptionService.java`
- Test: `test/prescription/service/PrescriptionServiceFunctionalTest.java`

**Interfaces:**
- Consumes: existing `Prescription`, `MedicalRecordService.findById`, `FileConstants.PRESCRIPTIONS_FILE`, `CreateNewID.newID`.
- Produces:
  - `Prescription createPrescription(String doctorId, String recordId, String medicine, String dosage, String duration, String notes)`
  - `List<Prescription> getPrescriptionsForRecord(String doctorId, String recordId)`

- [ ] **Step 1: Write failing functional tests**

```java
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
}
```

- [ ] **Step 2: Run the focused test to verify RED because APIs are missing**

- [ ] **Step 3: Implement repository operations**

```java
public boolean save(Prescription prescription)
public List<Prescription> findByRecordId(String recordId)
```

- [ ] **Step 4: Implement service validation and access checks**

Medicine, dosage, and duration are required. The medical record must exist and
its Doctor ID must equal the supplied logged-in Doctor ID. Generate IDs with
prefix `PR`.

- [ ] **Step 5: Run focused and full tests to verify GREEN**

- [ ] **Step 6: Commit only Task 3 files**

```text
feat: add doctor prescription workflow
```

### Task 4: Doctor Swing workflow

**Files:**
- Create: `src/doctor/ui/DoctorHomePanel.java`
- Create: `src/doctor/ui/DoctorAppointmentsPanel.java`
- Create: `src/doctor/ui/DoctorConsultationPanel.java`
- Create: `src/doctor/ui/DoctorHistoryPanel.java`
- Modify: `src/doctor/ui/DoctorDashboard.java`
- Test: `test/doctor/ui/DoctorDashboardConstructionTest.java`

**Interfaces:**
- Consumes: the three services delivered by Tasks 1-3 and `BaseDashboard.addPage/showPage`.
- Produces: a navigable Doctor dashboard whose clinical actions call services only.

- [ ] **Step 1: Write a failing headless-safe construction test**

Test the panel classes rather than showing a `JFrame`: construct each panel for
a Doctor user and assert that its navigation/action controls and tables are
created. Expected RED: panel classes do not exist.

- [ ] **Step 2: Run the focused test to verify RED**

- [ ] **Step 3: Build the navigation and Home panel**

Create dashboard buttons for Home, My Appointments, Consultation, and Medical
History. Do not duplicate the shared Profile, Notifications, or Logout buttons.

- [ ] **Step 4: Build the appointments panel**

Display appointment ID, patient ID, date, time, and status in a non-editable
table. Refresh through `DoctorAppointmentService`. Starting a consultation is
disabled for cancelled or completed appointments and passes the selected
patient/date to the consultation panel without modifying the appointment.

- [ ] **Step 5: Build the consultation panel**

Collect patient ID, visit date, vital signs, diagnosis, notes, lab request, and
imaging request. Save through `MedicalRecordService`; then save an optional
medicine/dosage/duration/instructions set through `PrescriptionService`. Clear
the form only after all requested saves succeed.

- [ ] **Step 6: Build the history panel**

Display only the logged-in Doctor's records. Selecting a record loads all
prescriptions linked to it through the ownership-checking service.

- [ ] **Step 7: Run UI construction, service, and full tests to verify GREEN**

- [ ] **Step 8: Compile all production sources with the repository's JDK**

Expected: exit code 0 with no compiler errors.

- [ ] **Step 9: Commit only Task 4 files**

```text
feat: complete doctor dashboard workflow
```

### Task 5: Final scope and quality verification

**Files:** No new production files.

- [ ] **Step 1: Confirm changed paths remain within the approved ownership boundary**

Run `git diff --name-only origin/master...HEAD` and verify every implementation
path belongs to Doctor-owned production/test folders.

- [ ] **Step 2: Run all functional tests and production compilation from a clean temporary output directory**

- [ ] **Step 3: Run `git diff --check` and inspect the final diff for duplicate storage, UI business logic, appointment writes, and unrelated features**

- [ ] **Step 4: Record final verification evidence and leave the branch ready for user review**
