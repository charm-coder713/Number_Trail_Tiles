package numbertrail.solver;

import numbertrail.model.Adjacency;
import numbertrail.model.PuzzleModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Generates random Number Trail Tiles puzzles.
 *
 * <p>Algorithm:
 * <ol>
 *   <li>Build a random Hamiltonian path on the grid using a random walk
 *       with backtracking (Warnsdorff-inspired but fully random).
 *   <li>Start with clues = {1, N*N} only.
 *   <li>Add randomly chosen intermediate positions as clues until the
 *       solver reports a unique solution.
 * </ol>
 */
public final class Generator {

    private final int      size;
    private final Adjacency adjacency;
    private final Random   rng;

    public Generator(int size, Adjacency adjacency, long seed) {
        this.size      = size;
        this.adjacency = adjacency;
        this.rng       = new Random(seed);
    }

    public Generator(int size, Adjacency adjacency) {
        this(size, adjacency, System.nanoTime());
    }

    /**
     * Generates a puzzle and returns it as a {@link PuzzleModel}.
     * This method may run for a few hundred milliseconds on 7×7 grids;
     * call it from a SwingWorker.
     *
     * @return a PuzzleModel with a unique solution, or null if generation
     *         failed (very unlikely for reasonable sizes)
     */
    public PuzzleModel generate() {
        int[] path = buildRandomPath();
        if (path == null) return null;               // backtracking exhausted

        // path[k] = flat index of the cell that holds number k+1
        // Convert to (r,c) pairs
        int N = size * size;

        // Start with endpoints as clues
        List<Integer> cluePositions = new ArrayList<>();
        cluePositions.add(0);       // number 1
        cluePositions.add(N - 1);   // number N*N

        // Build candidate middle positions and shuffle
        List<Integer> candidates = new ArrayList<>();
        for (int i = 1; i < N - 1; i++) candidates.add(i);
        Collections.shuffle(candidates, rng);

        // Add clues until unique
        PuzzleModel puzzle = buildModel(path, cluePositions);
        for (int idx : candidates) {
            if (Solver.isUnique(puzzle)) break;
            cluePositions.add(idx);
            puzzle = buildModel(path, cluePositions);
        }

        return Solver.isUnique(puzzle) ? puzzle : null;
    }

    // ------------------------------------------------------------------ //

    private int[] buildRandomPath() {
        int N = size * size;
        int[] pathByStep = new int[N];   // pathByStep[step] = flat cell index
        int[] cellToStep = new int[N];
        java.util.Arrays.fill(cellToStep, -1);

        // Random start
        int startFlat = rng.nextInt(N);
        return walkFrom(startFlat, 0, pathByStep, cellToStep, N);
    }

    private int[] walkFrom(int flat, int step, int[] pathByStep, int[] cellToStep, int N) {
        pathByStep[step] = flat;
        cellToStep[flat]  = step;

        if (step == N - 1) return pathByStep.clone();

        // Collect neighbours in random order
        List<Integer> neighbours = new ArrayList<>();
        int r = flat / size, c = flat % size;
        for (int dr = -1; dr <= 1; dr++)
            for (int dc = -1; dc <= 1; dc++) {
                if (!adjacency.isValid(dr, dc)) continue;
                int nr = r + dr, nc = c + dc;
                if (nr < 0 || nr >= size || nc < 0 || nc >= size) continue;
                int nf = nr * size + nc;
                if (cellToStep[nf] < 0) neighbours.add(nf);
            }
        Collections.shuffle(neighbours, rng);

        for (int next : neighbours) {
            int[] result = walkFrom(next, step + 1, pathByStep, cellToStep, N);
            if (result != null) return result;
        }

        // Backtrack
        cellToStep[flat] = -1;
        return null;
    }

    private PuzzleModel buildModel(int[] path, List<Integer> cluePositions) {
        // path[step] = flat cell index; so number (step+1) lives at flat index path[step]
        int[] clueTriplets = new int[cluePositions.size() * 3];
        int t = 0;
        for (int step : cluePositions) {
            int flat = path[step];
            clueTriplets[t++] = flat / size;
            clueTriplets[t++] = flat % size;
            clueTriplets[t++] = step + 1;
        }
        return new PuzzleModel(size, adjacency, clueTriplets);
    }
}
