# Functional Testing Guide

## What it does

Drives the real, unmodified Service classes (`AuthenticationService`,
`NotificationService`, ...) the exact same way the Swing UI would — register
a user then log in, send a notification then read the inbox — and asserts on
the outcome. No mocks. Requests hit the real Repository -> `FileManager` ->
TXT file chain, just pointed at a sandboxed data folder instead of the
project's real `data/`.

## Why sandboxed instead of mocked

Repositories hardcode their file path from `FileConstants`
(e.g. `NotificationRepository.java`) and services `new` their repository
directly (e.g. `AuthenticationService.java`) — there's no constructor
injection to swap in a fake. Adding interfaces/mocks purely to make that
swappable would go against [code-guidelines.md](code-guidelines.md)'s "avoid unnecessary
interfaces" and "no design patterns without genuine need" rules. Redirecting
the *working directory* instead means the production code runs completely
unmodified, and the tests double as proof the real file-storage format is
correct.

## How the sandbox works

- `test-sandbox/data/` is an isolated copy of the `data/` layout. It starts
  empty (tracked only via `test-sandbox/data/.gitkeep`) and is repopulated
  by whatever the test being run writes to it.
- `.vscode/settings.json` sets `java.test.config.workingDirectory` to
  `${workspaceFolder}/test-sandbox`, so relative paths like
  `"data/users.txt"` resolve inside the sandbox, never inside the real
  `data/` folder.
- Each test class deletes the specific file(s) it needs in `@BeforeEach`
  (e.g. `Files.deleteIfExists(Path.of("data/users.txt"))`), so every test
  method starts from a clean slate regardless of run order.
- Deleting a data file also resets its IDs: `CreateNewID` starts again at 1
  when the file is missing, even though `id_counters.txt` remembers the old
  count. Delete `id_counters.txt` too only if you are testing the counter.

## Every test logs someone in

Service methods start with `SessionManager.requireRole(...)`, so a test that
calls a service with nobody logged in fails with `SecurityException`. Set the session in `@BeforeEach` and clear it in
`@AfterEach`:

```java
private final User ali = new Patient("P001", "ali", "x", "Ali", "M", "0123456789", "ali@h.com", "PATIENT");

@BeforeEach
void resetFiles() throws IOException {
    Files.deleteIfExists(Path.of(FileConstants.APPOINTMENTS_FILE));
    // ...
    SessionManager.setCurrentUser(ali);
}

@AfterEach
void logout() {
    SessionManager.logout();
}
```

- **Log in as the role the real screen would.** A patient books, a doctor
  records a consultation, a manager edits shifts.
- **Switch role inside a test** by calling `setCurrentUser` again, e.g.
  `MedicalRecordServiceFunctionalTest` switches to a second doctor to save
  their record, then back to the first to check it can't be read.
- **Test the refusal too.** Log in as the wrong role, or as another patient,
  and `assertThrows(SecurityException.class, ...)`.
- `setCurrentUser` takes any `User` object. It only needs a row in `users.txt`
  when the service looks that user up (booking checks the doctor exists, say).
- `SessionManager` is static, so a session left behind leaks into the next
  test class. That is what the `@AfterEach` is for.

The `*ConstructionTest` classes build Swing panels without opening a window.
Panels call services in their constructors, so they need a session as well.

## One-time setup: JUnit for the editor

The Java Test Runner extension bundles its own JUnit jars for *running*
tests, but the language server (redhat.java) that gives you red squiggles /
"import cannot be resolved" needs its own reference to compile against —
this project has no Maven/Gradle to supply that automatically. Fix:

```bash
mkdir -p lib
curl -sSL -o lib/junit-platform-console-standalone-1.14.4.jar \
  https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.14.4/junit-platform-console-standalone-1.14.4.jar
```

`java.project.referencedLibraries` defaults to `lib/**/*.jar`, so nothing
else needs configuring. Then run **"Java: Clean Workspace"** (Command
Palette) to make the language server pick it up. `lib/` is gitignored —
each clone downloads its own copy; CI downloads its own separately too
(see [ci-cd.md](ci-cd.md)).

## Running the tests

**In VS Code**: open a test file (e.g.
`test/auth/service/AuthenticationServiceFunctionalTest.java`) and use the
Testing sidebar or the "Run Test" codelens above a method/class. The Java
Test Runner extension resolves JUnit automatically and honors the
`workingDirectory` setting above.

**From the command line** (no Maven/Gradle — this is exactly what CI runs,
see [ci-cd.md](ci-cd.md)):

```bash
mkdir -p build/classes
find src -name '*.java' > sources.txt
javac -d build/classes @sources.txt

curl -sSL -o junit-console.jar \
  https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.14.4/junit-platform-console-standalone-1.14.4.jar

find test -name '*.java' > test-sources.txt
javac -cp "build/classes:junit-console.jar" -d build/classes @test-sources.txt

cd test-sandbox
java -jar ../junit-console.jar execute \
  --classpath ../build/classes --scan-classpath --details=tree --fail-if-no-tests
```

If you did the one-time setup above, skip the `curl` and use
`../lib/junit-platform-console-standalone-1.14.4.jar` instead of
`../junit-console.jar`.

`--scan-classpath` runs every test class under `test/` — the full suite, not
one module. At the time of writing that is **254 tests in 31 classes**, all
passing. Run all of it before a PR: a change to one service often breaks
another module's test, because services call each other.

## Adding tests for a new module

Every module except `inventory` has tests. When you add a Service, add a
matching test class following the same shape:

1. Create `test/<module>/service/<Name>ServiceFunctionalTest.java`.
2. In `@BeforeEach`, delete the sandbox txt file(s) that module's repository
   reads/writes, and log in the role that calls it (see above).
3. Call the Service the way the UI would (e.g. `bookAppointment(...)`), then
   assert on the returned object *and*, if you want to check the storage
   format, on the raw line(s) written to the sandbox txt file.
4. Nothing outside `test/` needs to change — the sandbox and CI already pick
   up any class under `test/`.
