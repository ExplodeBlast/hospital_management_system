# Using the shared code

For Members 2–4. Member 1 has built the storage, validation, login, audit and
notification machinery — this page is how you call it, so you never have to write
any of it yourself.

Read [code-guidelines.md](code-guidelines.md) for style. This page is about
*what to call and when*.

---

## The one rule: UI → Service → Repository

```
YourDashboard / your JPanel      ← Swing only. No file access, no business rules.
        ↓
YourService                      ← the rules: validation, conflict checks, permissions
        ↓
YourRepository                   ← reads/writes one .txt file, nothing else
        ↓
FileManager                      ← already written, don't touch
```

**Never call `FileManager` from a UI class**, and never put a rule ("you can't
book two appointments at the same time") in a button handler. If a marker opens
your dashboard file and finds `FileManager.readLines(...)` in it, that's a lost
mark against [architecture.md](../project/architecture.md).

The practical test: could someone use your feature from a different screen
without copy-pasting your logic? If not, the logic is in the wrong place.

---

## requireRole — who may call this

The first line of every public service method, reads included:

```java
public List<Ward> getAllWards() {
    SessionManager.requireRole("ADMIN");
    return wardsRepository.findAll();
}
```

It throws `SecurityException` if nobody is logged in or the role is not in the
list, and otherwise returns the logged-in `User`, so keep it when you need the
user:

```java
User current = SessionManager.requireRole("PATIENT");
if (!current.getUserID().equals(patientId)) {
    throw new SecurityException("You can only book appointments for yourself.");
}
```

- **List every role that may call it.** `requireRole("PATIENT", "DOCTOR", "ADMIN", "MANAGER")`,
  or `requireRole(User.ROLES)` for "anyone logged in".
- **The role is not enough when a user may only touch their own rows.** Check
  ownership after it, as above: a patient's own appointments and bills, a
  doctor's own records, a manager's assigned doctors.
- **Hiding a button is not a check.** The service is the only place it counts.
- Panels call services in their constructors, so a screen built for the wrong
  role throws as it is built. That is how the tests check it.

The one method that runs with nobody logged in is
`AuthenticationService.register` for a `PATIENT` (the Register screen). For
any other role it calls `requireRole("ADMIN")`.

---

## Which exception to throw

| Throw | When | Example message |
| --- | --- | --- |
| `IllegalArgumentException` | The input or request breaks a rule. The message is shown to the user as-is. | `"Occupancy cannot exceed capacity."` |
| `SecurityException` | Wrong role, or not your data. `requireRole` throws it for you. | `"You can only view your own bills."` |
| `IllegalStateException` | Something other than the input stopped it: missing setup, or a save that failed partway through a multi-step job such as a consultation. | `"Your consultation rate has not been set…"` |
| return `null` / `false` | A single repository write failed. The UI shows its own "could not be saved". | |

Write the message for the person reading it: a full sentence that says what to
fix. The UI catches and shows it, nothing more:

```java
try {
    if (wardService.addWard(name, capacity, occupancy) == null) {
        UiHelpers.error(this, "Add Failed", "Failed to save the ward.");
        return;
    }
} catch (IllegalArgumentException | SecurityException e) {
    UiHelpers.error(this, "Invalid Input", e.getMessage());
}
```

---

## AuditService — record what a user *did*

```java
new AuditService().logActivity(user, "Booked appointment A003 with Dr Wong");
```

That's the whole API. It writes a timestamped row to `activity_log.txt` with the
user's ID, username and role filled in automatically — you only supply the
sentence.

### When to log

| Log it | Don't log it |
| --- | --- |
| Creating a record (booking, prescribing, adding a ward) | Viewing a list or opening a screen |
| Updating a record (rescheduling, editing a profile) | Switching pages / clicking around |
| Deleting a record (cancelling, removing a user) | A validation error the user immediately fixed |
| Anything an admin does to *someone else's* data | Anything that changed nothing |

The rule of thumb: **log the things you'd want to prove happened.** The log is
evidence of changes, not a record of clicks — if every page view goes in, the
real events get buried.

Login, logout, registration, profile changes, every Admin change and every
shift change are logged. Appointments, consultations and ratings are not yet.
**Every write your module does needs a line adding**, and it's one line, at the
end of the service method that did the work:

```java
public boolean cancelAppointment(String appointmentId) {
    boolean ok = appointmentRepository.delete(appointmentId);
    if (ok) {
        new AuditService().logActivity(SessionManager.getCurrentUser(),
                                       "Cancelled appointment " + appointmentId);
    }
    return ok;
}
```

Log **after** the operation succeeded, and only if it succeeded — a log line for
something that failed is worse than no line.

---

## NotificationService — tell a user what *happened to them*

```java
NotificationService notifications = new NotificationService();

notifications.send("U002", "APPOINTMENT", "Chen booked 10:00 AM on 2026-08-05");
List<Notification> inbox = notifications.getInbox(user.getUserID());
notifications.markAsRead(notification);
```

`send` generates the ID and timestamp and marks it unread — you supply only the
recipient, the type and the message.

### Audit vs notification

They're easy to confuse. The distinction:

- **Audit** = what *you* did. Written for staff/markers, nobody is told.
- **Notification** = what happened *to someone else*, that they'd want to know.

So when a patient books an appointment: audit it against the patient, and
*notify the doctor*. Don't notify the patient — they just did it, they know.

**Never notify someone about their own action.** That's the most common mistake
and it makes the inbox useless.

### Type strings

Use one of these four:

```
APPOINTMENT    booking, cancellation, reschedule
PRESCRIPTION   new prescription, refill
LAB            lab or imaging results ready
SYSTEM         account changes, low stock, anything else
```

The `type` column is plain `TEXT` — nothing in the code enforces this list, so
it's a team convention. Stick to it anyway: whoever builds filtering or reports
later will rely on it, and a stray `"appointment"` in lowercase won't match.

The user's Notifications button already exists in the dashboard header, so
anything you `send` shows up with no UI work from you.

---

## Writing your own repository

One repository per `.txt` file. Copy this shape — it's
[UserRepository](../../src/shared/repository/UserRepository.java) with the names
changed:

```java
public class AppointmentRepository {

    private static final String FILE_PATH = FileConstants.APPOINTMENTS_FILE;

    public Appointment findById(String appointmentId) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment a = Appointment.fromLine(line);
            if (a == null) continue;              // skip a malformed row rather than crash
            if (a.getAppointmentId().equals(appointmentId)) return a;
        }
        return null;
    }

    public boolean add(Appointment a) {
        return FileManager.addLine(FILE_PATH, a.toLine());
    }

    public boolean update(Appointment a) {
        for (String line : FileManager.readLines(FILE_PATH)) {
            Appointment existing = Appointment.fromLine(line);
            if (existing == null) continue;
            if (existing.getAppointmentId().equals(a.getAppointmentId())) {
                return FileManager.editLine(FILE_PATH, line, a.toLine());   // note: `line`
            }
        }
        return false;
    }
}
```

Four things in there are not optional:

1. **Instance methods, not static.** Every repository in the project is
   instance-based and every service holds one as a field. Don't be the odd one out.
2. **`if (x == null) continue;`** — `fromLine` returns `null` for a corrupt row.
   Skipping keeps one bad line from killing the whole screen.
3. **In `update`, pass the `line` from the loop** to `editLine`, not a rebuilt
   string. `editLine` matches the *exact* old line; anything reconstructed from a
   modified object won't match and the update silently does nothing.
4. **Match on the ID**, never on a name, email or date — those are editable, and
   matching on a field the user just changed updates the wrong row.

Deleting is the same as `update` but ends in
`FileManager.deleteLine(FILE_PATH, line)`.

## Writing your own service

Hold the repository as a field, put the rules here, and return something the UI
can show:

```java
public class AppointmentService {

    private final AppointmentRepository appointmentRepository = new AppointmentRepository();

    public Appointment book(String patientId, String doctorId, String date, String time) {
        User current = SessionManager.requireRole("PATIENT");      // ← who may call it
        if (!Validator.isValidDate(date)) {
            throw new IllegalArgumentException("Invalid date. Use YYYY-MM-DD.");
        }
        if (hasClash(doctorId, date, time)) {                       // ← the business rule
            throw new IllegalArgumentException("The doctor is already booked at that time.");
        }

        String id = CreateNewID.newID(FileConstants.APPOINTMENTS_FILE, "APT");
        Appointment a = new Appointment(id, patientId, doctorId, date, time, "BOOKED");

        if (!appointmentRepository.add(a)) return null;             // ← storage failed

        new AuditService().logActivity(current, "Booked appointment " + id);
        new NotificationService().send(doctorId, "APPOINTMENT",
                                       "New appointment on " + date + " at " + time);
        return a;
    }
}
```

Throw for a broken rule, return `null` (or `false`) only when the write itself
failed — see [Which exception to throw](#which-exception-to-throw). Don't open a
`JOptionPane` from inside a service — services must not know that Swing exists.

## Two helpers you'll need

**Who is logged in:**
```java
User current = SessionManager.getCurrentUser();
```
In a dashboard subclass you already have `user` as a protected field — use that.

**A new ID** — returns the next one for that file, e.g. `APT004`:
```java
String id = CreateNewID.newID(FileConstants.APPOINTMENTS_FILE, "APT");
```
Prefixes in use: `U` users, `APT` appointments, `MR` medical records,
`PR` prescriptions, `B` billing, `D` departments, `W` wards, `I` insurance,
`CR`/`L`/`XR` facilities, `SH` shifts, `N` notifications. Pick one nobody else uses.

**An ID is never reused.** `CreateNewID` takes the higher of the biggest ID in
the file and the last one it handed out, recorded in `data/id_counters.txt`, and
adds one. Deleting the newest row does not free its ID, so an old reference can
never point at a new record. Always get IDs from `newID`; never work out the
next one yourself or edit `id_counters.txt`. If the data file itself is missing,
the count starts again at 1 — that's a fresh data set.

---

## Data rules that will bite you

These are properties of the flat-file storage. Breaking them doesn't cause a
compile error — it causes data that quietly disappears.

### 1. `|` and newlines in free text — handled for you

`|` separates columns, so a consultation note containing one used to produce a
row with too many fields, and `fromLine` returned `null` — the record silently
vanished from every list with no error anywhere.

**This is now handled centrally.** `FileManager.joinLine` escapes `|`, `%`, CR
and LF when writing, and `FileManager.splitLine` decodes them on read. Every
model already goes through both, so **you do not need to strip or replace
anything** — save what the user typed:

```java
new MedicalRecord(id, patientId, doctorId, date,
                  vitals, diagnosis, notesFromTextArea, ...);   // just save it
```

What you get back from `fromLine` is character-for-character what went in,
newlines included. On disk it looks like this:

```
M001|U001|U002|2026-08-05|BP 120%7C80|Flu %7C fever|line one%0Aline two|...
```

`%7C` is `|` and `%0A` is a newline. Values with no special characters are
written exactly as before, so most rows stay perfectly readable.

The one thing to know: **build your line with `FileManager.joinLine(...)`, never
`String.join("|", ...)`.** Every model already does. If you add a model, copy an
existing `toLine`.

### 2. `TEXT` columns cannot be blank

`ColumnType.TEXT` rejects empty and whitespace-only values. An empty field writes
and re-reads fine, but `DataFiles.selfCheck()` flags it on next startup and the
user gets a warning dialog. Validate with `Validator.isEmpty(...)` before saving.

A column that may be empty (an optional lab request, say) must be
`ColumnType.ANY` in the model's `COLUMNS` — ask Member 1. See
[validation.md](../internals/validation.md#optional-columns).

### 3. Dates, times and timestamps have exact formats

| Column type | Format | How to produce it |
| --- | --- | --- |
| `DATE` | `2026-08-05` | `LocalDate.now().toString()` |
| `TIMESTAMP` | `2026-08-02T21:00:00` | `LocalDateTime.now().toString()` |
| `TIME` | `14:30` — two digits each, no seconds | `time.format(DateTimeFormatter.ofPattern("HH:mm"))` |
| `BOOLEAN` | `true` / `false` | `String.valueOf(flag)` |

Never hand-format with `SimpleDateFormat` or string concatenation —
`Validator` parses dates with `LocalDate.parse` / `LocalDateTime.parse` and
checks times with `Validator.isValidTime`, and anything else fails the
self-check. `9:00` and `09:00:00` are not valid `TIME` values.

### 4. Phone numbers are 7–15 digits, nothing else

No spaces, dashes or `+`. `ColumnType.PHONE` rejects them.

---

## Things only Member 1 changes

Ask, don't edit — these are shared and a conflict here breaks everyone:

- `common/constants/FileConstants.java` — adding a new `data/*.txt` path
- `common/utils/DataFiles.java` — registering a new model's schema
- `app/Main.java`, `auth/ui/LoginFrame.java`, `shared/ui/BaseDashboard.java`
- Any model's `COLUMNS`, `fromLine` or `toLine` — **including models in your own
  folder.** Add getters and business methods freely; changing the column layout
  breaks the existing `.txt` rows and the startup self-check.

Adding a whole new data file is a two-minute job for Member 1: the constant, the
`ALL_DATA_FILES` entry, and the `SCHEMAS` registration. Just ask.

---

## Before you open a PR

- [ ] No `FileManager` call in any UI class
- [ ] No business rule in a button handler
- [ ] Every public service method starts with `SessionManager.requireRole(...)`
- [ ] A broken rule throws `IllegalArgumentException` with a message the user can read
- [ ] Every write logged with `AuditService`
- [ ] Other people affected by the write get a `NotificationService.send`
- [ ] Lines built with `FileManager.joinLine(...)`, not `String.join("|", ...)`
- [ ] `fromLine` results null-checked in every repository loop
- [ ] `javac -d build/classes $(find src -name '*.java')` exits 0
- [ ] The full test suite passes ([testing.md](testing.md))
- [ ] App still starts and your dashboard opens

## See also

- [job-split.md](../project/job-split.md) — which folders are yours
- [dashboard-routing.md](../internals/dashboard-routing.md) — adding pages with `addPage`/`showPage`
- [file-manager.md](../internals/file-manager.md) — what the four file operations actually do
- [validation.md](../internals/validation.md) — how column checking works
- [testing.md](testing.md) — writing a test for your module
