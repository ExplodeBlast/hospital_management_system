---
type: group
title: "Hospital Management System (HMS)"
module: "CT038-3-2-OODJ – Object Oriented Development with Java"
intake: "APU2F2606IT(CE)"
lecturer: "LECTURER NAME"
hand_in: "27 September 2026"
tutorial: "TUTORIAL GROUP"
group_no: "Group 1"
leader: "CHEN TIAN YEE"
cover_extra:
  Date Assigned: "DATE ASSIGNED"
  Date Completed: "27 September 2026"
members:
  - ["TP077626", "CHEN TIAN YEE"]
  - ["TP000002", "MEMBER 2 NAME"]
  - ["TP000003", "CHAM JIA FENG"]
  - ["TP000004", "CLOVIS (FULL NAME)"]

workload:
  assign:
    Introduction: all
    Design Solution: ["TP077626"]
    Screenshots of the System: all
    Object-Oriented Concepts: ["TP077626"]
    Additional Features: ["TP077626", "TP000004"]
    Limitations and Conclusion: all
---

# Introduction

## Project Overview

Hospital Management System (HMS) is a desktop application built in Java with the Swing toolkit. It replaces the paper-based way a small hospital handles its daily work: registering users, booking and rescheduling appointments, recording consultations, issuing digital prescriptions, billing patients with their insurance taken into account, and giving management a summary of how the hospital is doing. All data is kept in plain text files inside a `data/` folder, one file per entity, so the system runs anywhere a Java 17 runtime is installed and needs no database server.

The system serves four kinds of users, each with a separate dashboard and a separate set of permissions:

Table: Roles supported by the system

| Role | What the role can do in HMS |
|---|---|
| Administrative Staff | Create, view, edit and delete user accounts; manage departments and assign doctors to them; assign doctors to Medical Managers; manage wards, consultation rooms, labs and X-ray rooms; set each doctor's consultation rate; manage the insurance networks the hospital accepts. |
| Medical Manager | Edit own profile; add, edit and delete departments; build the dated shift roster for the doctors assigned to them; view the revenue report (totals and every bill) and the hospital report (patient and doctor counts, doctor ratings, department statistics). |
| Doctor | Edit own profile; view own appointments; record vital signs (blood pressure, temperature, heart rate), diagnosis and consultation notes; issue a digital prescription with one or more medicines; request lab, X-ray or imaging tests; view own consultation history; the consultation automatically produces a bill. |
| Patient | Register an account; edit own profile; browse doctors; book, reschedule and cancel appointments; view medical history, prescriptions and bills; rate a doctor seen in a completed appointment and leave a comment. |

## Objectives

- Build a working multi-user hospital system whose screens, rules and data storage are all written by the group in Java, without an external database or framework.
- Apply the object-oriented concepts taught in the module, in particular encapsulation, inheritance, abstraction and polymorphism, in a way that is visible in the code and not only in the diagrams.
- Split the work so that four members can build four modules in parallel and still integrate them into one program without conflicts.
- Keep the code at a level the group can explain and defend during the presentation.

## Scope and Tools

The project was written in Java 17 using only the standard library (`javax.swing`, `java.io`, `java.nio.file`, `java.security`, `java.util`), following the Swing tutorial and the Java 17 API documentation (Oracle, 2024a; Oracle, 2024b). No third-party library is used at run time. JUnit 5 (JUnit Team, 2024) is used for automated tests, Git and GitHub for version control, and GitHub Actions to run the tests on every push. Diagrams in this report follow UML 2.5.1 notation (Object Management Group, 2017) and were drawn with PlantUML.

# Design Solution

## System Architecture

The program is organised in layers, and every module follows the same layering so that a member reading another member's code always knows where to look:

Table: Layers used in every module

| Layer (package) | Responsibility | Example classes |
|---|---|---|
| Model (`model`) | Plain data classes with private fields, getters, `toLine()` and `fromLine()` | `Appointment`, `Facility`, `Billing` |
| Repository (`repository`) | Reads and writes one text file through `FileManager`; no business rules | `AppointmentRepository`, `FacilityRepository` |
| Service (`service`) | Business rules: validation, ID generation, conflict checks, calculations | `AppointmentService`, `BillingService` |
| UI (`ui`) | Swing panels and frames; calls services, never touches files directly | `BookAppointmentPanel`, `FacilityManagement` |

