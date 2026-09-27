# Manual Test Guide

Click-through checks for every role, using the demo data in `data/seed/`.

## Running the app

The app reads and writes `data/*.txt` relative to the folder it starts in, so start it from the project root (the functional tests use `test-sandbox/` instead and never touch `data/`).

```bash
javac -d bin $(find src -name "*.java")
java -cp bin app.Main
```

In VS Code you can also open `src/app/Main.java` and click **Run**.

## Resetting the data

1. Close the app.
2. Copy the clean seed back: `cp data/seed/*.txt data/`
3. Start the app again.

- The data as it was before seeding is kept in `data/backup-2026-09-27/`.
- The data as it was just before the medicine list was added is kept in `data/backup-2026-09-27-before-medicines/`.
- The shifts and upcoming appointments are dated for the week of 2026-09-28. Booking only offers future shifts, so if you test much later than that, the date lists will be empty. Reseed or add new shifts as the manager first.
- `data/seed/` is tracked in git, so everyone gets the same demo data. The backup folders are gitignored and only exist on the machine that made them.

## Accounts

The seeded accounts all use the password `Password123`, except `pat.new`. You can log in with either the username or the user ID.

| Role | Username | User ID | Password | Notes |
| --- | --- | --- | --- | --- |
| Admin | admin2 | U007 | Password123 | Nurul Huda binti Ismail |
| Manager | mgr.wong | U008 | Password123 | Manages dr.lim and dr.aisha |
| Doctor | dr.lim | U009 | Password123 | General Medicine, RM 80 |
| Doctor | dr.aisha | U010 | Password123 | Cardiology, RM 150 |
| Doctor | dr.kumar | U011 | Password123 | Orthopaedics, RM 90, **no manager** |
| Patient | pat.ali | U013 | Password123 | Ali bin Hassan, has history |
| Patient | pat.mei | U014 | Password123 | Tan Mei Ling, has history |
| Patient | pat.raj | U015 | Password123 | Rajesh a/l Muthu, no completed visits |
| Patient | pat.new | U012 | Temp1234 | Siti Aminah binti Yusof, must change password |

U001 to U006 are the accounts that existed before seeding. Their passwords are whatever they were before; U001's is no longer the default `admin`.

## Seeded data at a glance

| ID | Patient | Doctor | Date / time | Status |
| --- | --- | --- | --- | --- |
| APT002 | pat.ali | dr.lim | 2026-09-22 10:00 | COMPLETED (MR001, PR001-PR002, bill B001: RM 80 - RM 30 Basic Health Plan = RM 50) |
| APT003 | pat.mei | dr.lim | 2026-09-23 14:30 | COMPLETED (MR002, PR003-PR004, bill B002: RM 80) |
| APT004 | pat.ali | dr.aisha | 2026-09-24 15:00 | COMPLETED (MR003, PR005, bill B003: RM 150) |
| APT005 | pat.mei | dr.aisha | 2026-09-27 10:00 | BOOKED, ready for a consultation |
| APT006 | pat.ali | dr.lim | 2026-09-29 09:30 | BOOKED |
| APT007 | pat.mei | dr.aisha | 2026-09-30 10:00 | BOOKED |
| APT008 | pat.mei | dr.lim | 2026-10-02 14:00 | CANCELLED |
| APT009 | pat.raj | dr.kumar | 2026-09-28 09:00 | BOOKED |
| APT010 | pat.raj | dr.lim | 2026-10-01 10:30 | BOOKED |

Upcoming shifts:

- dr.lim: 09-28 09:00-12:00; 09-29 09:00-12:00 and 14:00-17:00; 10-01 09:00-12:00; 10-02 14:00-17:00.
- dr.aisha: 09-28 14:00-17:00; 09-30 09:00-12:00; 10-01 14:00-17:00; 10-03 09:00-12:00.
- dr.kumar: 09-28 09:00-12:00; 09-30 14:00-17:00; 10-02 09:00-12:00.

Past shifts (SH014-SH016) cover the completed visits.

Other seeded data:

