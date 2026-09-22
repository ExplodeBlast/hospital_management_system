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

`tools/Shots.java` seeds a demo `data/` folder, opens every screen and writes the PNGs in
`images/`. Run it from an empty scratch folder so it does not touch the real `data/`:

```bash
javac -d build/classes $(find src -name '*.java')
mkdir -p /tmp/shots && cd /tmp/shots
javac -cp "$REPO/build/classes" -d classes "$REPO/docs/report/tools/Shots.java"
java  -cp "$REPO/build/classes:classes" Shots "$REPO/docs/report/images"
```

The ten management screens (`admin-*.png`, `manager-departments.png`) are then cropped to
260 px high so the report does not show an empty table on each page.