Modules are grouped by the member who owns them. `common/` and `shared/` hold the pieces every module depends on: `FileManager` (all file input and output), `FileConstants` (the file paths), `SessionManager` (the logged-in user), `BaseDashboard` (the frame every dashboard extends), `CrudTablePanel` (the reusable add/edit/delete table), the `ColumnValidator`/`ColumnType` validation rules and `DataFiles` (creates, migrates and self-checks the data files at start-up).

Table: Module ownership

| Member | Packages | Contents |
|---|---|---|
| Member 1 (Chen Tian Yee) | `app`, `common`, `shared`, `auth`, `notification`, `audit`, `admin` | Entry point, file layer, session, base dashboard, login and registration, notification inbox, activity log, all Administrative Staff screens |
| Member 2 (MEMBER 2 NAME) | `patient`, `appointment` | Patient dashboard, doctor browsing, booking, rescheduling, cancelling, rating, medical history and prescription views |
| Member 3 (Cham Jia Feng) | `doctor`, `medicalrecord`, `prescription` | Doctor dashboard, consultation form, medical record and prescription storage |
| Member 4 (Clovis) | `manager`, `billing`, `report` | Medical Manager dashboard, shift roster, billing, revenue and hospital reports |

## Use Case Diagram

Figure 1 shows the four actors and the use cases each can reach, using the actor generalisation and include/extend relationships defined in the UML specification (Object Management Group, 2017). The common use cases (log in, edit profile, view notifications) are attached to a generalised "System User" actor because every role inherits them, which mirrors the `User` superclass in the code. Recording a consultation always includes issuing a prescription and generating a bill, so those are shown as includes; requesting a lab or imaging test is optional and is shown as an extend.

![Use case diagram of the Hospital Management System](diagrams/use-case.png "100%")

## Class Diagram

Figure 2 is the domain class diagram. `User` is abstract and has four concrete subclasses, one per role; every other class is a plain entity stored as one line in its text file. Relationships are drawn from the ID fields each class carries: an `Appointment` stores a `patientId` and a `doctorId`, a `Prescription` stores the `recordId` it belongs to, and a `Department` stores the list of `doctorIds` assigned to it.

![Domain class diagram](diagrams/class-domain.png "100%")

Figure 3 shows how the layers fit together for two modules (appointments and billing) and the shared classes they depend on. The four dashboards extend the abstract `BaseDashboard`; the admin CRUD screens are built from the reusable `CrudTablePanel`; every repository ends up in the static `FileManager`; and every model's columns are checked by a `ColumnValidator`.

![Layered class diagram showing the shared classes and two modules](diagrams/class-layers.png "100%")

## Data Storage Design

Each entity has one file under `data/`. A row is one line, fields are separated by `|`, and every file has a registered schema in `DataFiles` that lists the `ColumnValidator` for each column. On start-up `DataFiles.ensureExist()` creates any missing file, `DataFiles.migrate()` upgrades rows written in an older column layout, and `DataFiles.selfCheck()` reports any row that fails validation before the login window opens, so a hand-edited file cannot crash a screen later.

Table: Data files and their columns