- Feedback: pat.mei rated dr.lim 5/5. pat.ali has not rated anyone.
- Medicines (Admin > **Medicine Management**):

  | ID | Medicine | Price |
  | --- | --- | --- |
  | M001 | Paracetamol 500mg | RM 5.50 |
  | M002 | Loratadine 10mg | RM 12.00 |
  | M003 | Amoxicillin 250mg | RM 18.50 |
  | M004 | Amlodipine 5mg | RM 25.00 |
  | M005 | Propranolol 10mg | RM 15.00 |
  | M006 | Omeprazole 20mg | RM 20.00 |
  | M007 | Cetirizine 10mg | RM 9.50 |
  | M008 | Ibuprofen 400mg | RM 8.00 |

- Insurance plans:
  - I002 Basic Health Plan: pays up to RM 30 of the consultation fee and covers Paracetamol 500mg.
  - I003 Premium Health Plan: pays up to RM 100 of the consultation fee and covers Paracetamol 500mg, Loratadine 10mg, Amoxicillin 250mg and Propranolol 10mg.
- How a bill is worked out: the patient is charged the consultation fee plus the price of every medicine prescribed at the visit. Insurance pays up to its RM amount of the fee, plus the full price of each medicine the plan covers. The patient pays the rest.
- The seeded prescriptions PR001-PR005 are linked to the medicine list. The seeded bills B001-B003 were made before medicines had prices, so their Medicines amount is RM 0.00. Each is linked to its appointment (APT002, APT003 and APT004).
- A password reset request from pat.raj is waiting in the admins' notifications.

**Suggested order:** do the Manager section before Admin step A6, because A6 gives dr.kumar a manager. Do Admin step A4 last, because it changes pat.raj's password. A7 and A8 don't change anything D1 needs, as long as you leave the Premium Health Plan and medicines M005 and M006 alone.

## Login screen

**L1. Forgot Password**
1. On the login window, click **Forgot Password?**.
2. Enter `pat.mei` and click OK.
   - Expected: "If that account exists, an admin has been asked to reset its password."
3. Click **Forgot Password?** again, enter `no.such.user` and click OK.
   - Expected: exactly the same message, so the screen doesn't reveal which usernames exist.
4. Click **Forgot Password?**, leave the box empty and click OK.
   - Expected: "Please enter your user ID or username."
5. Log in as `admin2` and open **Notifications**.
   - Expected: "Tan Mei Ling (U014) asked for a password reset." There is no entry for the unknown username.

**L2. Wrong password**
1. Log in as `pat.ali` with the password `wrong`.
   - Expected: "Invalid user ID, username or password."

## Forced password change

**F1. pat.new**
1. Log in as `pat.new` with `Temp1234`.
   - Expected: a "Set a New Password" dialog appears with the message "You must set a new password before you continue."
2. Click **Cancel**.
   - Expected: you are back on the login window and not logged in.
3. Log in again, then enter `abc` in both fields.
   - Expected: "New password must be at least 6 characters."
4. Enter `NewPass1` and `NewPass2`.
   - Expected: "New passwords do not match."
5. Enter `Temp1234` in both fields.
   - Expected: "The new password must be different from the current one."
6. Enter `Welcome123` in both fields.
   - Expected: the Patient Dashboard opens, and the header shows **Notifications (1)** in red (the welcome message).
7. Log out, then log in with `Temp1234`.
   - Expected: this fails. `Welcome123` works, with no dialog.

**F2. Default admin (optional, needs an empty data folder)**
1. Close the app and move `data/*.txt` somewhere else.
2. Start the app. It creates `admin` (U001) with the password `admin`.
3. Log in as `admin` / `admin`.
   - Expected: the "Set a New Password" dialog appears, because `admin` is shorter than 6 characters.
4. Close the app and copy `data/seed/*.txt` back into `data/`.

## Admin (log in as admin2)

**A1. Unread badge and reading notifications**
1. Log in.
   - Expected: the header shows **Notifications (5)** in red: the welcome message, 3 new-patient registrations and the pat.raj reset request. It shows (6) if you did L1 first.
2. Click it.
   - Expected: unread rows start with `[UNREAD]`.
