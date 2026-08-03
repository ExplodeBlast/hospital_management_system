# CI/CD Guide

## What it does

`.github/workflows/tests.yml` runs on every push and pull request targeting
`master`, plus manual dispatch. It compiles the project and runs the
functional tests described in [testing.md](testing.md), using GitHub-hosted
Ubuntu runners — no self-hosted infrastructure.

## Why no Maven/Gradle

The project intentionally has no build tool (see
[code-guidelines.md](code-guidelines.md)), so
CI can't just run `mvn test`. Instead, the workflow downloads the official
`junit-platform-console-standalone` jar — a single self-contained jar with
the JUnit 5 engine and a CLI runner — directly from Maven Central at job
run time, and verifies its SHA-256 against a hash pinned in the workflow
before using it.

## Steps

1. **Check out** the repository.
2. **Set up JDK 17** (`actions/setup-java`, Temurin distribution) — matches
   [requirements.md](../project/requirements.md)'s "Java 17+" minimum.
3. **Download JUnit Console Standalone**, checksum-verified against
   `JUNIT_CONSOLE_SHA256` in the workflow's `env:` block.
4. **Compile `src/`** with plain `javac`.
5. **Compile `test/`** against the compiled `src/` classes plus the
   downloaded jar.
6. **Run the tests** from inside `test-sandbox/` (see [testing.md](testing.md)
   for why), with `--fail-if-no-tests` so a broken test-discovery config
   fails the job instead of silently reporting green.

## Bumping the JUnit version

Update both `JUNIT_CONSOLE_VERSION` and `JUNIT_CONSOLE_SHA256` in
`.github/workflows/tests.yml`. Get the new hash from Maven Central:

```bash
curl -sS "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/<version>/junit-platform-console-standalone-<version>.jar.sha256"
```

## Relationship to branch protection

The job is named `test` in the workflow, which is also the exact status
check name required by the branch protection rule on `master` — see
[CONTRIBUTING.md](../../.github/CONTRIBUTING.md). If the job id is ever renamed,
the required status check
in the branch protection rule must be updated to match, or PRs will be
permanently unable to satisfy it.
