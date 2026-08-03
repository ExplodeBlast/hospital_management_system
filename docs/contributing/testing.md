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

## Adding tests for a new module

Several modules in `src/` (`appointment`, `billing`, `prescription`,
`medicalrecord`, `report`) are still empty placeholders. Once a module gets
a Service + Repository, add a matching test class following the same shape:

1. Create `test/<module>/service/<Name>ServiceFunctionalTest.java`.
2. In `@BeforeEach`, delete the sandbox txt file(s) that module's repository
   reads/writes.
3. Call the Service the way the UI would (e.g. `bookAppointment(...)`), then
   assert on the returned object *and*, if you want to check the storage
   format, on the raw line(s) written to the sandbox txt file.
4. Nothing outside `test/` needs to change — the sandbox and CI already pick
   up any class under `test/`.