| File | Columns |
|---|---|
| `users.txt` | userID, username, password (SHA-256 salted hash), fullName, gender, phone, email, role |
| `appointments.txt` | appointmentId, patientId, doctorId, date, time, status (BOOKED, RESCHEDULED, COMPLETED, CANCELLED) |
| `medical_records.txt` | recordId, patientId, doctorId, visitDate, vitalSigns, diagnosis, consultNotes, prescription (prescription IDs, `;` separated), labRequests, imagingRequests (`X-Ray:` and `Imaging:` parts) |
| `prescriptions.txt` | prescriptionId, recordId, medicine, dosage, duration, notes |
| `billing.txt` | billId, patientId, consultFee, insuranceDeduction, finalAmount, doctorId |
| `feedback.txt` | patientId, doctorId, rating (1 to 5), comment |
| `departments.txt` | departmentId, name, description, doctorIds (`;` separated) |
| `wards.txt` | wardId, name, capacity, occupancy |
| `facilities.txt` | facilityId, type (CONSULTATION_ROOM, LAB, XRAY_ROOM), name, status |
| `consultation_rates.txt` | doctorId, amount |
| `insurance.txt` | insuranceId, name, coverage |
| `doctor_shifts.txt` | shiftId, doctorId, day (a date, YYYY-MM-DD), startTime, endTime |
| `notifications.txt` | notificationId, recipientUserId, type, message, timestamp, read |
| `activity_log.txt` | timestamp, userId, username, role, action |
| `doctor_managers.txt` | doctorId, managerId |
| `id_counters.txt` | filePath, prefix, last number issued |

Passwords are never stored in plain text. `EncryptionService.hash()` prepends a salt to the password and hashes the result with SHA-256, and `AuthenticationService` compares hashes at login. Screenshots of every data file are given in Appendix A.

# Screenshots of the System

## Login, Registration and Common Screens

The login window is the entry point. The user enters their username and password; `AuthenticationService` hashes the password, finds the matching row in `users.txt` and, based on the `role` column, opens the matching dashboard. A patient who has no account clicks Register.

![Login window](images/login.png "55%")

Registration creates a Patient account only. Staff accounts are created by Administrative Staff, which stops a member of the public from registering as a doctor. The phone and email fields are checked with the same `Validator` rules that `ColumnType` applies during the start-up self-check, so a value that would fail the self-check cannot be saved in the first place.

![Patient registration dialog](images/register.png "50%")

Every dashboard shares the same header: the welcome line, the user's role, a Back to Dashboard button that appears only when the user has left the home page, and the Notifications, Logout and Profile buttons. The Profile dialog lets any user edit their own name, phone, email and gender and change their password; the user ID and role are read-only. The Notifications dialog lists the user's inbox and lets them mark an item as read.

![Profile dialog shared by all roles](images/profile.png "55%")

![Notification inbox](images/notifications.png "55%")

## Administrative Staff Module

The management screens are cropped below the last table row in the figures that follow; the application itself fills the rest of the window with the empty table. The Administrative Staff home page is a menu of the ten management screens. Every management screen is the same `CrudTablePanel`: a table of the current rows with Add, Edit and Delete buttons above it. Add and Edit open a small form; Delete asks for confirmation and removes every selected row.

![Administrative Staff home page](images/admin-dashboard.png "80%")

User Management shows every account in `users.txt`. Admin can create accounts for any role (this is the only way a doctor, manager or another admin gets an account), edit their details and delete them. Passwords typed here are hashed before they are written to the file.

![User Management screen](images/admin-user-management.png "80%")

Department Management and Assign Doctors are two views of the same `departments.txt`: the first edits a department's name and description, the second edits the list of doctors assigned to it. Ward Management records each ward's capacity and current occupancy.

![Department Management screen](images/admin-department-management.png "80%")

![Assign Doctors screen](images/admin-assign-doctors.png "80%")

![Doctor Managers screen](images/admin-doctor-managers.png "80%")

![Ward Management screen](images/admin-ward-management.png "80%")

Consultation Rooms, Labs and X-Ray Rooms are all served by one class, `FacilityManagement`, constructed with a different `FacilityType`. The enum supplies the label shown on screen and the ID prefix used for new rows (CR, L and XR), and each facility has a status of AVAILABLE, IN_USE or MAINTENANCE.

![Consultation Rooms screen](images/admin-consultation-rooms.png "80%")

![Labs screen](images/admin-labs.png "80%")

![X-Ray Rooms screen](images/admin-x-ray-rooms.png "80%")

Consultation Management sets the fee charged per doctor, and Insurance Management records the insurance networks the hospital accepts together with how much each one covers. Both values feed into the bill that is generated when a doctor completes a consultation.

![Consultation Management screen](images/admin-consultation-management.png "80%")

![Insurance Management screen](images/admin-insurance-management.png "80%")

## Medical Manager Module

