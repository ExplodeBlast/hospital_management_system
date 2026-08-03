# FileManager

`FileManager` is the only class that touches the `.txt` data files directly. It
exposes four static operations, all taking a file path as their first argument.
Repositories call these; nothing else should.

| Method                      | Kind  | Built on    | Crash-safe write        | On failure                      |
| --------------------------- | ----- | ----------- | ----------------------- | ------------------------------- |
| [`readLines`](#readlines)   | read  | —           | n/a                     | throws `FileOperationException` |
| [`addLine`](#addline)       | write | `readLines` | **no** — direct write   | returns `false`                 |
| [`editLine`](#editline)     | write | —           | **yes** — atomic rename | throws `FileOperationException` |
| [`deleteLine`](#deleteline) | write | `readLines` | **no** — direct write   | returns `false`                 |

There are also two pure helpers that touch no file, and they are a matched pair:

- `joinLine(values...)` — escapes each value and joins them with `|`. Every
  model's `toLine` goes through it.
- `splitLine(line, expectedColumns)` — splits on `|` keeping trailing empty
  fields, returns `null` if the count does not match, and decodes each column.
  Every model's `fromLine` goes through it.

## Why values are escaped

A value containing `|` used to produce a row with the wrong column count, so
`fromLine` returned `null` and the record silently disappeared — no exception,
no warning. Free text made this a real risk: consultation notes, diagnoses and
feedback comments all invite a `|` or a line break.

`joinLine` percent-encodes the four characters that break the format — `%`, `|`,
CR and LF — and `splitLine` decodes them:

```
Flu | fever   →   Flu %7C fever   →   Flu | fever
```

`%` is escaped first and unescaped last, so a literal `%` in the text can never
be confused with an escape code. Values containing none of these four characters
are written unchanged, which keeps ordinary rows readable.

Because both halves live here, models never deal with escaping — but a model
must build its line with `joinLine`, not `String.join("|", ...)`, or the write
side loses the escaping while the read side still decodes.

> **`filterLines` was removed.** It returned the lines whose column *N* contained
> a keyword. Both of its callers now read the lines, build model objects with
> `fromLine`, and compare on a getter — which the compiler checks, costs no extra
> I/O (`filterLines` read the whole file anyway), and fixes a bug: it matched
> with `contains`, so filtering notifications for `"U1"` also returned `U10`'s.
> To filter rows, use `readLines` plus the model's `fromLine`.

Two things apply to all four methods and are worth reading before any individual
section.

## The locking model

Every method runs inside `synchronized (getFileLock(filePath))`. That gives
**per-file mutual exclusion**: two threads touching `users.txt` are serialized,
but one thread on `users.txt` and another on `notifications.txt` run in parallel.

Because Java's `synchronized` locks are **reentrant for the same thread**,
`addLine` and `deleteLine` can call `readLines` from inside their own locked
block without deadlocking — re-entering a lock you already hold is a no-op.

A consequence worth relying on: a direct `FileManager.readLines(path)` call blocks
until any in-progress write to that same path finishes, so callers never see a
torn or partial read.

## Crash-safety is inconsistent between the write methods

`editLine` writes through a temp file and an atomic rename, so a crash mid-write
can never leave a half-written file. `addLine` and `deleteLine` write straight over
the target with `Files.write`, so a crash can leave them truncated.

**This is a known inconsistency, not a deliberate design choice.** The safe pattern
is described under [`editLine`](#editline); the other two predate it.

---

## readLines

Reads every line of a text file into a `List<String>`. This is the base read
operation that `addLine` and `deleteLine` both build on, and the one repositories
use to load a file before turning each line into a model.

```
readLines("data/users.txt")
```

1. Calls `Files.readAllLines(Path.of(filePath))`.
2. If the file **doesn't exist** (`NoSuchFileException`) → returns an **empty list**,
   not an error. Repositories may call this before their backing file has ever been
   created (e.g. a brand-new install with no `notifications.txt` yet), so "no file"
   is treated the same as "empty file."
3. Any **other** I/O failure (permissions, disk error, etc.) → throws
   `FileOperationException` (an unchecked wrapper around the original `IOException`).

### Calling it

```java
List<String> lines = FileManager.readLines("data/users.txt");
for (String line : lines) {
    String[] fields = line.split("\\|");
    // ...
}
```

### Why return an empty list instead of throwing on a missing file?

A missing file isn't a bug here — it's the normal state of a store that has no
records yet. Throwing would force every repository to special-case "first run"
around every read. Returning `new ArrayList<>()` lets callers treat "file doesn't
exist" and "file exists but is empty" identically.

---

## addLine

Appends one new line to the end of a text file.

```
addLine("data/users.txt", newLine)
```

1. **Reads** all existing lines via [`readLines`](#readlines).
2. **Appends** `newLine` to the in-memory list.
3. **Writes** the whole list back with `Files.write(Path.of(filePath), lines)` —
   directly overwriting the file, *not* the atomic pattern
   [`editLine`](#editline) uses.
4. Returns `true` on success, `false` if the write throws `IOException`.

### Calling it

```java
String newLine = user.getUserID() + "|" + user.getUsername() + "|" + ...;
boolean ok = FileManager.addLine("data/users.txt", newLine);
```

### Error handling

Unlike `editLine` (which throws `FileOperationException` on I/O failure), `addLine`
swallows the `IOException` and just returns `false`. That's less ambiguous than it
looks: `addLine` only ever fails for I/O reasons, since an append has no
"not found" case.

---

## editLine

Edits one line in a text file. Replaces the exact matching line with a new line.

```
editLine("data/users.txt", oldLine, newLine)
```

1. **Reads** all lines from the file into a `List<String>`.
2. **Finds** the position of `oldLine` in that list (using `indexOf` / `equals`).
3. If **not found** → returns `false`, nothing changes.
4. If **found** → replaces it with `newLine` in the list.
5. **Writes safely**: the new list is written to a temp file created in the *same
   directory* as the target file, then atomically renamed (`Files.move` with
   `ATOMIC_MOVE`) on top of the original.

The temp file must be in the same directory because atomic rename only works
within a single filesystem — a temp file in the OS default temp dir (e.g. `/tmp`)
can be on a different filesystem and would fail with
`AtomicMoveNotSupportedException`.

This means a crash mid-write can never leave `data/users.txt` half-written: it's
either the old content or the new content, never a mix.

### Calling it

Since it matches by **full exact line**, the caller must reconstruct the old line:

```java
String oldLine = "U001|jdoe|secret123|John Doe|M|0123456789|jdoe@mail.com|DOCTOR";
String newLine = "U001|jdoe|newpass456|John Doe|M|0123456789|jdoe@mail.com|DOCTOR";
boolean ok = FileManager.editLine("data/users.txt", oldLine, newLine);
```

### Pattern: find by ID

In a Repository, you'd do:

```java
public boolean updateUser(User user) {
    List<String> lines = FileManager.readLines("data/users.txt");
    for (int i = 0; i < lines.size(); i++) {
        if (lines.get(i).startsWith(user.getUserId() + "|")) {
            String newLine = user.getUserId() + "|" + ...;
            lines.set(i, newLine);
            // ... write back
        }
    }
}
```

### Why not pass an ID directly?

`editLine` is in `FileManager` — a generic utility. It shouldn't know about ID
fields or pipe delimiters. The caller (Repository) handles that logic.

---

## deleteLine

Removes the first line equal to `lineToDelete` from a text file.

```
deleteLine("data/users.txt", lineToDelete)
```

1. **Reads** all lines via [`readLines`](#readlines).
2. **Removes** the first element `.equals()` to `lineToDelete` using
   `List.remove(Object)`. This overload returns `false` if nothing matched, which
   the method reuses directly as its own "not found" result — no separate
   `indexOf` check needed.
3. If nothing was removed → returns `false` immediately, file untouched.
4. Otherwise **writes** the shortened list back with `Files.write`, directly
   overwriting the file — the same non-atomic approach as [`addLine`](#addline).

### Calling it

```java
String line = "NOTIF003|USER001|PRESCRIPTION|Refill|2026-07-26|true";
boolean ok = FileManager.deleteLine("data/notifications.txt", line);
```

### Two different `false`s, one return value

`deleteLine` returns `false` in two unrelated situations:

- `lineToDelete` wasn't found in the file (normal, expected outcome).
- The line *was* found and removed, but the subsequent write failed (an I/O error).

The caller has no way to distinguish these from the boolean alone. If that
distinction ever matters, this method would need to throw on the write failure
(like `editLine` does) instead of returning `false` for both cases.

---

## Finding records by field

There is no `filterLines` any more. To find records matching a field, read the
file and let the model do the parsing:

```java
public List<Notification> findByRecipient(String userId) {
    List<Notification> result = new ArrayList<>();

    for (String line : FileManager.readLines(FilePath)) {
        Notification notification = Notification.fromLine(line);
        if (notification == null) continue; // skip a malformed row rather than crash
        if (notification.getRecipientUserId().equals(userId)) {
            result.add(notification);
        }
    }
    return result;
}
```

Three things this gets you over the old index-based filter:

1. **The compiler checks the field.** `getRecipientUserId()` cannot accidentally
   read the timestamp column; `fields[4]` could.
2. **Exact matching.** `filterLines` used `contains`, so filtering for `"U1"`
   also returned `U10`'s and `U100`'s rows. `equals` on a getter does not.
3. **Malformed rows are skipped explicitly**, by the `null` that `fromLine`
   returns, rather than by a length guard buried in the utility.

It costs no extra file I/O — `filterLines` called `readLines` internally and
walked every line too. The only added work is constructing objects for rows you
then discard, which is nothing at this scale.

---

## See also

- [validation.md](validation.md) — the schema/column validation layer built on top of these operations
- [diagrams/file-manager-flow.html](diagrams/file-manager-flow.html) — visual walkthrough of the internal control flow
- [diagrams/notification-flow.html](diagrams/notification-flow.html) — how `notifications.txt` flows through the call stack
