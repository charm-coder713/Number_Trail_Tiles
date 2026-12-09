package numbertrail.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Central model for the Number Trail Tiles puzzle.
 *
 * <p>Grid coordinates are (row, col) with (0,0) at the top-left.
 * Value 0 means the cell is empty. Fixed clues are locked and cannot
 * be overwritten by the player.
 *
 * <p>Trail mode: the trail is stored as an ordered list of (row,col)
 * pairs. Each position in the list corresponds to the number at that
 * step (trail[0] holds number 1, trail[1] holds number 2, etc.).
 */
public final class PuzzleModel {

    // ------------------------------------------------------------------ //
    //  Core state                                                          //
    // ------------------------------------------------------------------ //

    private final int        size;          // N (NxN grid)
    private final Adjacency  adjacency;
    private final int[][]    grid;          // current values (0 = empty)
    private final boolean[][] fixed;        // true = clue, cannot be changed

    /** Trail as ordered list of [row, col] pairs. */
    private final List<int[]> trail = new ArrayList<>();

    private final MoveHistory history = new MoveHistory();

    // ------------------------------------------------------------------ //
    //  Construction                                                        //
    // ------------------------------------------------------------------ //

    /**
     * Creates a new puzzle from raw clue data.
     *
     * @param size      grid dimension (e.g. 5 for 5×5)
     * @param adjacency adjacency rule
     * @param clues     interleaved int triplets: row, col, value, …
     */
    public PuzzleModel(int size, Adjacency adjacency, int... clues) {
        this.size      = size;
        this.adjacency = adjacency;
        this.grid      = new int[size][size];
        this.fixed     = new boolean[size][size];
        if (clues.length % 3 != 0)
            throw new IllegalArgumentException("Clues must be triplets (row,col,val)");

        for (int i = 0; i < clues.length; i += 3) {
            int r = clues[i], c = clues[i + 1], v = clues[i + 2];
            grid[r][c]  = v;
            fixed[r][c] = true;
        }
    }

    /** Deep-copy constructor (used by Solver to clone the board). */
    public PuzzleModel(PuzzleModel src) {
        this.size      = src.size;
        this.adjacency = src.adjacency;
        this.grid      = deepCopy(src.grid);
        this.fixed     = deepCopy(src.fixed);
        for (int[] cell : src.trail) this.trail.add(new int[]{cell[0], cell[1]});
    }

    // ------------------------------------------------------------------ //
    //  Accessors                                                           //
    // ------------------------------------------------------------------ //

    public int       size()                      { return size; }
    public Adjacency adjacency()                 { return adjacency; }
    public int       get(int r, int c)           { return grid[r][c]; }
    public boolean   isFixed(int r, int c)       { return fixed[r][c]; }
    public boolean   isEmpty(int r, int c)       { return grid[r][c] == 0; }
    public int       maxValue()                  { return size * size; }

    /** Current trail length (= highest number placed so far). */
    public int trailLength()                     { return trail.size(); }

    /** Immutable view of the trail list. */
    public List<int[]> trail()                   { return List.copyOf(trail); }

    /** Row of trail position k (0-based index → number k+1). */
    public int trailRow(int k)                   { return trail.get(k)[0]; }
    public int trailCol(int k)                   { return trail.get(k)[1]; }

    /** Returns true if (r,c) is on the trail at any position. */
    public boolean isOnTrail(int r, int c) {
        for (int[] cell : trail)
            if (cell[0] == r && cell[1] == c) return true;
        return false;
    }

    /** Index of (r,c) in the trail (-1 if not present). */
    public int trailIndexOf(int r, int c) {
        for (int i = 0; i < trail.size(); i++)
            if (trail.get(i)[0] == r && trail.get(i)[1] == c) return i;
        return -1;
    }

    public MoveHistory history() { return history; }

    // ------------------------------------------------------------------ //
    //  Trail-mode operations                                               //
    // ------------------------------------------------------------------ //