3. Select a row, click **Mark as Read**, then click **Close**.
   - Expected: the badge drops to (4).
4. Mark every row as read and click **Close**.
   - Expected: the button reads **Notifications** again, in the normal colour.

**A2. Create a user**
1. Click **User Management** > **Add**.
2. Fill in:
   - Username: `dr.farah`
   - Initial Password: `Start123`
   - Full Name: `Dr. Farah binti Osman`
   - Gender: `F`
   - Phone: `0123456710`
   - Email: `farah.osman@hms.my`
   - Role: `DOCTOR`
   - Consultation Rate (doctors only): `100`
3. Click OK.
   - Expected: "User added successfully." with the new user ID (e.g. U016).
4. Log out and log in as `dr.farah` / `Start123`.
   - Expected: the "Set a New Password" dialog appears, because users created by an admin must change their password.

**A3. Edit your own name**
1. In **User Management**, select the U007 row and click **Edit**.
2. Change Full Name to `Nurul Huda Ismail` and click OK.
   - Expected: "User details updated successfully." The header at the top-left changes to "Welcome, Nurul Huda Ismail" straight away.
3. Alternatively, use **Profile**, change **Full Name:**, then click **Save Changes** and enter your password.
   - Expected: the header updates the same way.

**A4. Reset a password (do this last)**
1. In **User Management**, select U015 (pat.raj) and click **Reset Password**, then **Yes**.
   - Expected: a "Password Reset" dialog shows an 8-character temporary password.
2. Select U007 (yourself) and click **Reset Password**, then **Yes**.
   - Expected: "Use Change Password in your profile to change your own password."
3. Log out and log in as `pat.raj` with the temporary password.
   - Expected: the "Set a New Password" dialog appears.
4. Set the password to `Password123`.
   - Expected: the dashboard opens with **Notifications (1)**: "An admin reset your password...".

**A5. Check the manager assignments**
1. Click **Doctor Managers**.
   - Expected: U009 and U010 show manager U008 (Wong Kah Hoe), U002 shows U004, and U003, U006 and U011 show `(none)`.

**A6. Assign a manager (do this after the Manager section)**
1. On **Doctor Managers**, click **Add**.
   - Expected: the Doctor list only shows the doctors without a manager: U003, U006 and U011.
2. Choose `U011 - Dr. Kumar a/l Selvaraj` and `U008 - Wong Kah Hoe`, then click OK.
   - Expected: "Doctor assigned to manager successfully." Both dr.kumar and mgr.wong get an ASSIGNMENT notification.
3. Log in as `mgr.wong` again.
   - Expected: dr.kumar now appears in the Doctor Shifts dropdown and his shifts SH011-SH013 appear in the roster.

**A7. Medicine Management**
1. Click **Medicine Management**.
   - Expected: the 8 seeded medicines M001-M008 with their prices, e.g. M001 Paracetamol 500mg RM 5.50.
2. Click **Add**, enter Name `Salbutamol inhaler 100mcg` and Price (RM) `28.50`, then click OK.
   - Expected: "Medicine added successfully." A new row M009 shows RM 28.50.
3. Click **Add** and enter Name `paracetamol 500MG` and Price (RM) `5`, then click OK.
   - Expected: "A medicine called Paracetamol 500mg already exists." The form stays open.
4. Change the Name to `Aspirin 100mg` and the Price (RM) to `0`, then click OK.
   - Expected: "Price must be a number greater than zero." Click **Cancel**.
5. Select M009, click **Edit**, change Price (RM) to `30` and click OK.
   - Expected: "Medicine updated successfully." M009 now shows RM 30.00.
6. Select M001 (Paracetamol 500mg), click **Delete**, then **Yes**.
   - Expected: "Medicine M001 is covered by the insurance plan Basic Health Plan. Remove it from the plan first." The row stays.
7. Select M004 (Amlodipine 5mg), click **Delete**, then **Yes**.
   - Expected: "Medicine M004 has already been prescribed, so it cannot be deleted." It was prescribed on PR005.
8. Select M009, click **Delete**, then **Yes**.
   - Expected: the row is gone.