The Medical Manager's home page offers Departments, Doctor Shifts, Revenue and Reports. Departments reuses the same `DepartmentManagement` panel as the admin module, so the manager sees and edits the same data with no duplicated code.

![Medical Manager home page](images/manager-home.png "80%")

![Departments screen as seen by the Medical Manager](images/manager-departments.png "80%")

Doctor Shifts lists the roster and lets the manager add, update and delete a shift for a doctor on a given day. The doctor is identified by their user ID, and the day and times are entered in the form below the table.

![Doctor Shifts screen](images/manager-doctor-shifts.png "80%")

Revenue sums every bill in `billing.txt` into total consultation fees, total insurance deductions and net revenue. Reports shows three tables: a hospital summary (patient, doctor, appointment and shift counts, the average doctor rating and the revenue figures), a per-doctor rating table built from `feedback.txt`, and a per-department table of doctor and appointment counts. Refresh Report re-reads the files, so a bill or rating saved by another user appears immediately.

![Revenue report](images/manager-revenue.png "80%")

![Hospital reports screen](images/manager-reports.png "80%")

## Doctor Module

The doctor's home page is a three-button workspace: My Appointments, New Consultation and Medical History. My Appointments lists the doctor's own appointments with their status; selecting one and pressing Start Consultation opens the consultation form with the patient ID and visit date already filled.

![Doctor home page](images/doctor-home.png "80%")