    /**
     * Tries to extend the trail to cell (r,c).
     *
     * @return true  – cell was appended successfully (or equals a fixed clue)
     *         false – move is illegal (wrong number for fixed clue,
     *                 or cell is not adjacent to the current head)
     */
    public boolean extendTrail(int r, int c) {
        int nextNumber = trail.size() + 1;

        // If the trail is empty the first cell must hold number 1
        if (trail.isEmpty()) {
            if (grid[r][c] != 1 && !isEmpty(r, c)) return false;
            // Allow starting on an empty cell – it will receive value 1
        }

        if (!trail.isEmpty()) {
            int[] head = trail.get(trail.size() - 1);
            if (!adjacency.isValid(r - head[0], c - head[1])) return false;
        }

        // If the target cell is a fixed clue it must match nextNumber
        if (fixed[r][c] && grid[r][c] != nextNumber) return false;

        // Place the number
        int oldValue = grid[r][c];
        if (!fixed[r][c]) grid[r][c] = nextNumber;
        trail.add(new int[]{r, c});

        // Record for undo (only non-fixed cells change the grid)
        if (!fixed[r][c]) {
            history.push(Move.single(r, c, oldValue, nextNumber));
        } else {
            // Fixed clue was "stepped into" – no grid change but we still
            // need a trail entry for undo; push a no-op move so undo works.
            history.push(Move.single(r, c, oldValue, oldValue));
        }
        return true;
    }

    /**
     * Backtracks the trail to position {@code keepUpTo} (exclusive).
     * E.g. keepUpTo=2 leaves only positions 0 and 1 on the trail.
     */
    public void backtrackTo(int keepUpTo) {
        if (keepUpTo < 0 || keepUpTo > trail.size()) return;

        // Build a compound move for all removed cells
        List<Move.CellChange> changes = new ArrayList<>();
        for (int i = trail.size() - 1; i >= keepUpTo; i--) {
            int[] cell = trail.get(i);
            int r = cell[0], c = cell[1];
            int currentVal = grid[r][c];
            if (!fixed[r][c]) {
                changes.add(new Move.CellChange(r, c, currentVal, 0));
                grid[r][c] = 0;
            }
            trail.remove(i);
        }
        if (!changes.isEmpty()) history.push(new Move(changes));
    }

    // ------------------------------------------------------------------ //
    //  Manual-mode operations                                              //
    // ------------------------------------------------------------------ //

    /**
     * Places a number manually in a cell (manual mode).
     * Returns false if the cell is a fixed clue.
     */
    public boolean placeManual(int r, int c, int value) {
        if (fixed[r][c]) return false;
        int old = grid[r][c];
        grid[r][c] = value;
        history.push(Move.single(r, c, old, value));
        return true;
    }

    /** Clears a non-fixed cell. */
    public boolean clearCell(int r, int c) {
        if (fixed[r][c]) return false;
        int old = grid[r][c];
        if (old == 0) return false;
        grid[r][c] = 0;
        history.push(Move.single(r, c, old, 0));
        return true;
    }

    // ------------------------------------------------------------------ //
    //  Undo / Redo                                                         //
    // ------------------------------------------------------------------ //

    /** Undoes the last move, adjusting the trail if in trail mode. */
    public void undo() {
        if (!history.canUndo()) return;
        Move m = history.undo();
        applyReverse(m);
        rebuildTrailFromGrid();
    }

    /** Redoes the last undone move. */
    public void redo() {
        if (!history.canRedo()) return;
        Move m = history.redo();
        applyForward(m);
        rebuildTrailFromGrid();
    }

    private void applyForward(Move m) {
        for (Move.CellChange ch : m.changes())
            if (!fixed[ch.row()][ch.col()]) grid[ch.row()][ch.col()] = ch.newValue();
    }

    private void applyReverse(Move m) {
        for (Move.CellChange ch : m.changes())
            if (!fixed[ch.row()][ch.col()]) grid[ch.row()][ch.col()] = ch.oldValue();
    }

    /**
     * Rebuilds the internal trail list from the current grid state.
     * The trail is the longest consecutive sequence 1,2,3,… where each
     * successive cell is adjacent to the previous one.
     */
    public void rebuildTrailFromGrid() {
        trail.clear();
        // Find cell with value 1
        int[] start = findValue(1);
        if (start == null) return;
        trail.add(start);
        int r = start[0], c = start[1];
        for (int next = 2; next <= maxValue(); next++) {
            int[] nextCell = findAdjacentWithValue(r, c, next);
            if (nextCell == null) break;
            trail.add(nextCell);
            r = nextCell[0];
            c = nextCell[1];
        }
    }

