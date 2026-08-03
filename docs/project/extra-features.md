---
title: Extra Features (Recommended)
---

# Extra Features (Recommended)

These features are not required by the coursework but should be implemented to improve the overall system quality while demonstrating additional Object-Oriented Programming concepts.

## 1. Notification System

Automatically generate notifications for important events.

Examples:
- Appointment booked
- Appointment cancelled
- Appointment rescheduled
- Prescription issued
- Lab request created
- Lab results available
- Doctor shift updated

Each user has an inbox to view unread and previous notifications.

Suggested Classes:
- Notification (abstract)
- AppointmentNotification
- PrescriptionNotification
- LabNotification
- NotificationService

Store in:
data/notifications.txt

---

## 2. Activity Log (Audit Trail)

Record important actions performed by users.

Examples:
- User login
- User registration
- Patient created
- Appointment booked
- Prescription issued
- Department created
- Consultation completed

Each log should include:
- Timestamp
- User ID
- Username
- User Role
- Action Description

Store in:
data/activity_log.txt

Suggested Classes:
- ActivityLog
- AuditService

---

## 3. Dashboard Statistics

Display real-time summary information after login.

Examples:
- Total Patients
- Total Doctors
- Today's Appointments
- Pending Appointments
- Revenue Today
- Total Departments
- Average Doctor Rating

Statistics should automatically update after system changes.

---

## 4. Appointment Conflict Detection

Prevent invalid appointment bookings.

Validation Rules:
- Doctor cannot have two appointments at the same time.
- Patient cannot book overlapping appointments.
- Booking outside doctor working hours is not allowed.
- Booking unavailable doctors is not allowed.

Display user-friendly validation messages.

---

## 5. Medicine Inventory Management

Maintain medicine stock levels.

Medicine Information:
- Medicine ID
- Name
- Quantity
- Minimum Stock
- Supplier

When a prescription is issued:
- Reduce medicine quantity automatically.

If stock falls below minimum level:
- Generate Low Stock notification.

Store in:
data/medicine_inventory.txt

Suggested Classes:
- Medicine
- InventoryService
- InventoryManager

---

# Additional Reports

Include extra reports:

- Most Active Doctors
- Highest Rated Doctors
- Most Common Prescriptions
- Medicine Stock Report
- Appointment Statistics
- Monthly Revenue Summary

---

# Additional Validation

Implement additional business rules:

- Prevent duplicate usernames.
- Prevent duplicate patient IDs.
- Validate phone numbers.
- Validate email format.
- Validate consultation dates.
- Validate appointment conflicts.
- Validate medicine stock before issuing prescriptions.

---

# Additional OOP Demonstration

The implementation should clearly demonstrate:

- Encapsulation
- Inheritance
- Abstraction
- Polymorphism
- Composition
- Aggregation
- Interfaces where appropriate
- Exception handling
- Separation of concerns

---

# Bonus UI Improvements

Improve usability with:

- Dashboard cards
- Search bars
- Table sorting
- Table filtering
- Confirmation dialogs before delete
- Success/Error notification dialogs
- Profile picture placeholder
- Modern color theme
- Status badges
- Icons for menu items (optional)

---

# Overall Goal

The finished application should feel like a small but professional desktop hospital management system suitable for academic demonstration while maintaining clean Object-Oriented design and readable code.