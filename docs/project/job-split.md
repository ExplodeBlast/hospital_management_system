# Job Split

Who owns what, and what's already done.

---

# Working in parallel

**You only edit files under the folders you own.** That one rule is what keeps
four people working at once without merge conflicts — two members never touch the
same file, so there is nothing to conflict.

| Member       | Owns these `src/` folders                              |
| ------------ | ------------------------------------------------------ |
| 1 (Chen)     | `app/` `common/` `shared/` `auth/` `notification/` `audit/` `admin/` |
| 2            | `patient/` `appointment/`                              |
| 3            | `doctor/` `medicalrecord/` `prescription/` `inventory/` |
| 4 (Clovis)   | `manager/` `billing/` `report/`                        |

Every model already lives in its owner's folder — `Appointment` is in
`appointment/model/`, `Billing` is in `billing/model/`, and so on. Nothing needs
moving.

### Shared files — ask Member 1, don't edit

Five files are used by everyone. If two people edit them at once, that's the one
place a conflict can happen, so Member 1 owns them:

| File | You'd want it when… |
| --- | --- |
| `common/constants/FileConstants.java` | You need a new `data/*.txt` path (e.g. Member 3's `medicine_inventory.txt`). |
| `common/utils/DataFiles.java` | You added a new model and its schema needs registering. |
| `app/Main.java` | Startup order needs changing. |
| `auth/ui/LoginFrame.java` | Login needs to route somewhere new. |
| `shared/ui/BaseDashboard.java` | All four dashboards extend it, so a change to the header or its buttons hits everyone. |

Ask; it's a one-line change and takes a minute.

### Model files: layout vs behaviour

The model is in your folder, so **add getters and business methods freely**.

But `COLUMNS`, `fromLine` and `toLine` define the on-disk line format, and
`DataFiles` registers `COLUMNS` as that file's schema — changing a column breaks
the existing `.txt` rows and the startup self-check. **Tell Member 1 before
touching those three.** See [../internals/validation.md](../internals/validation.md).

### What blocks what

Three things must land before anyone can build a screen. Member 1 does these
first, and they are the only real dependency in the project:

1. **Role → dashboard routing**, plus a stub dashboard frame for each of the four
   roles, each created *in its owning member's* `ui/` folder. The moment these
   exist, Members 2–4 own their dashboard file and never wait on Member 1 again.
2. **`UserRepository.updateUser` / `deleteUser`** — every "Edit profile" task and
    Member 1's admin user CRUD need them.
3. **A way to reach `NotificationFrame`** from the dashboard.

**Nobody is idle while that happens.** Repository and service classes depend on
none of it — the models already have `fromLine`/`toLine` and `FileManager` is
finished. Everyone starts on their repository + service on day one and attaches
the UI once the stubs land.

---

# Member 1 (Chen) — System Architect & Core Backend

### Phase 1 — Foundation ✅

* [x] Design the entire project architecture
* [x] Create all UML Class Diagrams
* [x] Design inheritance hierarchy
* [x] Base classes (`User` → `AdminStaff`/`Doctor`/`Patient`/`MedicalManager`)
* [x] File storage framework (`FileManager`, `DataFiles`)
* [x] Validation framework (`Validator`, `ColumnValidator`, `ColumnType`, `DataFiles.selfCheck`)
* [x] Model-owned column layout — all 13 models own their `COLUMNS`/`fromLine`/`toLine`
* [x] Session management (`SessionManager`)
* [x] ID generator (`shared/service/CreateNewID.java`)
* [x] Login, Register, Logout (`AuthenticationService`, `LoginFrame`, `RegisterFrame`)
* [x] Notification System (`notification/` — model, repository, service, `NotificationFrame`)
* [x] Activity Log (`audit/` — wired into `LoginFrame` and `RegisterFrame`)

### Phase 2 — Unblock the other members ✅

Full guide: [../todo/dashboard-routing.md](../todo/dashboard-routing.md)

* [x] `shared/ui/BaseDashboard` — header, notifications, logout, plus `addPage`/`showPage` for subclasses
* [x] Stub dashboard frames for the four roles, in each owner's `ui/` folder
* [x] `auth/ui/DashboardRouter` + replace the `JOptionPane` at the end of `LoginFrame.onLogin`
* [x] `UserRepository.updateUser` and `deleteUser` — it currently only finds and adds
* [x] Reach `NotificationFrame` from the dashboard — it is built but has **no caller**
* [x] Fix the login welcome message (now uses `getFullName()`)
* [x] Edit profile for **all four roles** — `shared/service/ProfileService` +
      `shared/ui/ProfilePanel`, opened from the Profile button in `BaseDashboard`.
      Covers the "Edit profile" requirement listed under every role, so Members 2–4
      have nothing to build. Password changes go through
      `AuthenticationService.changePassword`.

### Phase 3 — Integration & wrap-up

* [ ] Dashboard statistics — needs the other modules' data first
* [x] Integration of all modules — the cross-module wiring nobody's folder
      covered on its own:
      - Doctor's **Save Consultation** now creates the bill
        (`DoctorConsultationPanel` → `BillingService.createBill`, priced from
        Admin's consultation rate and the insurance plan the doctor picks).
        Before this nothing wrote `billing.txt`, so revenue was always 0.
      - Patient's **Medical History** and **My Prescriptions** screens read
        Member 3's data through `MedicalRecordService.getRecordsForPatient` and
        `PrescriptionService.getPrescriptionsForPatient` (patient-guarded, the
        same way the doctor reads are doctor-guarded).
      - `ReportService` now reads `users.txt`, `appointments.txt`,
        `feedback.txt` and `departments.txt` — the three counts that were
        hardcoded to 0 are real, and average rating + department statistics
        were added.
      - Manager dashboard reuses `admin/ui/DepartmentManagement` for its
        Departments page.
* [x] Final testing & bug fixing — every module now has functional tests
      (119 in total, CI green). Bugs fixed on the way in:
      `rescheduleAppointment` never changed the date/time; `hasConflict`
      ignored RESCHEDULED so a moved slot could be double-booked;
      `feature/patient` did not compile against current `FileManager` /
      `BaseDashboard`; `Revenue-and-report` had its files at the repo root
      instead of `src/`, so CI never built them.
* [x] Git repository management & final merge — `feature/patient`, `DOCTOR`
      and `Revenue-and-report` merged into `master`; `manager` was a subset of
      `Revenue-and-report` and is dropped.

### Admin Module (now owned by Member 1)

Admin features moved here from Member 4 — see below.

* [x] CRUD users — `admin/ui/UserManagement.java`
* [x] CRUD departments — `admin/ui/DepartmentManagement.java`
* [x] CRUD wards — `admin/ui/WardManagement.java`
* [x] Assign doctors — `admin/ui/DoctorDepartmentManagement.java`. Stored as a
      `doctorIds` list on `Department` (in `departments.txt`) rather than a
      field on `Doctor`, since `Doctor` has no column layout of its own — it
      uses `User`'s 8-column format directly, and `users.txt` already has real
      rows, so a doctor-only extra column there would need a migration and
      would touch Member 3's `doctor/model/Doctor.java`. `Department` was
      empty on disk, so growing its own column layout was the lower-risk move.
* [x] Consultation rates — `admin/ui/ConsultationRateManagement.java`. Keyed
      by doctorId rather than a generated ID — "Add" picks a doctor who
      doesn't have a rate yet instead of creating a new record.
* [x] Insurance — `admin/ui/InsuranceManagement.java`
* [x] Shift management — built by Member 4 as the Doctor Shifts page on
      `manager/ui/ManagerDashboard`, which is where the requirements put it.
      No Admin-side screen.
* [x] Consultation rooms, labs, X-ray rooms — `admin/ui/FacilityManagement.java`.
      One screen for all three: a `Facility` has a `FacilityType`
      (CONSULTATION_ROOM / LAB / XRAY_ROOM) that picks which rows it shows and
      the ID prefix (CR, L, XR). `AdminDashboard` registers it three times.
      All three live in `facilities.txt` rather than three near-identical
      files.

### Extra Features

* [x] Duplicate username validation (`AuthenticationService.register`)
* [x] Startup data-file self-check (`DataFiles.selfCheck`, reported by `Main`)
* [ ] Low stock notification trigger — needs Member 3's inventory

Admin extras:

* [ ] Most Active Doctors report
* [ ] Highest Rated Doctors report
* [ ] Medicine Stock Report *(needs Member 3's inventory)*
* [ ] Monthly Revenue Summary

### Files

```
app/Main.java

common/constants/FileConstants.java
common/session/SessionManager.java
common/utils/          FileManager, DataFiles, FileOperationException,
                       SelfCheckIssue, SelfCheckReport

shared/model/          User   (the four role subclasses now live in their owning
                              member's module — AdminStaff in admin/model,
                              Doctor in doctor/model, MedicalManager in
                              medicalrecord/model, Patient in patient/model)
shared/repository/     UserRepository
shared/service/        CreateNewID, ProfileService
shared/ui/             BaseDashboard, ProfilePanel, CrudTablePanel
                       (CrudTablePanel is the reusable Add/Edit/Delete table +
                       toolbar every Admin screen below is built on)
shared/validation/     Validator, ColumnValidator, ColumnType (+ ColumnType.ANY,
                       added for Department's doctorIds column — a value with
                       no format constraint, including empty)

auth/service/          AuthenticationService, EncryptionService
auth/ui/               LoginFrame, RegisterFrame, DashboardRouter

admin/model/           Department (now also carries doctorIds), Ward,
                       ConsultationRate, Insurance, Facility, FacilityType
admin/repository/      DepartmentRepository, WardsRepository, InsuranceRepository,
                       ConsultationRateRepository, FacilityRepository
admin/ui/               AdminDashboard.java, UserManagement, DepartmentManagement,
                       WardManagement, InsuranceManagement,
                       ConsultationRateManagement, DoctorDepartmentManagement,
                       FacilityManagement

notification/          Notification, NotificationRepository,
                       NotificationService, NotificationFrame
audit/                 Audit, AuditRepository, AuditService
```

Admin data files: `departments.txt` (now `departmentId|name|description|doctorIds`),
`wards.txt`, `consultation_rates.txt`, `insurance.txt`,
`facilities.txt` (`facilityId|type|name|status`)

### Dropped from the plan

"Repository layer base/generic patterns" and "Service layer base patterns" were
removed. There are three repositories, and
[../contributing/code-guidelines.md](../contributing/code-guidelines.md) lists
"complex generic programming" and "classes created solely to demonstrate design
patterns" as things to avoid. A `BaseRepository<T>` would lose marks, not gain
them — the consistent shape the models already give us is the win.

---

# Member 2 — Patient & Appointment Module

**Start here, no dependencies:** `AppointmentRepository` and `AppointmentService`
— including the conflict-checking logic, which is the hardest part of this module
and needs no UI at all.

### Patient Features

* [x] Edit profile — **already done for you.** Member 1 built it once for all
      four roles as `shared/ui/ProfilePanel`, reached from the Profile button in
      `BaseDashboard`. Every field it edits lives on `User`, so there is nothing
      patient-specific to add. Don't build a second one.
* [x] View doctors — `ViewDoctorsPanel`
* [x] Book appointment — `BookAppointmentPanel`
* [x] Cancel appointment — `ViewAppointmentsPanel`
* [x] Reschedule appointment — `ViewAppointmentsPanel` "Reschedule Selected"
* [x] Appointment conflict checking — `AppointmentRepository.hasConflict`
      (BOOKED, RESCHEDULED and COMPLETED all hold their slot)
* [x] View prescriptions *(read-only view of Member 3's data)* — `ViewPrescriptionsPanel`
* [x] View medical history *(read-only view of Member 3's data)* — `ViewMedicalHistoryPanel`
* [x] Give ratings (`Feedback`) — `RateDoctorPanel`

### Extra Features

* [x] Duplicate patient ID validation — `PatientService.isPatientIdUnique`
* [x] Consultation date validation — `PatientService.isValidConsultationDate`
      (format only; no future-date check yet)
* [ ] Appointment Statistics report
* [ ] Bonus UI (search/sort/filter, confirmation dialogs) — cancel asks to confirm; no search/sort

### Files

```
appointment/model/Appointment.java
appointment/repository/AppointmentRepository.java
appointment/service/AppointmentService.java
appointment/ui/                            (empty - the patient screens cover it)

patient/model/Feedback.java, Patient.java
patient/repository/FeedbackRepository.java, PatientRepository.java
patient/service/FeedbackService.java, PatientService.java
patient/ui/PatientDashboard.java, ViewDoctorsPanel, BookAppointmentPanel,
           ViewAppointmentsPanel, RateDoctorPanel, ViewMedicalHistoryPanel,
           ViewPrescriptionsPanel
```

Data files: `appointments.txt`, `feedback.txt`

---

# Member 3 — Doctor Module

**Start here, no dependencies:** `MedicalRecordRepository` and
`PrescriptionRepository` plus their services. `Prescription` links to its visit
through `recordId` — read the model before you start.

### Doctor Features

* [x] Edit profile — **already done for you.** Member 1 built it once for all
      four roles as `shared/ui/ProfilePanel`, reached from the Profile button in
      `BaseDashboard`. Every field it edits lives on `User`, so there is nothing
      doctor-specific to add. Don't build a second one.
* [x] View appointments *(reads Member 2's data)* — `DoctorAppointmentsPanel`
* [x] Consultation notes — `DoctorConsultationPanel`
* [x] Vital signs — `DoctorConsultationPanel`
* [x] Prescription — `DoctorConsultationPanel` (optional section of the same form)
* [x] Lab request — `DoctorConsultationPanel`
* [x] Imaging request — `DoctorConsultationPanel` (one field covers imaging and X-ray)
* [ ] Medicine inventory deduction — needs the inventory below first

### Extra Features

* [ ] `Medicine`, `InventoryService`, `InventoryManager` — **ask Member 1 to add
      `MEDICINE_INVENTORY_FILE` to `FileConstants` first**; `data/medicine_inventory.txt`
      exists but has no constant and no model yet
* [ ] Stock check before issuing a prescription
* [ ] Most Common Prescriptions report
* [ ] Bonus UI on Doctor screens

### Files

```
medicalrecord/model/MedicalRecord.java, MedicalManager.java
medicalrecord/repository/MedicalRecordRepository.java
medicalrecord/service/MedicalRecordService.java

prescription/model/Prescription.java
prescription/repository/PrescriptionRepository.java
prescription/service/PrescriptionService.java

inventory/                                (still empty — Medicine lives here)

doctor/model/Doctor.java                  (the `User` subclass)
doctor/repository/DoctorAppointmentRepository.java
doctor/service/DoctorAppointmentService.java
doctor/ui/DoctorDashboard.java, DoctorHomePanel, DoctorAppointmentsPanel,
          DoctorConsultationPanel, DoctorHistoryPanel
doctor/docs/                              (design + implementation plan)
```

Saving a consultation also marks the appointment COMPLETED and creates the
patient's bill — see Member 1's integration notes.

Data files: `medical_records.txt`, `prescriptions.txt`, `medicine_inventory.txt`

---

# Member 4 — Manager Module

**Start here, no dependencies:** `DoctorShiftRepository` and `BillingRepository` —
straight CRUD, and the pattern you'll reuse for the rest. Reports come last, once
the data they read (Member 2's appointments, Member 3's prescriptions, billing)
exists.

### Medical Manager

* [x] Reports — `ManagerDashboard` Reports page: three Swing tables
      (hospital summary, doctor ratings, department statistics)
* [x] Revenue — `ManagerDashboard` Revenue page
* [x] Doctor shifts — `ManagerDashboard` Doctor Shifts page
* [x] Departments — reuses `admin/ui/DepartmentManagement` (the requirements
      list department CRUD under the Manager too)

### Extra Features

* [ ] Most Active Doctors report
* [ ] Highest Rated Doctors report
* [ ] Medicine Stock Report *(needs Member 3's inventory)*
* [ ] Monthly Revenue Summary
* [ ] Bonus UI on Manager screens

### Files

```
manager/model/DoctorShift.java
manager/repository/DoctorShiftRepository.java
manager/service/DoctorShiftService.java
manager/ui/ManagerDashboard.java, DatePickerField, TimePickerField

billing/model/Billing.java
billing/repository/BillingRepository.java
billing/service/BillingService.java      (createBill is called from the
                                          Doctor's consultation screen)

report/HospitalReport.java, ReportService.java, DoctorRating.java,
       DepartmentStatistic.java
```

Data files: `doctor_shifts.txt`, `billing.txt`

---

# Documentation Split

| Member   | Documentation                                     |
| -------- | ------------------------------------------------- |
| 1 (Chen) | Architecture, UML, OOP justification, integration, Admin module |
| Member 2 | Appointment module explanation + screenshots      |
| Member 3 | Doctor module explanation + screenshots           |
| Member 4 | Manager module explanation + screenshots          |

---

# Git Workflow

Everyone's feature branch has been merged into `master` (`feature/patient`,
`DOCTOR`, `Revenue-and-report`; Member 1's work went in directly). There was
never a need for a separate `develop` branch, so there isn't one.

From here: branch off `master`, PR back into `master`.

`master` is protected: a PR needs **1 approving review**, the `test` check must
pass, and `.github/CODEOWNERS` makes Member 1 a required reviewer on every file.
Details in [../../.github/CONTRIBUTING.md](../../.github/CONTRIBUTING.md).