    private int[] findValue(int v) {
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                if (grid[r][c] == v) return new int[]{r, c};
        return null;
    }

    private int[] findAdjacentWithValue(int r, int c, int v) {
        for (int dr = -1; dr <= 1; dr++)
            for (int dc = -1; dc <= 1; dc++) {
                if (!adjacency.isValid(dr, dc)) continue;
                int nr = r + dr, nc = c + dc;
                if (nr < 0 || nr >= size || nc < 0 || nc >= size) continue;
                if (grid[nr][nc] == v) return new int[]{nr, nc};
            }
        return null;
    }

    // ------------------------------------------------------------------ //
    //  Verify                                                              //
    // ------------------------------------------------------------------ //

    /**
     * Verifies the entire grid and returns a list of problems.
     * An empty list means the solution is correct.
     */
    public List<Problem> verify() {
        List<Problem> problems = new ArrayList<>();
        int N = maxValue();

        // 1. Check for empty cells
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                if (grid[r][c] == 0)
                    problems.add(new Problem(Problem.Type.EMPTY_CELL, r, c,
                            "Cell (%d,%d) is empty.".formatted(r + 1, c + 1)));

        // If there are empties don't bother with further structural checks
        if (!problems.isEmpty()) return problems;

        // 2. Duplicate numbers
        boolean[] seen = new boolean[N + 1];
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++) {
                int v = grid[r][c];
                if (v < 1 || v > N) {
                    problems.add(new Problem(Problem.Type.DUPLICATE_NUMBER, r, c,
                            "Cell (%d,%d) has out-of-range value %d.".formatted(r + 1, c + 1, v)));
                    continue;
                }
                if (seen[v])
                    problems.add(new Problem(Problem.Type.DUPLICATE_NUMBER, r, c,
                            "Number %d appears more than once.".formatted(v)));
                seen[v] = true;
            }

        if (!problems.isEmpty()) return problems;

        // 3. Successor adjacency
        int[][] pos = new int[N + 1][];
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                pos[grid[r][c]] = new int[]{r, c};

        for (int k = 1; k < N; k++) {
            int[] a = pos[k], b = pos[k + 1];
            int dr = b[0] - a[0], dc = b[1] - a[1];
            if (!adjacency.isValid(dr, dc))
                problems.add(new Problem(Problem.Type.NON_ADJACENT_SUCCESSOR,
                        a[0], a[1],
                        "%d and %d are not adjacent.".formatted(k, k + 1)));
        }

        return problems;
    }

    // ------------------------------------------------------------------ //
    //  Convenience helpers                                                 //
    // ------------------------------------------------------------------ //

    /** Clears all non-fixed cells and resets the trail and history. */
    public void clearTrail() {
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                if (!fixed[r][c]) grid[r][c] = 0;
        trail.clear();
        history.clear();
    }

    /** Returns true when the puzzle has been completely and correctly solved. */
    public boolean isSolved() { return verify().isEmpty(); }

    /** Returns the grid row/col of the cell that holds {@code value}, or null. */
    public int[] positionOf(int value) { return findValue(value); }

    /** Exposes raw grid (read-only intent, used by Solver). */
    public int[][] rawGrid() { return grid; }

    /** Exposes fixed flags (read-only intent, used by Solver). */
    public boolean[][] rawFixed() { return fixed; }

    // ------------------------------------------------------------------ //
    //  Private helpers                                                     //
    // ------------------------------------------------------------------ //

    private static int[][] deepCopy(int[][] src) {
        int[][] copy = new int[src.length][];
        for (int i = 0; i < src.length; i++) copy[i] = src[i].clone();
        return copy;
    }

    private static boolean[][] deepCopy(boolean[][] src) {
        boolean[][] copy = new boolean[src.length][];
        for (int i = 0; i < src.length; i++) copy[i] = src[i].clone();
        return copy;
    }
}
