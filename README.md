# Number Trail Tiles

A polished, single-window path puzzle game built with **Java 17+ and Swing only** (no external libraries).

---

## Concept

A square grid contains a few pre-filled numbers (clues). You draw a single continuous trail that visits **every cell exactly once**, passing through the clue numbers **in increasing order**. Consecutive cells in the trail must be neighbours (orthogonally for Easy; diagonally allowed on Medium/Hard). This is the Hidato family of puzzles.

---

## Project Layout

```
Number_Trail_Tiles/
├── src/
│   └── numbertrail/
│       ├── Main.java                   ← entry point
│       ├── Tests.java                  ← self-contained unit tests
│       ├── model/
│       │   ├── Adjacency.java          ← ORTHOGONAL / DIAGONAL enum
│       │   ├── Difficulty.java         ← EASY / MEDIUM / HARD (size, adjacency, hints)
│       │   ├── Move.java               ← immutable undo/redo record
│       │   ├── MoveHistory.java        ← undo / redo stacks
│       │   ├── Problem.java            ← verify result descriptor
│       │   └── PuzzleModel.java        ← grid state, trail, verify, undo
│       ├── solver/
│       │   ├── Solver.java             ← backtracking solver (uniqueness check, hints)
│       │   ├── Generator.java          ← random Hamiltonian-path puzzle generator
│       │   └── PuzzleData.java         ← 8 hand-crafted bundled puzzles
│       └── ui/
│           ├── Theme.java              ← all colors, fonts, sizes, timings
│           ├── GridPanel.java          ← custom-painted grid, animations
│           ├── SidePanel.java          ← verify results, hint counter
│           ├── HudPanel.java           ← buttons, timer, mode toggle
│           └── GameFrame.java          ← main window, MVC controller
└── README.md
```

---

## Compile and Run

### Requirements
- **Java 17** or later (`java --version` to check)
- No build tool required — plain `javac` / `java`

### One-line build and run (from the project root)

**Windows (PowerShell / CMD):**
```powershell
mkdir -Force out
javac -d out --release 17 -sourcepath src (Get-ChildItem -Recurse src\*.java | % { $_.FullName })
java -cp out numbertrail.Main
```

**macOS / Linux (bash):**
```bash
mkdir -p out
find src -name "*.java" | xargs javac -d out --release 17
java -cp out numbertrail.Main
```

### Step-by-step (works on all platforms)

```bash
# 1. Create output directory
mkdir out

# 2. Compile all sources
javac -d out --release 17 -sourcepath src \
  src/numbertrail/Main.java \
  src/numbertrail/Tests.java

# 3. Run the game
java -cp out numbertrail.Main
```

### Run unit tests

```bash
java -cp out numbertrail.Tests
```

Expected output:
```
=== Number Trail Tiles – Unit Tests ===

[PASS] ORTHOGONAL valid N
[PASS] ORTHOGONAL valid S
...
[PASS] Puzzle 'Hard 2' has unique solution
...
=== Results: 28 passed, 0 failed ===
```

---

## How to Play

### Trail Mode (default)
1. Click the cell containing **1** to start your trail.
2. Click adjacent cells to extend the trail (the next number is assigned automatically).
3. Clicking a cell already on the trail **backtracks** to that point.
4. Click **Verify** to check your solution. Errors are highlighted in red and listed in the side panel.

### Manual Mode
1. Click **Manual Mode** toggle to switch.
2. Click any cell to select it (blue highlight).
3. Type a number (1–N²). Two-digit numbers: type both digits within 0.9 s (e.g. `2` then `5` → 25).
4. Press **Delete** or **Backspace** to clear the selected cell.

### Controls

| Button       | Action                                                      |
|--------------|-------------------------------------------------------------|
| Verify       | Check the grid, highlight errors                            |
| Undo         | Undo the last change                                        |
| Redo         | Redo the last undone change                                 |
| Clear Trail  | Remove all player-entered numbers and reset the trail       |
| Hint         | Highlight the next correct cell (limited per puzzle)        |
| Solve        | Fill in the complete solution (uses the backtracking solver)|
| New Puzzle   | Load the next bundled puzzle for the current difficulty     |
| Manual Mode  | Toggle between trail-drawing and free-entry modes           |

---

## Architecture Notes

### MVC Separation
- **Model** — `PuzzleModel`, `Move`, `MoveHistory`, `Problem`
- **View** — `GridPanel` (custom painting), `SidePanel`, `HudPanel`
- **Controller** — `GameFrame` (wires events to model mutations)

### Solver
`Solver.java` uses recursive backtracking:
1. Iterates values 1 → N².
2. If a value is a fixed clue the cell is predetermined; otherwise all empty adjacent cells are candidates.
3. Solutions are counted up to a configurable maximum (default 2) so uniqueness can be determined cheaply without exhaustive search.

`Solver.uniqueSolution()` returns `null` when the puzzle has 0 or 2+ solutions. The game runs this off the EDT via `SwingWorker` so the UI stays responsive.

### Generator
`Generator.java` builds random puzzles:
1. Generates a random Hamiltonian path via a randomised depth-first walk with backtracking.
2. Starts with clues = {1, N²}.
3. Adds randomly chosen intermediate positions until `Solver.isUnique()` returns true.

### Animations
All animations are driven by `javax.swing.Timer`:
- **Pulse ring** — 16 ms timer, sine-wave alpha/radius on the trail head cell.
- **Shake** — 30 ms timer, 6 frames of sinusoidal horizontal offset on a rejected cell.
- **Success wave** — 40 ms timer, progressively illuminates each trail cell in order, then shows an overlay.

---

## Adding New Puzzles

Open `src/numbertrail/solver/PuzzleData.java` and follow the existing pattern:

```java
private static PuzzleModel buildMyPuzzle() {
    return new PuzzleModel(
        5,                       // grid size (5×5)
        Adjacency.ORTHOGONAL,    // or DIAGONAL
        // triplets: row, col, value (0-based)
        0, 0,  1,                // top-left = 1
        2, 4, 13,                // middle-right area = 13
        4, 4, 25                 // bottom-right = 25 (N²)
    );
}
```

Then add it to the `all()` list:

```java
new PuzzleEntry("My Puzzle", Difficulty.EASY, buildMyPuzzle()),
```

Run `Tests.java` to verify uniqueness:
```
[PASS] Puzzle 'My Puzzle' has unique solution
```

If the test fails, add more clues until the solver reports uniqueness.

---

## Extending the Game

### Blocked / wall cells
Add a `boolean[][] blocked` array to `PuzzleModel`. Skip blocked cells in the solver's candidate loop, in `Adjacency.isValid`, and grey them out in `GridPanel.drawCell`.

### Rectangular grids
Change `size` to separate `rows` and `cols` in `PuzzleModel`. Update all nested loops, `maxValue()`, and the grid-panel sizing in `GridPanel.getPreferredSize`.

### Daily puzzle
Store puzzles as JSON (or a plain text format) in a `resources/` folder. Load today's entry by indexing with `LocalDate.now().getDayOfYear()`. Sign the resource file with a SHA-256 hash to prevent cheating.

### Bigger grids / performance
The backtracking solver is fast enough for 7×7 (≈49 cells). For 10×10+ consider:
- **Constraint propagation** (AC-3) to prune candidates before recursing.
- **Warnsdorff's heuristic** to order candidates by fewest onward moves.

---

## License
MIT — do whatever you like.
