# BeadWeaver

A desktop app for designing **beadwork** — patterns of beads threaded along
colored threads. Beads are draggable, have an oriented **hole**, and threads
are built by clicking beads in order. You can assemble beads into reusable
**base cells**, tile cells on a **grid** or **radially**, view a **thread-only
x-ray** of the design, step through the thread with a **track** view, and
export the result as an image or as a component bill-of-materials.

Built with **Java 8 + JavaFX 8 + Maven**.

---

## Features

### Beads
- Multiple bead types: shape (round / cube / tube / oval), size, color,
  brightness, finish (matte / glossy / metallic), and **hole radius**.
- Drag a bead from the **Beads** tab onto the canvas.
- Select, move, rotate (bead and hole rotate together), and delete beads.
- **Ctrl+click** toggles multi-selection; **drag on empty canvas** does a
  rubber-band selection.
- Moving or rotating a bead **re-routes the thread** through its hole.

### Threads
- Threads are **continuous** — one thread from start to end.
- Build a thread by **clicking beads in order**; each click adds a numbered
  *pass* (a bead can be visited more than once).
- **Right-click** ends the current thread. **Alt+click** on empty canvas adds a
  free waypoint (a bend).
- A **Thread** tab lists existing threads so you can resume editing.
- Thread thickness is **derived** from the smallest bead hole used along the
  thread (see *Thread thickness* below).

### Base cells & tiling
- Select beads (Ctrl+click or rubber-band) → **Cell tab → Create cell**.
- **Drag** a cell from the library onto the canvas to place one instance.
- **Grid tiling** (rows / columns / spacing / mirror) and **Radial tiling**
  (count / radius).
- A cell's internal thread is copied into each instance and **rewired to the
  instance's own beads** (independent per instance until you connect them).
- **Click** any bead of a cell instance to select the whole instance; drag to
  move it rigidly as one unit.

### Views
- **💡 Show thread only** — x-ray: only the thread segments inside bead holes.
- **🔎 Track thread** — step through thread passes; only the current →
  next segment is solid, with numbered pass badges and a `START` marker.
  Click a badge or a bead to jump to that pass.
- **Minimap** (right) — miniature overview of the whole design with a yellow
  frame showing the current viewport. Click inside the minimap to jump there.

### Camera & tools
- **Zoom** 10%–200% (footer slider or scroll wheel; wheel zooms around the
  cursor).
- **Pan** with the hand tool.
- **Footer toolbar**: pen (thread), eraser, select, hand, zoom slider.

### Editing
- **Undo / Redo** — Ctrl+Z / Ctrl+Y (up to 50 steps).
- **Delete** removes selected beads and **splices the thread**: the previous
  bead connects directly to the next.
- **Connect** tool (🔗) merges two threads into one (clicks a bead on each).

### File & export
- **Save / Open** `.beadproj` — JSON project files.
- **Export → As PNG** — a snapshot of the current canvas.
- **Export → Component details** — a bill-of-materials with a **Copy** button:
  - bead types used + counts (shape, size, hole radius, color, finish),
  - thread types used + counts,
  - the **derived** thread thickness (80% of the smallest hole diameter),
  - a summary block.
- **Help → User guide** — quick-reference dialog.

---

## Thread thickness

Threads do **not** carry a fixed thickness. The thickness is derived:

- Every bead type has an outer radius `size` and a physical **hole radius**
  `holeRadius`.
- A circular thread of thickness `T` fits a hole of radius `r` when
  `T ≤ 2r` (thread diameter ≤ hole diameter).
- The thickness used to render (and export) a thread is:
  `T = 0.8 × 2 × minHoleRadius` — 80% of the largest thread that fits through
  the **smallest** hole the thread passes through.
- A thread with no bead passes falls back to the thread type's stored
  thickness.

The bead **slot** you see on screen (used to position the entry/exit points) is
a visual/routing construct independent of `holeRadius`:
`entry/exit = ± size × 0.55` around the bead center.

Old `.beadproj` files that predate `holeRadius` are loaded with a fallback
`holeRadius = max(1, size × 0.15)`.

---

## Requirements

- **Java 8** (JDK 1.8)
- **Maven 3.6+**
- **JavaFX 8**
  - Bundled in **Oracle JDK 8** — no extra setup.
  - On **OpenJDK 8**: install the **OpenJFX 8 SDK** and either add the jars to
    the module path or drop them onto the classpath (see *OpenJDK 8 setup*).

---

## Build & run

### Oracle JDK 8 (recommended, JavaFX bundled)

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass=com.beadweaver.App
```

Or open the project in NetBeans (it has a `pom.xml`), set
`JAVA_HOME` to `C:\Program Files\Java\jdk1.8.0_171` (or wherever yours is),
and press Run Project.

# OpenJDK 8 setup

1. Download the OpenJFX 8 SDK (matching your JDK), unzip it, say to
`C:\openjfx8`.
2. Run with the JavaFX SDK on the module path:

```
mvn clean package
java --module-path "C:\openjfx8\lib" --add-modules javafx.controls,javafx.swing \
     -cp target/beadweaver-*.jar com.beadweaver.App
