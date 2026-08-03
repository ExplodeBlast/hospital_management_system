# Code Guidelines

## Hospital Management System (HMS)

This document defines the coding standards and development philosophy for the Hospital Management System. The goal is to produce a clean, maintainable, and realistic university-level Object-Oriented Programming project.

> **Core Principle**
>
> Write code that demonstrates understanding of Object-Oriented Programming rather than enterprise software engineering.

---

# Development Philosophy

The project should look like it was developed by a team of university students who understand Java OOP concepts.

Prioritize:

- Readability
- Simplicity
- Maintainability
- Proper OOP Design
- Clear Business Logic

Avoid unnecessary complexity.

---

# Keep The Code Simple

Do **not** over-engineer the project.

Avoid creating unnecessary layers or classes that provide little value.

❌ Bad

```
AppointmentController
AppointmentService
AppointmentServiceImpl
AppointmentRepository
AppointmentRepositoryImpl
AppointmentFactory
AppointmentBuilder
AppointmentMapper
AppointmentDTO
```

✅ Good

```
Appointment.java
AppointmentService.java
AppointmentRepository.java
AppointmentUI.java
```

---

# Only Create Classes That Solve Problems

Every class should have a clear responsibility.

Do **not** create classes simply because a design pattern exists.

Bad example

```
DoctorStatistics
RevenueStatistics
AppointmentStatistics
```

Better

```
ReportService
```

```
generateDoctorReport()

generateRevenueReport()

generateAppointmentReport()
```

---

# Package Structure

Each module should remain small and self-contained.

Example

```
appointment/

    model/

    repository/

    service/

    ui/
```

Avoid enterprise package structures like

```
application/

domain/

infrastructure/

presentation/
```

---

# Design Patterns

Only use design patterns when they provide a real benefit.

Avoid adding patterns simply to make the project appear more advanced.

Generally avoid:

- Factory Pattern
- Builder Pattern
- Visitor Pattern
- Strategy Pattern
- Command Pattern
- Observer Pattern

Unless there is a genuine need.

---

# Method Size

Methods should be reasonably sized.

Avoid creating dozens of tiny methods containing only one or two lines unless the logic is reused.

Good example

```
bookAppointment()

- Validate patient
- Check doctor availability
- Detect conflicts
- Save appointment
- Generate notification
```

This is acceptable because the logic belongs together.

---

# Variable Naming

Use simple and meaningful names.

Good

```
patient

doctor

appointment

record

medicine

inventory
```

Avoid unnecessarily long names.

Bad

```
processedAppointmentCollection

validatedDoctorAppointmentRequest
```

---

# Class Naming

Use descriptive names.

Good

```
AppointmentService

InventoryService

ReportService

NotificationService

AuditService
```

Avoid names that are too generic.

```
Manager

Helper

Processor

DataHandler
```

---

# Comments

Write comments only when they explain **why** something exists.

Good

```java
// Prevent patients from booking multiple appointments at the same time.
```

Avoid comments that simply describe the code.

Bad

```java
// Loop through appointments.
```

---

# Error Handling

The application should never crash because of user input.

Always validate:

- Empty fields
- Invalid dates
- Invalid phone numbers
- Invalid email
- Duplicate usernames
- Duplicate IDs
- Appointment conflicts

Display clear Swing dialogs instead of stack traces.

---

# Business Logic

Business logic belongs inside the Service Layer.

```
UI

↓

Service

↓

Repository

↓

TXT File
```

Never place business logic inside Swing forms.

Bad

```
LoginFrame.java

↓

Reads TXT file

↓

Validates password

↓

Creates User

↓

Displays Dashboard
```

Better

```
LoginFrame

↓

AuthenticationService

↓

UserRepository
```

---

# Repository Responsibilities

Repositories should only:

- Read TXT files
- Write TXT files
- Update TXT files
- Delete TXT files

Repositories should **not** perform business validation.

---

# Service Responsibilities

Services should handle:

- Validation
- Business Rules
- Calculations
- Permission Checks
- Searching
- Sorting
- Notifications
- Activity Logging

---

# UI Responsibilities

Swing UI classes should only:

- Display information
- Collect user input
- Call service methods
- Display success or error messages

UI should never access TXT files directly.

---

# Keep The GUI Practical

Do not spend excessive time making the interface visually complex.

Focus on:

- Clean layouts
- Readable forms
- Functional navigation
- User-friendly dialogs

---

# OOP Principles

The project should clearly demonstrate:

- Encapsulation
- Inheritance
- Abstraction
- Polymorphism
- Composition
- Separation of Concerns

Use interfaces only where they provide genuine value.

Do not create interfaces for every class.

---

# Code Consistency

Maintain a consistent coding style across the project.

Examples:

```
camelCase

PascalCase

UPPER_CASE_CONSTANTS
```

Use meaningful package names.

Keep indentation consistent.

---

# Avoid AI-Like Overengineering

The project should feel like a well-written university assignment, not an enterprise framework.

Avoid:

- Excessive abstraction
- Deep inheritance hierarchies
- Unnecessary interfaces
- Complex generic programming
- Large numbers of helper classes
- Classes created solely to demonstrate design patterns

Prefer straightforward, understandable implementations.

---

# Development Checklist

Before committing code, ensure:

- Class has a single responsibility.
- Business logic is in the Service layer.
- Repository only handles file operations.
- UI contains no business logic.
- Variable names are meaningful.
- Methods remain reasonably sized.
- User input is validated.
- Exceptions are handled gracefully.
- Code is readable without excessive comments.
- No duplicate code exists.

---

# Final Goal

Every team member should be able to understand another member's code without requiring extensive explanation.

The finished project should demonstrate solid Object-Oriented Programming principles while remaining simple, maintainable, and appropriate for a university coursework submission.