**A8. Insurance covered medicines**
1. Click **Insurance Management**.
   - Expected: the **Covered Medicines** column shows "Paracetamol 500mg" for I002 Basic Health Plan and "Paracetamol 500mg, Loratadine 10mg, Amoxicillin 250mg, Propranolol 10mg" for I003 Premium Health Plan.
2. Select I002 and click **Edit**.
   - Expected: under "Covered Medicines (Ctrl+click to choose several):", Paracetamol 500mg is already selected.
3. Click OK without changing anything.
   - Expected: "No changes were made to the insurance plan."
4. Ctrl+click `Cetirizine 10mg` so both it and Paracetamol 500mg are selected, then click OK.
   - Expected: "Insurance plan updated successfully." The row now shows "Paracetamol 500mg, Cetirizine 10mg".

Do not edit the Premium Health Plan, because D1's bill depends on what it covers.

## Patient

**P1. Book with the dropdowns (pat.raj)**
1. Click **Book Appointment**.
2. For **Select Doctor:**, choose `U003 - 4323`.
   - Expected: Date shows "No available dates" and Time shows "No free times", because that doctor has no shifts.
3. Click **Book Appointment**.
   - Expected: "This doctor has no upcoming shifts. Please choose another doctor."
4. Choose `U009 - Dr. Lim Wei Jie`.
   - Expected: Date only lists 2026-09-28, 2026-09-29, 2026-10-01 and 2026-10-02. The past shifts on 09-22 and 09-23 are not listed.
5. Pick 2026-09-29.
   - Expected: the times are 09:00-11:30 and 14:00-16:30 in 30-minute steps, and 09:30 is missing because pat.ali already has it.
6. Pick 2026-10-01.
   - Expected: 10:30 is missing, because it is pat.raj's own APT010.
7. Go back to 2026-09-29, pick 10:00 and click **Book Appointment**.
   - Expected: "Appointment booked successfully!" with a new ID, and 10:00 disappears from the Time list.
8. Log in as dr.lim.
   - Expected: a new "Rajesh a/l Muthu booked an appointment..." notification.

**P2. Reschedule (pat.mei)**
1. Click **My Appointments**, select APT007 and click **Reschedule Selected**.
2. For "New date:", choose 2026-10-01. For "New time:", choose 14:00.
   - Expected: "Appointment rescheduled successfully." The status becomes RESCHEDULED.
3. Log in as dr.aisha.
   - Expected: a notification "Tan Mei Ling moved the appointment on 2026-09-30 at 10:00 to 2026-10-01 at 14:00 (APT007)."

Do not reschedule APT005, because D1 needs it.

**P3. Cancel (pat.ali)**
1. Click **My Appointments**, select APT006 and click **Cancel Selected**, then **Yes**.
   - Expected: "Appointment cancelled successfully." The status becomes CANCELLED, and **Cancel Selected** and **Reschedule Selected** are greyed out for that row.
2. Log in as dr.lim.
   - Expected: "Ali bin Hassan cancelled the appointment on 2026-09-29 at 09:30 (APT006)."
3. As any patient, open **Book Appointment** for dr.lim on 2026-09-29.
   - Expected: 09:30 is offered again.

**P4. View history (pat.ali)**
1. Open **Medical History**.
   - Expected: MR001 (2026-09-22, dr.lim U009, "Upper respiratory tract infection") and MR003 (2026-09-24, dr.aisha U010, "Stage 1 hypertension", Lab "Lipid profile, fasting blood sugar").
2. Open **My Prescriptions**.
   - Expected: PR001 Paracetamol 500mg, PR002 Loratadine 10mg and PR005 Amlodipine 5mg.
3. Open **My Bills**.
   - Expected:
     - B001: Appointment APT002, Consultation Fee RM 80.00, Medicines RM 0.00, Insurance Deduction RM 30.00, Final Payable RM 50.00.
     - B003: APT004, RM 150.00 / RM 0.00 / RM 0.00 / RM 150.00.
     - "Total payable: RM 200.00".