![Doctor's appointment list](images/doctor-my-appointments.png "80%")

The consultation form is the core of the doctor module. The doctor records vital signs, a diagnosis and consultation notes, optionally requests a lab test or an imaging/X-ray test, and enters the medicine, dosage, duration and instructions for the prescription. Finally the doctor picks the patient's insurance plan (or None). Save Consultation writes the medical record, the prescription and the bill and marks the appointment COMPLETED. If any of those steps fails, the ones already written are rolled back so the files are never left half updated.

![Consultation form filled in](images/doctor-consultation.png "80%")

Medical History lists every record the doctor has written, with the prescriptions issued for the selected record shown underneath.

![Doctor's medical history view](images/doctor-medical-history.png "80%")

## Patient Module

The patient's home page links to seven screens. View Doctors lists every doctor with their contact details, average rating and number of ratings, so the patient can choose who to book.

![Patient home page](images/patient-home.png "80%")

![View Doctors screen](images/patient-view-doctors.png "80%")

Book Appointment asks for a doctor, a date and a time. `AppointmentService` checks the slot through `AppointmentRepository.hasConflict()` and refuses one the doctor already has booked, rescheduled or completed, so two patients cannot hold the same slot.

![Book Appointment screen](images/patient-book-appointment.png "80%")

My Appointments lists the patient's own appointments. Reschedule Selected asks for a new date and time and keeps the same appointment ID with the status changed to RESCHEDULED; Cancel Selected sets the status to CANCELLED rather than deleting the row, so the history is preserved.

![My Appointments screen](images/patient-my-appointments.png "80%")

Medical History and My Prescriptions are read-only tables of the records and prescriptions written for this patient. `PrescriptionService` checks that the record belongs to the logged-in patient before returning its prescriptions, so a patient cannot see another patient's data by guessing an ID.

![Medical History screen](images/patient-medical-history.png "80%")

![My Prescriptions screen](images/patient-my-prescriptions.png "80%")

Rate Doctor lets the patient give a doctor a rating from 1 to 5 and a comment. The rating feeds the average shown on View Doctors and on the manager's report.

![Rate Doctor screen](images/patient-rate-doctor.png "80%")

![My Bills screen](images/patient-my-bills.png "80%")

# Object-Oriented Concepts

This section describes each concept, shows where it is used in the code and explains why that use was the right choice for the problem.

## Encapsulation

Every model class keeps its fields `private` and exposes them only through getters, and setters only where a value is meant to change, which is the minimise-accessibility rule that Bloch (2018) gives as the first principle of class design. `User` is the clearest example: its eight fields are private, the password is only ever written through `setPassword()` after hashing, and there is no setter at all for `userID` or `role`, so a screen cannot accidentally change who a user is.

```java
public abstract class User {
    private String userID;
    private String username;
    private String password;
    private String fullName;
    private String gender;
    private String phone;
    private String email;
    private String role;
    ...
    public String toLine() {
        return FileManager.joinLine(userID, username, password, fullName,
                                    gender, phone, email, role);
    }
}
```

Encapsulation also applies at the module level. Only repository classes read or write files, and they do so only through `FileManager`. A UI panel that wants an appointment saved calls `AppointmentService.bookAppointment()`; it never sees the file path or the `|` separator. If a file gains a column, only that model's `fromLine()`/`toLine()` changes and `DataFiles.migrate()` pads the old rows on the next start-up; no screen has to be touched.

## Inheritance

Two inheritance hierarchies carry most of the design. The first is `User` with its four subclasses `AdminStaff`, `MedicalManager`, `Doctor` and `Patient`. Every field and every getter lives once in `User`; a subclass adds only what differs, which at present is the dashboard title:

```java
public class Doctor extends User {
    public Doctor(String userID, String username, String password,
                  String fullName, String gender, String phone,
                  String email, String role) {
        super(userID, username, password, fullName, gender, phone, email, role);
    }

    @Override
    public String getDashboardTitle() {
        return "Doctor Dashboard";
    }
}
```

The second hierarchy is `BaseDashboard`, which extends `JFrame` and is itself extended by `AdminDashboard`, `ManagerDashboard`, `DoctorDashboard` and `PatientDashboard`. `BaseDashboard` builds the header, the Notifications, Logout and Profile buttons, the `CardLayout` that swaps pages and the Back to Dashboard logic. A subclass only registers its pages:

```java
public class PatientDashboard extends BaseDashboard {
    public PatientDashboard(User user) {
        super(user);
        addHomePage("Home", buildHomePage());
        addPage("View Doctors", new ViewDoctorsPanel(this, patient));
        addPage("Book Appointment", new BookAppointmentPanel(this, patient));
        ...
    }
}
```

This was chosen over four independent frames because the header behaviour must be identical for every role; with inheritance a fix to the logout button is made once. The members building the four dashboards in parallel each got a working header, profile dialog and notification inbox for free, which was a big part of why integration went smoothly.

## Abstraction

`User` and `BaseDashboard` are both declared `abstract`. Nobody can create a plain `User`: a row in `users.txt` must have a known role, and `User.fromLine()` turns the role column into the right subclass. `getDashboardTitle()` is declared abstract in `User` so the compiler forces every role class to provide one.

```java
public abstract class User {
    ...
    public abstract String getDashboardTitle();
}
```

`BaseDashboard` hides how pages are stored and switched. Its `addPage()`, `addHomePage()` and `showPage()` methods are `protected`, so a subclass can register pages but code outside the hierarchy cannot jump a dashboard to an arbitrary page. `showPage()` also throws an `IllegalArgumentException` for an unregistered name rather than letting `CardLayout` ignore it silently, which caught two typos during integration.

The `ColumnValidator` interface is the abstraction behind data validation. A schema is just a list of validators; `DataFiles` and the registration form call `isValid()` without knowing whether the rule is "not blank", "valid email" or "one of M or F":

```java
public interface ColumnValidator {
    boolean isValid(String value);

    static ColumnValidator oneOf(String... validValues) {
        return value -> {
            for (String validValue : validValues) {
                if (validValue.equals(value)) return true;
            }
            return false;
        };
    }
}
```

## Polymorphism

Polymorphism is used in three forms. Method overriding: after login the code holds a `User` reference and calls `user.getDashboardTitle()`; which string comes back depends on the run-time class. `User.fromLine()` returns `User`, so `UserRepository`, `SessionManager` and `BaseDashboard` all work with any role without a chain of `if (role.equals(...))` checks.

```java
public static User fromLine (String line) {
    String[] f = FileManager.splitLine(line, COLUMNS.length);
    if (f == null) return null;

    return create(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]);
}

public static User create(String userID, String username, String password,
                          String fullName, String gender, String phone,
                          String email, String role) {
    if (role == null) return null;
    switch (role) {
        case "DOCTOR":
            return new Doctor(userID, username, password, fullName, gender, phone, email, role);
        case "PATIENT":
            return new Patient(userID, username, password, fullName, gender, phone, email, role);
        case "ADMIN":
            return new AdminStaff(userID, username, password, fullName, gender, phone, email, role);
        case "MANAGER":
            return new MedicalManager(userID, username, password, fullName, gender, phone, email, role);
        default:
            return null;
    }
}
```

Interface polymorphism: the `ColumnType` enum implements `ColumnValidator` and each constant overrides `isValid()` with its own rule, so `TEXT`, `PHONE`, `EMAIL`, `DATE` and `TIMESTAMP` can sit in the same `ColumnValidator[]` schema next to a lambda produced by `oneOf()`:

```java
public enum ColumnType implements ColumnValidator {
    TEXT {
        public boolean isValid(String value) { return !Validator.isEmpty(value); }
    },
    PHONE {
        public boolean isValid(String phone) { return Validator.isValidPhone(phone); }
    },
    NUMBER {
        public boolean isValid(String number) { return Validator.isValidNumber(number); }
    },
    EMAIL {
        public boolean isValid(String email) { return Validator.isValidEmail(email); }
    },
    DATE {
        public boolean isValid(String date) { return Validator.isValidDate(date); }
    },
    ...
}
```

Method overloading: `EncryptionService.hash(String)` delegates to `hash(String, String)` with the default salt, so callers that do not care about the salt keep the simple signature while the test suite can pass an explicit one.

## Enumerations and Composition

`FacilityType` is an enum with a constructor and two fields. It carries the display label and the ID prefix for each facility type, so the three admin screens for consultation rooms, labs and X-ray rooms are one class, `FacilityManagement`, constructed with a different constant. Adding a fourth facility type is one new enum constant and one `addPage()` call.

```java
public enum FacilityType {
    CONSULTATION_ROOM("Consultation Room", "CR"),
    LAB("Lab", "L"),
    XRAY_ROOM("X-Ray Room", "XR");

    private final String label;
    private final String idPrefix;
    ...
}
```

Composition is used in preference to inheritance where the relationship is "has a" rather than "is a", the "favour object composition over class inheritance" guideline of Gamma et al. (1994). `FacilityManagement` is a `JPanel` that contains a `CrudTablePanel` and a `FacilityService`; it does not extend either. `CrudTablePanel` in turn takes its behaviour through constructor parameters, a `Supplier` that loads rows and three callbacks for add, edit and delete, so the same panel drives ten different admin screens:

```java
crudTablePanel = new CrudTablePanel(
    new String[]{"ID", "Name", "Status"},
    this::loadRows,
    this::addFacilityPanel,
    this::editFacility,
    this::deleteFacilities
);
```

## Exception Handling

Services throw exceptions with a message meant for the user, and the UI layer catches them and shows a dialog, keeping to the convention that unchecked exceptions signal programming or configuration errors the caller can report but not recover from (Horstmann, 2022). `BillingService.createBill()` throws `IllegalStateException` if Admin has not set a rate for the doctor and `IllegalArgumentException` for an unknown insurance plan; `DoctorConsultationPanel` catches both, deletes the record and prescription it had already saved, and shows the message.

```java
public Billing createBill(String patientId, String doctorId,
                          String insuranceId) {
    User doctor = SessionManager.requireRole("DOCTOR");
    if (!doctor.getUserID().equals(doctorId)) {
        throw new SecurityException(
                "You can only bill for your own consultations.");
    }
    User patient = patientId == null ? null : userRepository.findById(patientId);
    if (patient == null || !patient.getRole().equals("PATIENT")) {
        throw new IllegalArgumentException(
                "Patient " + patientId + " does not exist.");
    }
    ConsultationRate rate = rateRepository.findByDoctorId(doctorId);
    if (rate == null) {
        throw new IllegalStateException("No consultation rate has been set "
                + "for doctor " + doctorId + ". Ask Admin to configure one.");
    }
    double fee = rate.getAmount();
    double deduction = 0.0;
    if (insuranceId != null && !insuranceId.trim().isEmpty()) {
        Insurance insurance = insuranceRepository.findById(insuranceId.trim());
        if (insurance == null) {
            throw new IllegalArgumentException(
                    "Unknown insurance plan: " + insuranceId);
        }
        // insurance never pays more than the fee
        deduction = Math.min(fee, insurance.getCoverage());
    }
    String billId = CreateNewID.newID(FileConstants.BILLING_FILE, "B");
    Billing bill = new Billing(billId, patientId, fee, deduction,
                               fee - deduction, doctorId);
    repository.add(bill);
    return bill;
}
```

File failures are wrapped in the project's own `FileOperationException` (an unchecked exception) by `FileManager`, so a missing or locked file surfaces as one consistent error rather than a raw `IOException` in every repository.

## Collections and Generics

Repositories return `List<T>` of their model type and services filter them with the enhanced for loop; `Department` keeps its doctors in a `List<String>`; `BaseDashboard` tracks registered page names in a `Set<String>` so `showPage()` can reject a name that was never registered. `CrudTablePanel` is typed with `Supplier<List<Object[]>>` and `Consumer<String[]>` from `java.util.function`, which is what lets one panel serve models of different types.

# Additional Features

Beyond Table 1.0 of the brief, the group added the following:

- **Automatic billing with insurance.** A consultation produces a bill in the same save operation, using the doctor's rate set by Admin and the coverage of the insurance plan the doctor selects, with the deduction capped at the fee.
- **Transactional consultation save.** If the medical record, prescription or bill cannot be written, whatever was already written is removed, so the three files never disagree with each other.
- **Appointment conflict checking.** A doctor cannot be double-booked; booking and rescheduling both check for an existing BOOKED, RESCHEDULED or COMPLETED appointment in the same slot.
- **Salted password hashing.** Passwords are stored as SHA-256 hashes with a salt, so the users file does not reveal passwords even to an Admin.
- **Activity log.** Logins, registrations and profile changes are appended to `activity_log.txt` with a timestamp, user ID and role, giving an audit trail.
- **Notification inbox.** Every user has a notification inbox with unread markers, backed by `NotificationService`, ready for any module to send a message to a user.
- **Start-up self-check and migration.** Every data file is created if missing, migrated if it is in an older layout, and validated column by column before the login window opens; problems are listed with the file and line number.
- **Reusable CRUD panel.** Ten admin screens share `CrudTablePanel`, so a new management screen only supplies its column names, a row loader and three callbacks.
- **Automated tests and continuous integration.** 254 JUnit 5 tests cover the services and repositories and run on GitHub Actions on every push, which is how the group verified each branch before merging it.

# Limitations and Conclusion

## Limitations

- Doctors are assigned to departments, not to individual Medical Managers. The group chose this because a department is the unit the manager's reports and shift roster work with, but the brief's wording of "assign doctors to Medical Managers" is not implemented literally.
- Patients type a date and time when booking rather than choosing from the doctor's free slots. The system refuses conflicts, but it does not yet show the doctor's shift roster on the booking screen.
- The lab, X-ray and imaging requests a doctor records are stored on the medical record but there is no Admin screen that lists them, so the request reaches Admin only by reading the record.
- There is no assessment-type or medical-grading feature; a consultation records free-text vital signs and a diagnosis.
- Notifications are stored and displayed, but no module currently sends one automatically (for example on booking); the inbox is populated only through `NotificationService.send()`.
- Text files are read fully on every operation. This is fine for a small clinic but would be slow with tens of thousands of rows, and there is no record-level locking between two running copies of the program.

## Conclusion

The group delivered a working Java Swing system that covers every role in the brief with real text-file storage, a common architecture across four independently developed modules, and a test suite that made merging those modules safe. The object-oriented design is not decorative: the `User` and `BaseDashboard` hierarchies, the `ColumnValidator` interface with its `ColumnType` enum, and the composition-based `CrudTablePanel` each removed a concrete amount of duplicated code and gave every member a working starting point. The main lessons were that agreeing on the file layer, the base classes and the branch workflow before any screen was built saved far more time than it cost, and that automated tests are what made four people's code merge into one program on the first attempt.

# References

Oracle. (2024a). *The Java Tutorials: Creating a GUI with Swing*. https://docs.oracle.com/javase/tutorial/uiswing/
Oracle. (2024b). *Java Platform, Standard Edition 17 API Specification*. https://docs.oracle.com/en/java/javase/17/docs/api/
Horstmann, C. S. (2022). *Core Java, Volume I: Fundamentals* (12th ed.). Oracle Press.
Bloch, J. (2018). *Effective Java* (3rd ed.). Addison-Wesley.
Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1994). *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley.
Object Management Group. (2017). *OMG Unified Modeling Language (OMG UML), Version 2.5.1*. https://www.omg.org/spec/UML/2.5.1/
JUnit Team. (2024). *JUnit 5 User Guide*. https://junit.org/junit5/docs/current/user-guide/

# Appendix: Data Files

The following are the contents of every text file in `data/` after the demonstration data used for the screenshots in this report was entered.

![data/users.txt](images/data-users.png "100%")

![data/appointments.txt](images/data-appointments.png "70%")

![data/medical_records.txt](images/data-medical_records.png "100%")

![data/prescriptions.txt](images/data-prescriptions.png "75%")

![data/billing.txt](images/data-billing.png "70%")

![data/feedback.txt](images/data-feedback.png "75%")

![data/departments.txt](images/data-departments.png "70%")

![data/wards.txt](images/data-wards.png "70%")

![data/facilities.txt](images/data-facilities.png "70%")

![data/consultation_rates.txt](images/data-consultation_rates.png "70%")

![data/insurance.txt](images/data-insurance.png "70%")

![data/doctor_shifts.txt](images/data-doctor_shifts.png "70%")

![data/notifications.txt](images/data-notifications.png "100%")

![data/activity_log.txt](images/data-activity_log.png "80%")

![data/doctor_managers.txt](images/data-doctor_managers.png "35%")

![data/id_counters.txt](images/data-id_counters.png "40%")

# Appendix: AI Prompt Logs

Each member's log follows the template given in the assignment brief. Where a prompt produced code, the "Where used and modification" column names the file and states what was changed before it was kept.

## Member 1: Chen Tian Yee

- Student name: Chen Tian Yee (TP077626)
- Generative AI version and provider: MODEL AND PROVIDER
- Purpose: PURPOSE

Table: AI prompt log for Chen Tian Yee

| ID | Prompt | Output | Where used and modification |
|---|---|---|---|
| 1 | PROMPT | OUTPUT | WHERE USED |

## Member 2: MEMBER 2 NAME

- Student name: MEMBER 2 NAME (TP000002)
- Generative AI version and provider: MODEL AND PROVIDER
- Purpose: PURPOSE

Table: AI prompt log for Member 2

| ID | Prompt | Output | Where used and modification |
|---|---|---|---|
| 1 | PROMPT | OUTPUT | WHERE USED |

## Member 3: Cham Jia Feng

- Student name: Cham Jia Feng (TP000003)
- Generative AI version and provider: MODEL AND PROVIDER
- Purpose: PURPOSE

Table: AI prompt log for Cham Jia Feng

| ID | Prompt | Output | Where used and modification |
|---|---|---|---|
| 1 | PROMPT | OUTPUT | WHERE USED |

## Member 4: Clovis

- Student name: CLOVIS FULL NAME (TP000004)
- Generative AI version and provider: MODEL AND PROVIDER
- Purpose: PURPOSE

Table: AI prompt log for Clovis

| ID | Prompt | Output | Where used and modification |
|---|---|---|---|
| 1 | PROMPT | OUTPUT | WHERE USED |

# Appendix: Individual Reflective Logs

Each member writes one paragraph on how they verified their own module and how it was integrated with the rest of the system.

## Chen Tian Yee (TP077626)

REFLECTIVE LOG: what I built, how I verified it (tests, manual checks), how it was integrated with the other modules.

## MEMBER 2 NAME (TP000002)

REFLECTIVE LOG.

## Cham Jia Feng (TP000003)

REFLECTIVE LOG.

## CLOVIS FULL NAME (TP000004)

REFLECTIVE LOG.
