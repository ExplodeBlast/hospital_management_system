# Hospital Management System (HMS)

A desktop Hospital Management System built with Java Swing, using text-file storage and no external databases.

## Documentation

**[docs/README.md](docs/README.md) is the index** — it lists every doc and when to read it.

The four sections:

- [docs/project/](docs/project/) — what we're building: [requirements](docs/project/requirements.md), [architecture](docs/project/architecture.md), [job split](docs/project/job-split.md), [extra features](docs/project/extra-features.md)
- [docs/contributing/](docs/contributing/) — how to work on it: [code guidelines](docs/contributing/code-guidelines.md), [testing](docs/contributing/testing.md), [CI/CD](docs/contributing/ci-cd.md), [PR workflow](.github/CONTRIBUTING.md)
- [docs/internals/](docs/internals/) — how the code works: [FileManager](docs/internals/file-manager.md), [validation](docs/internals/validation.md), [dashboard routing](docs/internals/dashboard-routing.md)
- `docs/todo/` — planned but not built yet (empty at the moment)

New here? Read [requirements.md](docs/project/requirements.md), then [architecture.md](docs/project/architecture.md), then [code-guidelines.md](docs/contributing/code-guidelines.md) before writing any code.

## Running

Entry point: `src/app/Main.java`

From a terminal, in the project root:

```bash
javac -d bin $(find src -name "*.java")
java -cp bin app.Main
```

Or in VS Code: open `src/app/Main.java` and click **Run** above the `main` method — it uses the `bin` output path already configured in `.vscode/settings.json`.