```
(You need `javafx-swing` for PNG export.)

# Packaging an executable

The `pom.xml` includes a Launch4j execution that wraps the jar into a
Windows `.exe`:

```
mvn clean package
```
That produces `target/beadweaver-<version>.jar` and (on Windows)
`target/BeadWeaver.exe`. The `.exe` still requires a Java 8 runtime on
the target machine (point Launch4j's `<jre><path>` at a bundled JRE folder
if you want a self-contained distribution).

    Note: JDK 8 has no `jpackage`. If you later move to JDK 11+/17, you can
    replace Launch4j with `jpackage` to produce a fully self-contained installer.

---

# Using the app — quick guide

### Place & arrange beads

1. **Beads** tab → drag a bead chip onto the canvas.
2. **Select** tool → click a bead (or Ctrl+click several; or drag on empty
canvas for a rubber band).
3. **Drag** a selected bead to move the whole selection.
4. **Select** a single bead → drag the blue handle to rotate it (hole follows).
5. **Delete** removes the selected beads; threads are spliced so prev connects
to next.

### Draw a thread
1. **Thread** tab → pick a thread type (color).
2. **＋ New thread** → the tool switches to Thread.
3. **Click beads in order**. Each click appends that bead as the next pass.
4. **Alt+click** empty canvas to add a bend (free waypoint) if you need one.
5. **Right-click** (or ■ Finish thread) ends the thread.
6. Click an existing thread in the **thread list** to resume editing it.

### Make & tile a base cell

1. Select a small group of beads (Ctrl+click / rubber band). If you want the
cell to carry a thread, draw that thread first through these beads.
2. **Cell** tab → **Create cell from selected beads**.
3. From the cell library:
    * **Drag** the cell onto the canvas → places one instance at the cursor.
    * Or pick **Grid** (rows / cols / spacing / mirror) or **Radial**
    (count / radius) and press **Place tiled cell**.
4. Click any bead of an instance to select the whole instance (green bounding
box + rotate handle). Drag to move it rigidly; drag the **green handle**
to rotate the whole group around its center.

### Views

* 💡 **Show thread only** — x-ray of the thread inside the bead holes.
* 🔎 **Track thread** — shows only the current → next pass, with numbered
badges; click a badge or a bead to jump.
* **Minimap** — overview; the yellow rectangle shows what the main view
shows; click to jump.

### Camera

1. **Scroll wheel** → zoom around the cursor.
2. **Footer slider** → 10%–200%.
3. **Hand tool** → drag to pan.

### Save / export

1. **File → Save As…** `.beadproj` — full project.
2. **Export → As PNG** — canvas snapshot.
3. **Export → Component details** — component list with counts and derived
thread thickness; **Copy** button copies the text.
4. **Help → User guide** — instructions dialog.

---

# Project layout
```bash
bead-weaver/
├── pom.xml
└── src/main/
    ├── java/com/beadweaver/
    │   ├── App.java                     # JavaFX Application + menus
    │   ├── model/
    │   │   ├── Vec2.java
    │   │   ├── BeadType.java            # shape, size, holeRadius, color, finish
    │   │   ├── BeadInstance.java        # placement + rotation + holeAngle
    │   │   ├── ThreadType.java          # color (+ legacy thickness fallback)
    │   │   ├── ThreadPath.java          # ordered passes (beadId, entry, exit)
    │   │   ├── BaseCell.java            # library cell (local coords + thread)
    │   │   ├── CellInstance.java        # placed instance (own beads + thread)
    │   │   ├── TilingRule.java          # grid | radial
    │   │   ├── Project.java             # root: types, beads, threads, cells
    │   │   └── ProjectFactory.java      # default bead/thread types
    │   ├── controller/
    │   │   ├── ThreadRouter.java        # hole-endpoint math / passThrough
    │   │   ├── CellTiler.java           # instantiate + tile + id rewiring
    │   │   └── History.java             # undo/redo (JSON snapshots)
    │   ├── view/
    │   │   ├── CanvasView.java          # main canvas, tools, camera, render
    │   │   ├── SidebarView.java         # bulb + track + tabs
    │   │   ├── ThreadTab.java
    │   │   ├── BaseCellTab.java
    │   │   ├── ToolbarView.java         # footer bar + zoom slider
    │   │   ├── MinimapView.java
    │   │   ├── BeadRenderer.java        # (used by palette chips)
    │   │   ├── HelpDialog.java
    │   │   └── DetailsDialog.java
    │   └── io/
    │       ├── ProjectIO.java           # save/load .beadproj (Jackson)
    │       └── Exporter.java            # PNG export + component details
    └── resources/com/beadweaver/
        └── style.css
