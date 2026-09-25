# Column Validation System

## Overview

The column validation system provides a way to define and enforce schemas for pipe-delimited (`.txt`) data files. Each file's columns are validated against a schema declared in a static block, ensuring data integrity at the application level.

---

## Core Components

### 1. `ColumnValidator` (Interface)

**File:** `src/shared/validation/ColumnValidator.java`

A functional interface with a single method:

```java
boolean isValid(String value);
```

Every validator — whether a `ColumnType` enum constant or a `oneOf` lambda — implements this method. The validation loop calls `isValid(value)` polymorphically without knowing which concrete validator it is dealing with.

#### Static Factory: `oneOf(String... validValues)`

```java
public static ColumnValidator oneOf(String... validValues) {
    return value -> {
        for (String validValue : validValues) {
            if (validValue.equals(value)) return true;
        }
        return false;
    };
}
```

This is a **static factory method** — a `static` method on the interface that creates and returns a `ColumnValidator` instance. The lambda captures the `validValues` array via **closure**. When `isValid` is later called with a runtime value, it checks equality against every captured whitelist entry.

**Example:**

```java
ColumnValidator genderValidator = ColumnValidator.oneOf("M", "F");
genderValidator.isValid("M"); // true
genderValidator.isValid("X"); // false
```

**Why static factory instead of a class?**

The lambda syntax keeps the definition concise at the schema declaration site. No separate `OneOfValidator` class is needed.

---

### 2. `ColumnType` (Enum implementing `ColumnValidator`)

**File:** `src/shared/validation/ColumnType.java`

Predefined validators for common data types. Each enum constant implements `isValid` by delegating to `Validator` utility methods.

| Constant | Validation Rule | Delegate |
|---|---|---|
| `TEXT` | Value is not null or empty | `Validator.isEmpty()` |
| `PHONE` | Matches `^[0-9]{7,15}$` | `Validator.isValidPhone()` |
| `NUMBER` | Parseable as `Double` | `Validator.isValidNumber()` |
| `EMAIL` | Matches `^[\w.+-]+@[\w-]+\.[a-zA-Z]{2,}$` | `Validator.isValidEmail()` |
| `DATE` | Parseable as `LocalDate` | `Validator.isValidDate()` |
| `BOOLEAN` | Equals "true" or "false" (case-insensitive) | `Validator.isValidBoolean()` |
| `TIMESTAMP` | Parseable as `LocalDateTime` | `Validator.isValidTimestamp()` |
| `TIME` | Exactly `HH:mm`, 24-hour (`09:00`, not `9:00` or `09:00:00`) | `Validator.isValidTime()` |
| `ANY` | Any value, including empty | — |

Because `ColumnType` implements `ColumnValidator`, a `ColumnType` constant can be used anywhere a `ColumnValidator` is expected:

```java
new ColumnValidator[] { ColumnType.TEXT, ColumnType.PHONE, ColumnValidator.oneOf("M", "F") }
```

#### Optional columns

`TEXT` rejects an empty value, so a column the user may leave blank must be
`ANY`. Otherwise every row saved without it is flagged by the start-up
self-check. The optional columns today:

| Model | Column | Holds |
| --- | --- | --- |
| `Department` | `doctorIds` | Assigned doctor IDs, `;` separated. Empty for a new department. |
| `MedicalRecord` | `prescription` | IDs of the prescriptions issued at this visit, `;` separated. Empty if none. |
| `MedicalRecord` | `labRequests` | Free text. Empty if no lab test was requested. |
| `MedicalRecord` | `imagingRequests` | `X-Ray: …; Imaging: …` — either part may be missing, or both. |
| `Prescription` | `notes` | Optional instructions. |
| `Billing` | `doctorId` | The doctor who issued the bill. Empty on rows written before the column existed — `DataFiles.migrate()` pads old 5-column rows with an empty last column. |

`ANY` only rejects `null`, which `splitLine` never produces, so it accepts
anything. Use it only for a column that is genuinely optional — a required
field stays `TEXT` and is checked in the service.

---

### 3. The model owns its own layout

**Files:** `src/*/model/*.java` — all fifteen

Each model declares the column layout for its own `.txt` file as a
`private static final ColumnValidator[] COLUMNS`, exposed through a static
`getColumns()`. The comments line up with the `String.join` order in `toLine()`
directly below, so a disagreement is visible on one screen:

```java
private static final ColumnValidator[] COLUMNS = {
    ColumnType.TEXT,                                              // userID
    ColumnType.TEXT,                                              // username
    ColumnType.TEXT,                                              // password
    ColumnType.TEXT,                                              // fullName
    ColumnValidator.oneOf(User.GENDERS),                          // gender
    ColumnType.PHONE,                                             // phone
    ColumnType.EMAIL,                                             // email
    ColumnValidator.oneOf(User.ROLES)                             // role
};

public static ColumnValidator[] getColumns() {
    return COLUMNS;
}
```

