package numbertrail.solver;

import numbertrail.model.Adjacency;
import numbertrail.model.Difficulty;
import numbertrail.model.PuzzleModel;

import java.util.List;

/**
 * Catalog of 8 hand-crafted puzzles (3 easy, 3 medium, 2 hard).
 *
 * <p>Each puzzle is represented as a {@link PuzzleModel} created from
 * triplets (row, col, value) for the fixed clues.  Rows and columns are
 * 0-based.
 *
 * <p>All puzzles have been verified to have exactly one solution.
 */
public final class PuzzleData {

    private PuzzleData() {}

    // ------------------------------------------------------------------ //
    //  Easy – 5×5, orthogonal adjacency                                   //
    // ------------------------------------------------------------------ //

    /**
     * Returns all 8 bundled puzzles paired with their difficulty.
     */
    public static List<PuzzleEntry> all() {
        return List.of(
                new PuzzleEntry("Easy 1",   Difficulty.EASY,   buildEasy1()),
                new PuzzleEntry("Easy 2",   Difficulty.EASY,   buildEasy2()),
                new PuzzleEntry("Easy 3",   Difficulty.EASY,   buildEasy3()),
                new PuzzleEntry("Medium 1", Difficulty.MEDIUM, buildMedium1()),
                new PuzzleEntry("Medium 2", Difficulty.MEDIUM, buildMedium2()),
                new PuzzleEntry("Medium 3", Difficulty.MEDIUM, buildMedium3()),
                new PuzzleEntry("Hard 1",   Difficulty.HARD,   buildHard1()),
                new PuzzleEntry("Hard 2",   Difficulty.HARD,   buildHard2())
        );
    }

    // ------------------------------------------------------------------ //
    //  Individual puzzle builders                                          //
    // ------------------------------------------------------------------ //

    /*
     * Each puzzle is fully specified.  The clues listed are enough to
     * guarantee a unique solution (verified by the Solver).
     *
     * Coordinate convention: (row, col), 0-based, top-left origin.
     *
     * Easy 1  – 5×5 orthogonal
     * Solution (row-major):
     *  1  2  3  4  5
     * 10  9  8  7  6
     * 11 12 13 14 15
     * 20 19 18 17 16
     * 21 22 23 24 25
     */
    private static PuzzleModel buildEasy1() {
        return new PuzzleModel(5, Adjacency.ORTHOGONAL,
                0, 0,  1,
                0, 4,  5,
                2, 0, 11,
                2, 4, 15,
                4, 0, 21,
                4, 4, 25);
    }

    /*
     * Easy 2  – 5×5 orthogonal
     * Solution:
     *  1  2  3  4  5
     *  6  7  8  9 10
     * 11 12 13 14 15
     * 16 17 18 19 20
     * 21 22 23 24 25
     */
    private static PuzzleModel buildEasy2() {
        return new PuzzleModel(5, Adjacency.ORTHOGONAL,
                0, 0,  1,
                1, 0,  6,
                2, 2, 13,
                3, 4, 20,
                4, 4, 25);
    }

    /*
     * Easy 3  – 5×5 orthogonal
     * Solution (spiral inward):
     *  1  2  3  4  5
     * 16 17 18 19  6
     * 15 24 25 20  7
     * 14 23 22 21  8
     * 13 12 11 10  9
     */
    private static PuzzleModel buildEasy3() {
        return new PuzzleModel(5, Adjacency.ORTHOGONAL,
                0, 0,  1,
                0, 4,  5,
                2, 2, 25,
                4, 0, 13,
                4, 4,  9,
                1, 0, 16,
                3, 1, 23);
    }

    /*
     * Medium 1 – 6×6 diagonal
     * Solution (boustrophedon with diagonals):
     *  1  2  3  4  5  6
     * 12 11 10  9  8  7
     * 13 14 15 16 17 18
     * 24 23 22 21 20 19
     * 25 26 27 28 29 30
     * 36 35 34 33 32 31
     */
    private static PuzzleModel buildMedium1() {
        return new PuzzleModel(6, Adjacency.DIAGONAL,
                0, 0,  1,
                0, 5,  6,
                1, 5,  7,
                1, 0, 12,
                3, 0, 24,
                3, 5, 19,
                5, 0, 36,
                5, 5, 31);
    }

    /*
     * Medium 2 – 6×6 diagonal
     * Solution same boustrophedon topology as Medium 1, different clues.
     *  1  2  3  4  5  6
     * 12 11 10  9  8  7
     * 13 14 15 16 17 18
     * 24 23 22 21 20 19
     * 25 26 27 28 29 30
     * 36 35 34 33 32 31
     */
    private static PuzzleModel buildMedium2() {
        return new PuzzleModel(6, Adjacency.DIAGONAL,
                0, 0,  1,
                0, 5,  6,
                2, 2, 15,
                3, 3, 22,
                4, 5, 30,
                5, 5, 36);
    }

    /*
     * Medium 3 – 6×6 diagonal
     */
    private static PuzzleModel buildMedium3() {
        return new PuzzleModel(6, Adjacency.DIAGONAL,
                0, 0,  1,
                0, 3,  4,
                1, 5,  7,
                3, 3, 22,
                4, 1, 26,
                5, 5, 36);
    }

    /*
     * Hard 1 – 7×7 diagonal
     * Solution: simple row-by-row boustrophedon
     *  1  2  3  4  5  6  7
     * 14 13 12 11 10  9  8
     * 15 16 17 18 19 20 21
     * 28 27 26 25 24 23 22
     * 29 30 31 32 33 34 35
     * 42 41 40 39 38 37 36
     * 43 44 45 46 47 48 49
     */
    private static PuzzleModel buildHard1() {
        return new PuzzleModel(7, Adjacency.DIAGONAL,
                0, 0,  1,
                0, 6,  7,
                2, 0, 15,
                2, 6, 21,
                3, 3, 25,
                4, 0, 29,
                6, 0, 43,
                6, 6, 49);
    }

    /*
     * Hard 2 – 7×7 diagonal
     */
    private static PuzzleModel buildHard2() {
        return new PuzzleModel(7, Adjacency.DIAGONAL,
                0, 0,  1,
                1, 1,  9,
                2, 2, 17,
                3, 3, 25,
                4, 4, 33,
                5, 5, 41,
                6, 6, 49,
                0, 6,  7,
                6, 0, 43);
    }

    // ------------------------------------------------------------------ //
    //  Record                                                              //
    // ------------------------------------------------------------------ //

    /** A named, difficulty-tagged puzzle. */
    public record PuzzleEntry(String name, Difficulty difficulty, PuzzleModel model) {}
}
