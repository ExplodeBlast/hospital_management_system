# Group report

`hms-report.md` is the source; `hms-report.docx` / `hms-report.pdf` are built from it with
[apudoc](../../../../Productivity/apudoc).

```bash
cd docs/report
apudoc check hms-report.md          # citations, images, word count
apudoc build hms-report.md --pdf    # -> hms-report.docx + hms-report.pdf
```

## Diagrams

`diagrams/*.puml` are PlantUML sources. Re-render after editing:

```bash
plantuml -tpng diagrams/use-case.puml diagrams/class-domain.puml diagrams/class-layers.puml
```

## Screenshots

`tools/Shots.java` seeds a demo `data/` folder through the real services (as the right logged-in
role; past appointments are written straight to the file), checks it with `DataFiles.selfCheck()`,
renders every data file to `images/data-*.png`, then opens every screen and writes the PNGs in
`images/`. Run it from an empty scratch folder so it does not touch the real `data/`:

```bash
javac -d /tmp/shots/app $(find src -name '*.java')
mkdir -p /tmp/shots/run && cd /tmp/shots/run
javac -cp /tmp/shots/app -d ../classes "$REPO/docs/report/tools/Shots.java"
java  -cp /tmp/shots/app:../classes Shots "$REPO/docs/report/images"
```

Dates are relative to the day it runs. Shots also crops the twelve management screens
(`admin-*.png` except the dashboard, and `manager-departments.png`) to 260 px high (292 px for
User Management, which has more rows) so the report does not show an empty table on each page.