`getColumns()` returns the field itself, not a copy — `selfCheckFileContent`
calls it inside a nested per-line, per-column loop, so allocating there would
put an allocation in the hot path.

There used to be a `DataFileSchema` POJO bundling a file path with its
validators. It was deleted: once `SCHEMAS` became
`Map<String, ColumnValidator[]>`, the class held one array plus a file path that
was already the map key.

---

### 4. `DataFiles` (Schema Registry)

**File:** `src/common/utils/DataFiles.java`

A `static final Map<String, ColumnValidator[]>` with one line per data file. It
records only *which file* a layout belongs to — never a second copy of the
columns:

```java
private static final Map<String, ColumnValidator[]> SCHEMAS = new HashMap<>();

static {
    SCHEMAS.put(FileConstants.USERS_FILE, User.getColumns());
    SCHEMAS.put(FileConstants.APPOINTMENTS_FILE, Appointment.getColumns());
    // ... fourteen more
}
```

Fifteen entries come from models. The sixteenth, `id_counters.txt`
(`filePath|prefix|lastNumber`), is owned by `CreateNewID`, which declares its
own `COLUMNS` the same way.

This is why `common/` imports the feature model packages, the reverse of the
usual direction. That's deliberate: it's the price of each model owning its own
column layout, and it buys a single source of truth — the schema can never drift
from the `fromLine`/`toLine` that reads and writes the file.

Each position in the `ColumnValidator[]` corresponds to a column in the
pipe-delimited file. Index 0 is the first column, index 1 is the second, and so
on.

`selfCheckFileContent` iterates every row in a file and validates each cell
against the corresponding column validator:

```java
// Conceptual validation loop:
ColumnValidator[] columns = SCHEMAS.get(filePath);
for each row:
    String[] cells = row.split("\\|");
    if (cells.length != columns.length) { report a column-count issue; skip row; }
    for (int i = 0; i < columns.length; i++) {
        if (!columns[i].isValid(cells[i])) {
            report an invalid-value issue for column i;
        }
    }
```

---

## Polymorphism in Validation

The entire system relies on **polymorphism** through the `ColumnValidator` interface:

```
ColumnValidator (interface)
    |
    ├── ColumnType.TEXT     → isValid: !isEmpty(value)
    ├── ColumnType.PHONE    → isValid: matches phone regex
    ├── ColumnType.EMAIL    → isValid: matches email regex
    ├── ColumnType.NUMBER   → isValid: parseable as Double
    ├── ColumnType.DATE     → isValid: parseable as LocalDate
    ├── ColumnType.BOOLEAN  → isValid: "true" or "false"
    ├── ColumnType.TIMESTAMP → isValid: parseable as LocalDateTime
    ├── ColumnType.TIME     → isValid: strict HH:mm
    ├── ColumnType.ANY      → isValid: not null
    └── oneOf("M","F")     → isValid: equals check against whitelist
```

The validation loop treats every column the same way — it calls `isValid(value)`. The differing behavior is determined by which `ColumnValidator` implementation sits at that index. No `if`-`else` chains or `instanceof` checks are needed.

---

## Static Factory Method Pattern

`ColumnValidator.oneOf(...)` is an example of a **static factory method**:

| Property | Traditional `new` | Static Factory |
|---|---|---|
| Invocation | `new OneOfValidator("M", "F")` | `ColumnValidator.oneOf("M", "F")` |
| Return type | Exact class | Interface (flexible) |
| Naming | Tied to class name | Descriptive (`oneOf`) |

Benefits in this codebase:
- The caller writes `ColumnValidator.oneOf("M", "F")` — descriptive and concise.
- The actual implementation is hidden inside the lambda; no separate class pollutes the namespace.
- The factory can return different implementations later without changing callers.

---

## Rules the schema can't check

The self-check sees only what is on disk. Some rules have to be checked in the
service before saving, because the stored value no longer shows them.

**Password: at least 6 characters.** `Validator.isValidPassword` checks against
`Validator.MIN_PASSWORD_LENGTH`. `AuthenticationService.register` and
`changePassword` both call it and throw `IllegalArgumentException` if it fails.
The column holds a salted hash, so the schema can only say `TEXT`. Login does not
check the length, so an older, shorter password still works until it is
changed. The default admin account created at start-up has the password
`admin`, which is shorter than the rule — change it after first login.

**Username and email: unique, ignoring case.**
`AuthenticationService.checkUserDetails` refuses a username or email that
another user already has, compared with `equalsIgnoreCase`. It also refuses a
username that looks like a user ID (`^[Uu]\d+$`, e.g. `u12`), because login
accepts either and would find the ID first. Registration, Admin's
Add/Edit User and the Profile dialog all go through it. The same method checks
the phone and email formats and that no field is blank.