4. Log in as pat.mei and open the same pages.
   - Expected: she only sees her own data: MR002, PR003 Amoxicillin 250mg, PR004 Paracetamol 500mg and B002 (APT003) RM 80. After D1 she also has B004 (APT005).

**P5. Rate a doctor (pat.ali)**
1. Open **Rate Doctor**.
   - Expected: **Select Doctor:** lists `U009 - Dr. Lim Wei Jie` and `U010 - Dr. Aisha binti Rahman`, the two doctors with a COMPLETED visit.
2. Pick U010, leave **Comments:** empty and click **Submit Feedback**.
   - Expected: "Please enter a comment."
3. Set Rating 4, enter a comment and click **Submit Feedback**.
   - Expected: "Feedback submitted successfully!"
4. Log in as dr.aisha.
   - Expected: "A patient rated you 4/5."
5. Log in as mgr.wong.
   - Expected: "Dr. Aisha binti Rahman (U010) was rated 4/5 by a patient."
6. Open **View Doctors**.
   - Expected: dr.lim shows an Average Rating of 5.00 with a Feedback Count of 1, and dr.aisha shows 4.00 with 1. Doctors nobody has rated show "No ratings".

**P6. Rating is blocked without a completed visit (pat.raj)**
1. Open **Rate Doctor**.
   - Expected: the dropdown only says "No doctors available".
2. Click **Submit Feedback**.
   - Expected: "No doctors available to rate."
   - Why: pat.raj's appointments are all BOOKED. A patient can only rate a doctor after a COMPLETED appointment with that doctor.

## Doctor

**D1. Complete a consultation (dr.aisha)**
1. Log in.
   - Expected: the header shows a red **Notifications (8)** badge: the welcome message, department, manager, 4 shifts and pat.mei's booking. The count is higher if you did P2 or P5 first.
2. Click **My Appointments**.
   - Expected: APT004 is COMPLETED, and APT005 (2026-09-27 10:00) and APT007 are BOOKED.
3. Select APT007 and click **Start Consultation**.
   - Expected: "This appointment is on 2026-09-30. A consultation can only be recorded on or after the appointment date." If you did P2, the date shown is 2026-10-01.
4. Select APT004 and click **Start Consultation**.
   - Expected: "Only booked or rescheduled appointments can start a consultation."
5. Select APT005 and click **Start Consultation**.
   - Expected: the consultation form opens with Patient ID U014 and today's Visit Date.
6. Fill in the vitals:
   - Blood Pressure Systolic: `118`
   - Diastolic: `76`
   - Temperature: `37.0`
   - Heart Rate: `80`
7. Fill in the clinical notes:
   - Diagnosis: `Benign palpitations`
   - Consultation Notes: `ECG normal. Reduce caffeine.`
8. Add two medicines. **Medicine** is a dropdown of the medicine list, so you pick the medicine instead of typing it.
   - Medicine: choose `Propranolol 10mg (RM 15.00)`
   - Dosage: `1 tablet twice daily`
   - Duration: `14 days`
   - Click **Add Medicine**.
     - Expected: a row with ID M005 appears under **Medicines Prescribed**, and Medicine goes back to "Select a medicine".
   - Medicine: choose `Omeprazole 20mg (RM 20.00)`
   - Dosage: `1 capsule once daily before breakfast`
   - Duration: `14 days`
   - Click **Add Medicine**.
     - Expected: a second row, M006.
9. Set **Patient Insurance** to `Premium Health Plan` and click **Save Consultation**.
   - Expected:
     ```
     Consultation saved as MR004
     Bill B004 for appointment APT005
     Consultation fee: RM 150.00
     Medicines: RM 35.00
     Insurance pays: RM 115.00
     Patient pays: RM 70.00
     ```
   - Why: the total is RM 150.00 + RM 15.00 + RM 20.00 = RM 185.00. Premium pays RM 100.00 of the fee and all of Propranolol (RM 15.00), but it does not cover Omeprazole. RM 185.00 - RM 115.00 = RM 70.00.
   - The **Medical History** page opens.
