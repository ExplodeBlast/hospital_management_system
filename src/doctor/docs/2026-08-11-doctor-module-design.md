# Doctor Module Design

## Scope

Implement only the core Doctor-role requirements:

- View the logged-in doctor's appointments.
- Record patient vital signs.
- Record diagnosis and consultation notes.
- Record lab-test requests.
- Record X-ray or specialised-imaging requests.
- Create digital prescriptions linked to a medical record.

Profile editing is already supplied by the shared dashboard. Medicine inventory,
reports, appointment creation or status changes, notifications, and changes to
other members' modules are outside scope.

## Ownership Boundary

Production changes are limited to:

- `src/doctor/`
- `src/medicalrecord/`
- `src/prescription/`

Tests are limited to the matching module folders beneath `test/`. Existing
models may be extended without changing their persisted column layouts. No
shared constants, shared data registration, authentication, patient,
appointment, admin, manager, billing, report, or inventory files will be
modified.

## Architecture

The implementation follows the project's required layered flow:

```text
Swing UI -> Service -> Repository -> TXT file
```

Repositories perform parsing and text-file operations only. Services apply
validation, logged-in-doctor restrictions, searching, and creation rules. Swing
classes collect input, invoke services, and display results without directly
reading or writing files.

Because the appointment module does not yet expose a repository or service, the
Doctor module will contain a read-only appointment repository. It will reuse the
existing `Appointment` model and read `appointments.txt`, but it will never add,
edit, delete, or change appointment status.

## Components

### Doctor appointments

`DoctorAppointmentRepository` reads valid appointment rows.
`DoctorAppointmentService` returns only appointments whose `doctorId` matches
the logged-in Doctor. Cancelled appointments remain visible for history but
cannot start a consultation.

### Medical records

`MedicalRecordRepository` creates, reads, and updates medical records using the
existing `MedicalRecord` line format. `MedicalRecordService` validates required
fields, generates record IDs, and ensures records created through the Doctor UI
always use the logged-in Doctor's ID.

Vital signs remain a readable structured string inside the existing
`vitalSigns` field. Lab and imaging requests remain text inside their existing
fields. This avoids changing the shared schema and keeps the implementation
proportional to the coursework.

### Prescriptions

`PrescriptionRepository` stores and retrieves prescriptions using the existing
`Prescription` model. `PrescriptionService` validates medicine, dosage, and
duration and verifies that the target medical record belongs to the logged-in
Doctor. Each medicine is stored as a separate prescription linked by
`recordId`.

The dedicated prescription file is the authoritative source for prescription
details. The medical record's existing `prescription` text column remains empty
to avoid storing conflicting copies.

### Doctor dashboard

The dashboard uses card-based pages consistent with `BaseDashboard`:

- Home
- My Appointments
- Consultation
- Medical History

The appointments page supports selection and refresh. Starting a consultation
copies the patient and appointment context into the consultation form. The
consultation form saves the medical record first, then any entered prescription
items. The history page displays records created by the logged-in Doctor and the
prescriptions linked to the selected record.

## Validation and Error Handling

- Required clinical fields are trimmed and checked before saving.
- Delimiter and line-break safety is provided by the existing `FileManager`.
- Invalid or corrupted rows are ignored rather than crashing the dashboard.
- A Doctor cannot create records or prescriptions under another Doctor's ID.
- A cancelled appointment cannot start a consultation.
- Repository failures are converted into user-friendly messages at the UI.
- No appointment data is modified by the Doctor module.

## Testing

Functional tests use the existing sandbox text-file approach and real
repositories and services. Tests cover:

- Returning only the logged-in Doctor's appointments.
- Rejecting a cancelled appointment for consultation.
- Creating and retrieving a valid medical record.
- Rejecting missing required clinical data.
- Returning only the logged-in Doctor's medical records.
- Creating prescriptions linked to an owned medical record.
- Rejecting prescriptions for a record owned by another Doctor.
- Rejecting invalid prescription fields.

The full source tree must continue compiling after every implementation stage.

## Coursework Fit

The design uses Java Swing, text-file storage, inheritance through `Doctor`
extending `User`, encapsulated model fields, service-layer abstraction, and
role-specific polymorphism through the dashboard title and dashboard routing.
It introduces no database, external dependency, or enterprise framework.
