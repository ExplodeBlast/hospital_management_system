# Hospital Management System (HMS)
## Development Requirements

# Project Overview

Develop a desktop Hospital Management System (HMS) using Java Object-Oriented Programming.

The system is intended for an Object-Oriented Programming coursework and MUST prioritize:

- Clean OOP architecture
- Readable code
- Proper inheritance
- Encapsulation
- Polymorphism
- Abstraction
- Easy maintenance
- Text-file based storage
- Swing GUI

The code should be written as if it will be reviewed by lecturers.

---

# Development Constraints (MUST FOLLOW)

Language:
- Java 17+

GUI:
- Java Swing
- java.awt
- javax.swing

Storage:
- ONLY text files (.txt)
- NO databases
- NO SQLite
- NO MySQL
- NO Oracle
- NO MongoDB
- NO Hibernate

Architecture:
- MVC-style separation if possible
- Separate GUI, Models, Services, Storage

Program:
- Runs continuously until Exit selected
- Handle invalid inputs safely
- Never crash because of user input

---

# User Roles

There are exactly four user roles.

1. Admin Staff
2. Medical Manager
3. Doctor
4. Patient

Each role has different permissions.

---

# Login System

Implement:

- Login
- Logout
- Registration
- Password validation
- Role-based access

Store users inside:

data/users.txt

---

# User Model

Common fields:

- userID
- username
- password
- fullName
- gender
- phone
- email
- role

Use inheritance.

Base:

User

Children:

AdminStaff
MedicalManager
Doctor
Patient

---

# Admin Features

Admin can:

- Create users
- Edit users
- Delete users
- View users
- Assign doctors to managers
- Manage consultation rooms
- Manage wards
- Manage labs
- Manage X-Ray rooms
- Configure consultation rates
- Configure insurance providers

---

# Medical Manager Features

Medical Manager can:

- Edit profile
- Create departments
- Edit departments
- Delete departments
- Manage doctor shifts
- View hospital reports
- View revenue reports

---

# Doctor Features

Doctor can:

- Edit profile
- View appointments
- Record patient vital signs
- Record consultation notes
- Create prescriptions
- Request lab tests
- Request X-Ray
- Request imaging

---

# Patient Features

Patient can:

- Edit profile
- View doctors
- Book appointment
- Cancel appointment
- Reschedule appointment
- View medical history
- View prescriptions
- Submit doctor rating
- Submit comments

---

# Appointment System

Appointment contains:

- appointmentID
- patient
- doctor
- date
- time
- status

Status:

BOOKED
COMPLETED
CANCELLED
RESCHEDULED

---

# Medical Record

Medical Record includes:

- patient
- doctor
- visitDate
- vitalSigns
- diagnosis
- consultationNotes
- prescription
- labRequests
- imagingRequests

---

# Prescription

Fields:

- medicineName
- dosage
- duration
- notes

---

# Department

Fields:

- departmentID
- name
- description

Examples:

Cardiology
Neurology
Orthopedic
Dermatology

---

# Ward

Fields:

- wardID
- wardName
- capacity
- occupancy

---

# Doctor Shift

Fields:

- doctor
- day
- startTime
- endTime

---

# Billing

Support:

Consultation fee

Insurance

Final bill

Store:

- consultation fee
- insurance deduction
- final payable amount

---

# Feedback

Patients can submit

- rating (1-5)
- comment

Doctors cannot rate themselves.

---

# Reports

Generate reports including:

- Total patients
- Total doctors
- Total appointments
- Revenue summary
- Average doctor rating
- Department statistics

Display reports in Swing tables.

---

# Data Storage

Create data folder.

Example:

data/

users.txt

appointments.txt

medical_records.txt

prescriptions.txt

departments.txt

wards.txt

feedback.txt

billing.txt

doctor_shifts.txt

consultation_rates.txt

insurance.txt

Use simple delimiter format.

Example:

ID|Name|Phone|Role

---

# OOP Requirements

Must clearly demonstrate:

✓ Encapsulation

✓ Inheritance

✓ Abstraction

✓ Polymorphism

Avoid procedural code.

Business logic should NOT exist inside GUI classes.

---

# GUI Requirements

Use Swing.

Suggested screens:

Login

Register

Dashboard

Admin Dashboard

Doctor Dashboard

Manager Dashboard

Patient Dashboard

CRUD Forms

Appointment Form

Medical Record Form

Reports

Profile

Use:

JFrame

JPanel

JButton

JTable

JScrollPane

JTextField

JPasswordField

JComboBox

JOptionPane

MenuBar

---

# Project Structure

See [architecture.md](architecture.md) for the authoritative directory layout and module breakdown.

---

# Repository Layer

Responsible ONLY for:

Read TXT

Write TXT

Update TXT

Delete TXT

No business logic.

---

# Service Layer

Responsible for:

Validation

Searching

Sorting

Business rules

Calculations

Role permission checking

---

# Utility Classes

Examples:

FileManager

IDGenerator

Validator

DateUtil

SessionManager

Constants

---

# Coding Standards

Use meaningful names.

Small methods.

Comments only when necessary.

Avoid duplicated code.

Follow Java naming conventions.

---

# Error Handling

Never allow application crash.

Show user-friendly dialogs.

Validate:

Empty fields

Duplicate username

Invalid dates

Invalid numbers

Invalid login

Missing files

Corrupted records

---

# Optional Enhancements

If time permits:

- Search bar
- Filter appointments
- Sort tables
- Dark mode
- Export report
- Dashboard statistics
- Better UI styling

---

# Deliverables

The completed project must:

✓ Compile without errors

✓ Use Java Swing

✓ Use only TXT files

✓ Demonstrate OOP principles

✓ Have clean project structure

✓ Support all four user roles

✓ Include role-based permissions

✓ Include CRUD operations

✓ Include reports

✓ Be easy to understand for academic assessment

Priority:
1. Correct functionality
2. OOP implementation
3. Clean architecture
4. User-friendly GUI
5. Code quality