# Hospital Management System (HMS)
# Project Structure

## Architecture

This project follows a **Modular Monolith Architecture**.

The application is organized into independent feature modules while running as a single desktop application. Each module owns its own business logic, repository, and UI components. Shared functionality is placed in common packages to encourage code reuse and maintainability.

---

# High-Level Architecture

```
Presentation Layer (Swing UI)
            │
            ▼
     Service Layer
            │
            ▼
   Repository Layer
            │
            ▼
     TXT File Storage
```

### Layer Responsibilities

| Layer | Responsibility |
|--------|----------------|
| UI | User interaction using Java Swing |
| Service | Business logic, validation, permissions |
| Repository | Read/write TXT files |
| Data | Persistent storage |

Business logic **must never exist inside UI classes**.

---

# Directory Structure

```
HospitalManagementSystem/
│
├── src/
│
│   ├── app/
│   │   └── Main.java
│   │
│   ├── common/
│   │   ├── constants/
│   │   ├── enums/
│   │   ├── exceptions/
│   │   ├── session/
│   │   └── utils/
│   │
│   ├── shared/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── service/
│   │   └── validation/
│   │
│   ├── auth/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── service/
│   │   └── ui/
│   │
│   ├── patient/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── service/
│   │   └── ui/
│   │
│   ├── doctor/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── service/
│   │   └── ui/
│   │
│   ├── admin/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── service/
│   │   └── ui/
│   │
│   ├── manager/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── service/
│   │   └── ui/
│   │
│   ├── appointment/
│   ├── medicalrecord/
│   ├── prescription/
│   ├── inventory/
│   ├── billing/
│   ├── notification/
│   ├── report/
│   └── audit/
│
├── data/
│   ├── users.txt
│   ├── appointments.txt
│   ├── medical_records.txt
│   ├── prescriptions.txt
│   ├── departments.txt
│   ├── wards.txt
│   ├── medicine_inventory.txt
│   ├── feedback.txt
│   ├── billing.txt
│   ├── notifications.txt
│   └── activity_log.txt
│
├── docs/
│   ├── README.md              <- index: what every doc is for
│   ├── project/              <- what we're building, who does what
│   │   ├── requirements.md
│   │   ├── architecture.md   <- this file
│   │   ├── job-split.md
│   │   └── extra-features.md
│   ├── contributing/         <- how to work on it
│   │   ├── code-guidelines.md
│   │   ├── testing.md
│   │   └── ci-cd.md
│   ├── internals/            <- how existing code works
│   │   ├── file-manager.md
│   │   ├── validation.md
│   │   └── diagrams/*.html
│   └── todo/                 <- planned, not yet built
│       └── dashboard-routing.md
│
├── .github/
│   ├── workflows/tests.yml
│   ├── CODEOWNERS
│   └── CONTRIBUTING.md       <- PR workflow, branch protection
│
└── README.md
```

---

# Module Responsibilities

## Authentication

Responsible for:

- Login
- Logout
- Registration
- Session Management
- Password Validation

---

## Patient Module

Responsible for:

- Patient Profile
- Appointment Booking
- Appointment Cancellation
- Appointment Rescheduling
- View Medical History
- View Prescriptions
- Ratings & Feedback

---

## Doctor Module

Responsible for:

- Consultation Notes
- Vital Signs
- Prescriptions
- Lab Requests
- Imaging Requests

---

## Admin Module

Responsible for:

- User CRUD
- Ward Management
- Consultation Rooms
- Insurance
- Consultation Fees
- Doctor Assignment

---

## Medical Manager Module

Responsible for:

- Department Management
- Doctor Shift Management
- Revenue Reports
- Hospital Statistics

---

## Appointment Module

Responsible for:

- Appointment Scheduling
- Appointment Validation
- Conflict Detection
- Availability Checking

---

## Medical Record Module

Responsible for:

- Patient Records
- Consultation History
- Diagnosis
- Vital Signs

---

## Prescription Module

Responsible for:

- Medication
- Dosage
- Duration
- Prescription History

---

## Inventory Module

Responsible for:

- Medicine Stock
- Low Stock Alerts
- Inventory Updates

---

## Notification Module

Responsible for:

- Appointment Notifications
- Prescription Notifications
- Lab Notifications
- System Notifications

---

## Audit Module

Responsible for:

- Activity Logging
- User Actions
- Login History
- System Events

---

## Report Module

Responsible for:

- Dashboard Statistics
- Revenue Reports
- Doctor Performance
- Appointment Statistics
- Inventory Reports

---

# Dependency Rules

Modules should communicate only through their **Service Layer**.

```
UI
 ↓
Service
 ↓
Repository
 ↓
TXT Files
```

The following are **not allowed**:

- UI → Repository
- UI → TXT Files
- Repository → UI

---

# Shared Components

The `common` and `shared` packages contain reusable components used by every module.

Examples:

- User
- Role
- Validator
- FileManager
- IDGenerator
- SessionManager
- Constants
- Custom Exceptions

---

# Coding Standards

- Follow Object-Oriented Programming principles.
- Keep methods small and focused.
- Use meaningful class and method names.
- Separate business logic from GUI code.
- Avoid duplicate code.
- Use interfaces where appropriate.
- Follow SOLID principles whenever practical.
- Handle exceptions gracefully.
- Validate all user inputs.

---

# Git Workflow

```
main
│
├── develop
│
├── feature/core
├── feature/admin
├── feature/patient
├── feature/doctor
└── feature/manager
```

- `main` contains stable releases.
- `develop` is the integration branch.
- Each member develops on their own feature branch.
- Merge into `develop` after testing.
- Merge `develop` into `main` only after all features are complete.

---

# Team Responsibilities

| Member | Responsibility |
|----------|----------------|
| Member 1 (Lead) | Architecture, Authentication, Shared Components, Notifications, Audit, **Admin Module**, Integration |
| Member 2 | Patient Module + Appointment Module |
| Member 3 | Doctor Module + Medical Records + Prescriptions + Inventory |
| Member 4 | Medical Manager + Billing + Reports |

---

# Future Scalability

The project is intentionally designed as a Modular Monolith so future improvements require minimal changes.

Potential future upgrades include:

- Replace TXT storage with MySQL or PostgreSQL.
- Replace Swing with JavaFX or a web frontend.
- Expose REST APIs.
- Convert modules into independent microservices if needed.

The overall architecture should support these changes with minimal modification to business logic.