```

---

# File format — `.beadproj`
A JSON file. Top-level shape:
```json
{
  "beadTypes": [
    { "id": "bt_red_round", "name": "Red Round", "shape": "round",
      "size": 18.0, "holeRadius": 3.0, "color": "#d9433f",
      "brightness": 0.8, "finish": "glossy" }
  ],
  "threadTypes": [
    { "id": "tt_red", "color": "#c0392b", "thickness": 2.0 }
  ],
  "beads": [
    { "id": "b...", "typeId": "bt_red_round",
      "x": 300.0, "y": 200.0, "rotation": 0.0, "holeAngle": 0.0 }
  ],
  "threads": [
    { "id": "t...", "typeId": "tt_red",
      "passes": [
        { "beadId": "b...", "point": {"x": 286.5, "y": 200.0},
                            "exit":  {"x": 313.5, "y": 200.0} }
      ] }
  ],
  "cells": [ ],
  "cellInstances": [ ],
  "bulbOn": false
}
```
* `passes` is the ordered list of thread passes. Each pass has a
`beadId` (or `null` for a free waypoint), the `point` where the thread
enters the bead's hole slot, and the `exit` where it leaves.
* `holeRadius` is the physical bore radius of a bead; older files without
it load with the fallback `max(1, size × 0.15)`.
* Unknown fields in a file are ignored (forward-compatible loading).

---

# Design notes

* **Rendering is screen-space only**. There is no `g.scale()` camera. World
coordinates are converted to screen with
`screen = world × zoom + pan`, and mouse input is converted back with
`world = (screen − pan) / zoom`. This keeps hit-testing and drawing in sync
at every zoom level.
* **Thread is a list of passes**, not a free polyline. Every pass either goes
through a bead's hole (entry → exit) or is a free waypoint. Rendering walks
the passes and draws `prev.exit → pass.entry` (external) then
`pass.entry → pass.exit` (in-hole). `bulb` and `track` views just filter
which segments to draw.
* **Thickness is derived**, not stored. See Thread thickness above.
* **Undo/redo is JSON snapshot based**. Each mutation commits a serialized
`Project`; undo/redo re-hydrates the live project from a snapshot. The
stack is capped at 50.
* **Cell instances keep their own beads and thread**. `CellTiler` clones the
beads and rewires thread pass `beadIds` through an `oldId → newId` map so
each instance's thread references the instance's own beads, not the
original cell's. Instances are flattened into `project.beads` /
`project.threads` so every tool (select, thread, bulb, track, connect)
works on them like any other bead.

---

# Known limitations / possible follow-ups

* Undo/redo re-parses the entire JSON snapshot per undo — fine for typical
projects; a diff-based history would be faster for very large designs.
* **Connect** merges threads by appending the second thread's passes as-is.
If you need the "nearest endpoint" ordering, reverse the second thread's
passes before appending.
* No "prompt on window close" (add `stage.setOnCloseRequest` with
`confirmDiscard()` if desired).
* The minimap shows bead dots and thread lines; cell bounding boxes aren't
drawn there.
* Packaging uses Launch4j on JDK 8 (an installed JRE is required on the
target machine). Moving to JDK 11+/17 would enable `jpackage` for a fully
self-contained installer.
* `ThreadType.thickness` remains in the model only as a fallback for threads
with no bead passes. The Thread tab no longer surfaces it prominently.

---

# Troubleshooting
Symptom|Fix
---|---
`UnrecognizedPropertyException: ... ThreadPath$Pass ... "bead"` on undo/open|`History` and `ProjectIO` must configure Jackson with `FAIL_ON_UNKNOWN_PROPERTIES = false` (already included). Also run `mvn clean` / NetBeans Clean and Build — a stale `Pass.class` from an earlier schema can cause the mismatch.
`ClassNotFoundException: javafx.application.Application`|You're on OpenJDK 8 without JavaFX on the module path — see OpenJDK 8 setup.
PNG export fails with a `SwingFXUtils` error|On OpenJDK 8, add the `javafx-swing` jar to the module path (`--add-modules javafx.swing`).
Bead drops from the palette don't appear|The dragboard payload must be `"bead:<typeId>"` (or `"cell:<cellId>"`); check `SidebarView` / `BaseCellTab` set that prefix.
Right-click doesn't finish the thread|Ensure no `ContextMenu` / `setOnContextMenuRequested` handler swallows the secondary click on the canvas.
Thread thickness looks too thick/thin|Thickness is `0.8 × 2 × minHoleRadius`over the beads the thread passes. Adjust the bead types' `holeRadius` (default `size × 0.15` for old files).
Undo does nothing after loading a new project|`replaceProject` resets the history baseline; the first change after a load is the first undo step.

---

# License
MIT License

---
