# HMS Documentation

Every doc lives in one of four folders, each answering a different question.

| Folder                            | Answers                          |
| --------------------------------- | -------------------------------- |
| [`project/`](#project)            | What are we building, and who does what? |
| [`contributing/`](#contributing)  | How do I work on it?             |
| [`internals/`](#internals)        | How does the existing code work? |
| [`todo/`](#todo)                  | What's planned but not built yet? |

---

## project/

What the system has to do and how it's organised. Read these first if you're new.

| Doc | Read it when… |
| --- | --- |
| [requirements.md](project/requirements.md) | You need to know what a feature must do — the coursework spec, user roles, and the "MUST FOLLOW" development constraints. |
| [architecture.md](project/architecture.md) | You need to know where a class belongs — the package layout, directory tree, and each module's responsibilities. |
| [job-split.md](project/job-split.md) | You want to know who owns a piece of work, which files you're allowed to edit, what's blocking you, or what's already ticked off. |
| [extra-features.md](project/extra-features.md) | You've finished the required features and want the optional/bonus ones. |

## contributing/

The rules and machinery for making a change. Read `code-guidelines.md` before
writing any code.

| Doc | Read it when… |
| --- | --- |
| [code-guidelines.md](contributing/code-guidelines.md) | Before writing code, always. Naming, method size, error handling, and the anti-overengineering rules (no build tool, no needless interfaces or patterns). |
| [using-shared-code.md](contributing/using-shared-code.md) | You're writing or changing a service. How to call `requireRole`, `AuditService` and `NotificationService` and when, which exception to throw, how IDs are issued, the repository/service templates to copy, and the flat-file rules that silently eat your data if you break them. |
| [testing.md](contributing/testing.md) | You're writing or running the functional tests, or wondering why they use a sandboxed `data/` folder instead of mocks. |
| [ci-cd.md](contributing/ci-cd.md) | The GitHub Actions build failed, or you need to change what CI runs. |
| [CONTRIBUTING.md](../.github/CONTRIBUTING.md) | You're opening a pull request — branch protection, required approvals, and status checks. Lives in `.github/` so GitHub links it automatically. |

## internals/

How code that already exists actually works. Reference material — read the
relevant page when you're about to touch that area.

| Doc | Read it when… |
| --- | --- |
| [file-manager.md](internals/file-manager.md) | You're calling or changing `FileManager` — all four operations (`readLines`, `addLine`, `editLine`, `deleteLine`), the `joinLine`/`splitLine` pair and how they escape `\|` in free text, the per-file locking model, and which writes are crash-safe. |
| [validation.md](internals/validation.md) | You're defining or changing a data file's column schema, or working with `ColumnValidator` / `ColumnType`. |
| [dashboard-routing.md](internals/dashboard-routing.md) | You're adding a page to a dashboard or touching what happens after login — `DashboardRouter`, `BaseDashboard`'s `addPage`/`showPage`, and logout. |
| [diagrams/file-manager-flow.html](internals/diagrams/file-manager-flow.html) | You want a visual walkthrough of `FileManager`'s control flow. Open in a browser. |
| [diagrams/notification-flow.html](internals/diagrams/notification-flow.html) | You want to trace `notifications.txt` through the full call stack. Open in a browser. |

## todo/

**Work that has not been done yet.** Nothing here describes current code — these
are guides for changes still to make, kept separate so they're never mistaken for
reference docs.

Nothing at the moment. `dashboard-routing.md` was built and now lives in
[internals/](#internals).

---

## Conventions

- **Filenames are kebab-case**, no `-guide` or `-system` suffix — the folder
  already says what kind of doc it is.
- **A doc describing unbuilt work goes in `todo/`**, not `internals/`. Move it to
  `internals/` once the code exists.
- **Adding a doc?** Add a row to the table above in the same commit, or nobody
  will find it.
