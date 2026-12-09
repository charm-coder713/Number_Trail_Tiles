package numbertrail.solver;

import numbertrail.model.Adjacency;
import numbertrail.model.PuzzleModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Backtracking solver for Number Trail Tiles.
 *
 * <p>The algorithm places numbers 1 .. N*N in order. Fixed clues constrain
 * where each value must go. At each step the solver tries every cell that
 * is adjacent to the previous one (or, for value 1, every non-fixed empty
 * cell).
 *
 * <p>Counting is capped at 2 so uniqueness can be tested cheaply:
 *   count == 1  → unique solution
 *   count >= 2  → multiple solutions
 */
public final class Solver {

    /**
     * Solves the puzzle and returns a list of solutions (at most
     * {@code maxSolutions}).
     * Each solution is a flat int[size*size] in row-major order.
     */
    public static List<int[]> solve(PuzzleModel model, int maxSolutions) {
        int size = model.size();
        Adjacency adj = model.adjacency();

        // Work on a mutable copy of the grid so we do not mutate the model
        int[][] board = copyGrid(model.rawGrid(), size);
        boolean[][] fixed = model.rawFixed();

        List<int[]> solutions = new ArrayList<>();

        // Pre-build a lookup: fixedPos[v] = {r,c} for every fixed clue v,
        // null if v is not a clue.
        int N = size * size;
        int[][] fixedPos = new int[N + 1][];
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                if (fixed[r][c]) fixedPos[board[r][c]] = new int[]{r, c};

        // Backtrack
        backtrack(board, fixed, fixedPos, size, adj, 1, -1, -1, solutions, maxSolutions);
        return solutions;
    }

    // ------------------------------------------------------------------ //

    private static void backtrack(
            int[][] board, boolean[][] fixed, int[][] fixedPos,
            int size, Adjacency adj,
            int value, int prevR, int prevC,
            List<int[]> solutions, int maxSolutions) {

        if (solutions.size() >= maxSolutions) return;

        int N = size * size;

        if (value > N) {
            // All numbers placed → record solution
            solutions.add(flatten(board, size));
            return;
        }

        // If this value is a fixed clue the cell is predetermined
        if (fixedPos[value] != null) {
            int fr = fixedPos[value][0], fc = fixedPos[value][1];
            // The fixed cell must be adjacent to the previous one (if any)
            if (prevR >= 0 && !adj.isValid(fr - prevR, fc - prevC)) return;
            backtrack(board, fixed, fixedPos, size, adj,
                    value + 1, fr, fc, solutions, maxSolutions);
            return;
        }

        // Try every candidate cell for this value
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (board[r][c] != 0) continue;          // occupied
                if (fixed[r][c]) continue;               // fixed but wrong value
                if (prevR >= 0 && !adj.isValid(r - prevR, c - prevC)) continue;

                board[r][c] = value;
                backtrack(board, fixed, fixedPos, size, adj,
                        value + 1, r, c, solutions, maxSolutions);
                if (solutions.size() >= maxSolutions) {
                    board[r][c] = 0;
                    return;
                }
                board[r][c] = 0;
            }
        }
    }

    // ------------------------------------------------------------------ //

    /** Returns true if the puzzle has exactly one solution. */
    public static boolean isUnique(PuzzleModel model) {
        return solve(model, 2).size() == 1;
    }

    /**
     * Returns the unique solution grid as an int[size*size] in row-major
     * order, or null if the puzzle has no solution or multiple solutions.
     */
    public static int[] uniqueSolution(PuzzleModel model) {
        List<int[]> sols = solve(model, 2);
        return sols.size() == 1 ? sols.get(0) : null;
    }

    /**
     * Given the player's current trail (partial solution), finds the next
     * cell that the unique solution dictates.
     *
     * @param model    current puzzle model
     * @param solution row-major solution grid from {@link #uniqueSolution}
     * @return {row, col} of the next cell, or null if indeterminate
     */
    public static int[] nextHintCell(PuzzleModel model, int[] solution) {
        if (solution == null) return null;
        int size = model.size();
        int nextNumber = model.trailLength() + 1;
        if (nextNumber > size * size) return null;

        // Find where nextNumber lives in the solution
        int flatIdx = -1;
        for (int i = 0; i < solution.length; i++)
            if (solution[i] == nextNumber) { flatIdx = i; break; }

        if (flatIdx < 0) return null;
        return new int[]{flatIdx / size, flatIdx % size};
    }

    // ------------------------------------------------------------------ //

    private static int[][] copyGrid(int[][] src, int size) {
        int[][] copy = new int[size][size];
        for (int r = 0; r < size; r++) copy[r] = src[r].clone();
        return copy;
    }

    private static int[] flatten(int[][] board, int size) {
        int[] flat = new int[size * size];
        for (int r = 0; r < size; r++)
            for (int c = 0; c < size; c++)
                flat[r * size + c] = board[r][c];
        return flat;
    }
}