10. Log in as pat.mei.
    - Expected: 4 new notifications:
      - 2 PRESCRIPTION, for PR006 Propranolol 10mg and PR007 Omeprazole 20mg.
      - BILLING: "New bill B004 for your consultation with Dr. Aisha binti Rahman (APT005): RM 185.00 in total, RM 70.00 to pay."
      - "Your consultation with Dr. Aisha binti Rahman on 2026-09-27 is complete (APT005)."
    - APT005 is COMPLETED, and dr.aisha now appears in her **Rate Doctor** list.
    - **My Bills** shows B004: APT005, RM 150.00 / RM 35.00 / RM 115.00 / RM 70.00, and "Total payable: RM 150.00" (RM 80.00 for B002 plus RM 70.00).

**D2. Input checks**

Try these on the APT005 form before you click **Save Consultation** in D1 step 9. APT005 is dr.aisha's only appointment that can be consulted today, and a failed check saves nothing.

- Leave the vitals empty and click **Save Consultation**.
  - Expected: a message that the field is required.
- Leave Medicine on "Select a medicine", type a Dosage and Duration and click **Add Medicine**.
  - Expected: "Medicine is required."
- Choose a medicine but don't click **Add Medicine**, then save.
  - Expected: "Press Add Medicine to add the medicine you chose, or clear those fields."
- Set Systolic `70` and Diastolic `90`.
  - Expected: "Systolic blood pressure must be higher than diastolic."

## Manager (log in as mgr.wong)

**M1. Only assigned doctors**
1. Log in.
   - Expected: **Notifications (4)** (the welcome message, 2 doctor assignments and dr.lim's 5/5 rating).
2. Click **Doctor Shifts**.
   - Expected:
     - The **Doctor:** dropdown lists only `Dr. Lim Wei Jie (U009)` and `Dr. Aisha binti Rahman (U010)`.
     - The Doctor Shift Roster shows only their shifts.
     - dr.kumar (U011) and his shifts SH011-SH013 are absent, because no admin has assigned him to a manager. His shifts were seeded directly, and until A6 no manager can edit them.

**M2. Create a shift**
1. Choose Dr. Lim Wei Jie. Click the Date field and pick 2026-10-05, set Start to 09:00 and End to 12:00, then click **Add Shift**.
   - Expected: "Shift added." A new row appears.
2. Log in as dr.lim.
   - Expected: "You have a new shift on 2026-10-05 from 09:00 to 12:00 (SH0xx)."
3. As a patient, open **Book Appointment**.
   - Expected: 2026-10-05 is now offered for dr.lim.

**M3. Invalid shifts**
- Add a shift for dr.lim on 2026-09-29 from 10:00 to 11:00.
  - Expected: "This doctor already has an overlapping shift on 2026-09-29."
- Set End to earlier than Start.
  - Expected: "End time must be after start time."
- Select SH014 (2026-09-22) and click **Update Selected**.
  - Expected: "Shifts cannot be set on a past date."

**M4. Update and delete a shift**
1. Select the shift made in M2, change End to 13:00 and click **Update Selected**.
   - Expected: "Shift updated." dr.lim gets "Your shift on 2026-10-05 from 09:00 to 12:00 has moved to 2026-10-05 from 09:00 to 13:00 (...)."
2. Select it again, click **Delete Selected** and then **Yes**.
   - Expected: the row is gone. dr.lim gets "Your shift on 2026-10-05 from 09:00 to 13:00 (...) was cancelled."

Delete only the shift you added. The seeded shifts have appointments booked in them.

**M5. Revenue**
1. Go back and click **Revenue**.
   - Expected, before D1:
     - Total Bills 3.
     - Consultation fees billed RM 310.00.
     - Medicines billed RM 0.00.
     - Revenue (fees and medicines billed) RM 310.00.
     - Paid by insurance RM 30.00.
     - Paid by patients RM 280.00.
   - After D1, these become 4, RM 460.00, RM 35.00, RM 495.00, RM 145.00 and RM 350.00.
   - The Bills table has **Appointment** and **Medicines** columns. After D1, B004 shows APT005, U014, RM 150.00, RM 35.00, RM 115.00 and RM 70.00.
