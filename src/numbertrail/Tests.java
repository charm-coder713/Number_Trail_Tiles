package numbertrail;

import numbertrail.model.Adjacency;
import numbertrail.model.Problem;
import numbertrail.model.PuzzleModel;
import numbertrail.solver.PuzzleData;
import numbertrail.solver.Solver;

import java.util.List;

/**
 * Self-contained unit tests for Number Trail Tiles.
 *
 * <p>Run with:
 * <pre>
 *   javac -d out -sourcepath src src/numbertrail/Tests.java
 *   java  -cp out numbertrail.Tests
 * </pre>
 *
 * <p>Each test prints PASS or FAIL. The main method exits with code 1 if
 * any test fails.
 */
public final class Tests {

    private static int passed = 0, failed = 0;

    public static void main(String[] args) {
        System.out.println("=== Number Trail Tiles – Unit Tests ===\n");

        testAdjacency();
        testVerifyValid();
        testVerifyEmpty();
        testVerifyDuplicate();
        testVerifyNonAdjacent();
        testBacktracking();
        testSolverUniqueness();
        testAllBundledPuzzlesUnique();
        testManualMode();
        testUndoRedo();
        testTrailExtension();

        System.out.println("\n=== Results: " + passed + " passed, " + failed + " failed ===");
        if (failed > 0) System.exit(1);
    }

    // ------------------------------------------------------------------ //
    //  Adjacency checks                                                    //
    // ------------------------------------------------------------------ //

    private static void testAdjacency() {
        assertTrue("ORTHOGONAL valid N", Adjacency.ORTHOGONAL.isValid(-1, 0));
        assertTrue("ORTHOGONAL valid S", Adjacency.ORTHOGONAL.isValid( 1, 0));
        assertTrue("ORTHOGONAL valid E", Adjacency.ORTHOGONAL.isValid( 0, 1));
        assertTrue("ORTHOGONAL valid W", Adjacency.ORTHOGONAL.isValid( 0,-1));

        assertFalse("ORTHOGONAL invalid NE",   Adjacency.ORTHOGONAL.isValid(-1, 1));
        assertFalse("ORTHOGONAL invalid self",  Adjacency.ORTHOGONAL.isValid( 0, 0));
        assertFalse("ORTHOGONAL invalid far",   Adjacency.ORTHOGONAL.isValid( 2, 0));

        assertTrue("DIAGONAL valid NE",   Adjacency.DIAGONAL.isValid(-1, 1));
        assertTrue("DIAGONAL valid SW",   Adjacency.DIAGONAL.isValid( 1,-1));
        assertFalse("DIAGONAL invalid far", Adjacency.DIAGONAL.isValid( 2, 0));
        assertFalse("DIAGONAL invalid self", Adjacency.DIAGONAL.isValid(0, 0));
    }

    // ------------------------------------------------------------------ //
    //  Verify – valid                                                      //
    // ------------------------------------------------------------------ //

    private static void testVerifyValid() {
        // 3×3 trivial orthogonal puzzle: 1 2 3 / 6 5 4 / 7 8 9
        // Fix: 1(0,0), 3(0,2), 7(2,0), 9(2,2); player fills the rest
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1,
                0, 2, 3,
                2, 0, 7,
                2, 2, 9);
        // Fill remaining cells
        m.placeManual(0, 1, 2);
        m.placeManual(1, 2, 4);
        m.placeManual(1, 1, 5);
        m.placeManual(1, 0, 6);
        m.placeManual(2, 1, 8);

        List<Problem> problems = m.verify();
        assertTrue("Valid 3x3 has no problems", problems.isEmpty());
    }

    // ------------------------------------------------------------------ //
    //  Verify – empty cells                                                //
    // ------------------------------------------------------------------ //

    private static void testVerifyEmpty() {
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1, 2, 2, 9);
        List<Problem> problems = m.verify();
        assertFalse("Empty grid has problems", problems.isEmpty());
        assertTrue("First problem is EMPTY_CELL",
                problems.get(0).type == Problem.Type.EMPTY_CELL);
    }

    // ------------------------------------------------------------------ //
    //  Verify – duplicate                                                  //
    // ------------------------------------------------------------------ //

    private static void testVerifyDuplicate() {
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1, 2, 2, 9);
        // Fill all cells but put duplicate value 5
        m.placeManual(0, 1, 2);
        m.placeManual(0, 2, 3);
        m.placeManual(1, 0, 5); // duplicate
        m.placeManual(1, 1, 5); // duplicate
        m.placeManual(1, 2, 6);
        m.placeManual(2, 0, 7);
        m.placeManual(2, 1, 8);

        List<Problem> problems = m.verify();
        assertFalse("Duplicate numbers detected", problems.isEmpty());
        boolean hasDup = problems.stream().anyMatch(p -> p.type == Problem.Type.DUPLICATE_NUMBER);
        assertTrue("DUPLICATE_NUMBER problem present", hasDup);
    }

    // ------------------------------------------------------------------ //
    //  Verify – non-adjacent successor                                     //
    // ------------------------------------------------------------------ //

    private static void testVerifyNonAdjacent() {
        // Place valid values but arrange them so 3 and 4 are not adjacent
        // 1 2 4 / 6 5 3 / 7 8 9 → 3 is at (1,2), 4 is at (0,2): adjacent → OK
        // Let's put 4 far away:
        // 1 2 9 / 6 5 3 / 7 8 4 → 3→4 jumps from (1,2) to (2,2): adjacent → OK
        // For a real failure: 1 3 2 / ... → 1 at(0,0), 2 at (0,2): not adjacent
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1, 2, 2, 9);
        m.placeManual(0, 1, 3); // 2 at (0,1) skipped: 1→3 non-adjacent
        m.placeManual(0, 2, 2);
        m.placeManual(1, 0, 6);
        m.placeManual(1, 1, 5);
        m.placeManual(1, 2, 4);
        m.placeManual(2, 0, 7);
        m.placeManual(2, 1, 8);

        List<Problem> problems = m.verify();
        boolean hasNonAdj = problems.stream()
                .anyMatch(p -> p.type == Problem.Type.NON_ADJACENT_SUCCESSOR);
        assertTrue("NON_ADJACENT_SUCCESSOR detected", hasNonAdj);
    }

    // ------------------------------------------------------------------ //
    //  Backtracking                                                        //
    // ------------------------------------------------------------------ //

    private static void testBacktracking() {
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1);
        // Extend: (0,0)→(0,1)→(0,2)
        m.extendTrail(0, 0);
        m.extendTrail(0, 1);
        m.extendTrail(0, 2);
        assertEquals("Trail length after 3 extensions", 3, m.trailLength());
        assertEquals("Cell (0,2) is 3", 3, m.get(0, 2));

        // Backtrack to position 1 (remove 2 and 3, keep 1)
        m.backtrackTo(1);
        assertEquals("Trail length after backtrack", 1, m.trailLength());
        assertEquals("Cell (0,2) cleared", 0, m.get(0, 2));
        assertEquals("Cell (0,1) cleared", 0, m.get(0, 1));
        assertEquals("Cell (0,0) still 1", 1, m.get(0, 0));
    }

    // ------------------------------------------------------------------ //
    //  Solver uniqueness                                                   //
    // ------------------------------------------------------------------ //

    private static void testSolverUniqueness() {
        // A trivially over-constrained puzzle has exactly one solution
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1,
                0, 1, 2,
                0, 2, 3,
                1, 2, 4,
                1, 1, 5,
                1, 0, 6,
                2, 0, 7,
                2, 1, 8,
                2, 2, 9);
        assertTrue("Fully constrained 3x3 is unique", Solver.isUnique(m));
    }

    // ------------------------------------------------------------------ //
    //  All bundled puzzles unique                                          //
    // ------------------------------------------------------------------ //

    private static void testAllBundledPuzzlesUnique() {
        List<PuzzleData.PuzzleEntry> entries = PuzzleData.all();
        for (PuzzleData.PuzzleEntry e : entries) {
            int[] sol = Solver.uniqueSolution(e.model());
            assertTrue("Puzzle '" + e.name() + "' has unique solution", sol != null);
        }
    }

    // ------------------------------------------------------------------ //
    //  Manual mode                                                         //
    // ------------------------------------------------------------------ //

    private static void testManualMode() {
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1);
        boolean placed = m.placeManual(0, 1, 5);
        assertTrue("Can place manually", placed);
        assertEquals("Cell (0,1) is 5", 5, m.get(0, 1));

        // Cannot overwrite fixed
        boolean fixedReject = m.placeManual(0, 0, 99);
        assertFalse("Cannot overwrite fixed clue", fixedReject);
        assertEquals("Fixed clue unchanged", 1, m.get(0, 0));
    }

    // ------------------------------------------------------------------ //
    //  Undo / Redo                                                         //
    // ------------------------------------------------------------------ //

    private static void testUndoRedo() {
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1);
        m.placeManual(0, 1, 2);
        assertEquals("Placed 2", 2, m.get(0, 1));

        m.undo();
        assertEquals("After undo, cell empty", 0, m.get(0, 1));
        assertFalse("Cannot undo again", m.history().canUndo());

        m.redo();
        assertEquals("After redo, cell is 2 again", 2, m.get(0, 1));
        assertFalse("Cannot redo again", m.history().canRedo());
    }

    // ------------------------------------------------------------------ //
    //  Trail extension                                                     //
    // ------------------------------------------------------------------ //

    private static void testTrailExtension() {
        PuzzleModel m = new PuzzleModel(3, Adjacency.ORTHOGONAL,
                0, 0, 1);
        // Must start at cell 1
        boolean ok = m.extendTrail(0, 0);
        assertTrue("Can extend to cell 1", ok);

        // Adjacent move
        ok = m.extendTrail(0, 1);
        assertTrue("Can extend orthogonally", ok);
        assertEquals("Trail length is 2", 2, m.trailLength());

        // Non-adjacent move should fail
        ok = m.extendTrail(2, 2);
        assertFalse("Non-adjacent move rejected", ok);
        assertEquals("Trail length still 2", 2, m.trailLength());
    }

    // ------------------------------------------------------------------ //
    //  Assertion helpers                                                   //
    // ------------------------------------------------------------------ //

    private static void assertTrue(String name, boolean cond) {
        if (cond) { System.out.println("[PASS] " + name); passed++; }
        else      { System.out.println("[FAIL] " + name); failed++; }
    }

    private static void assertFalse(String name, boolean cond) {
        assertTrue(name, !cond);
    }

    private static void assertEquals(String name, int expected, int actual) {
        if (expected == actual) {
            System.out.println("[PASS] " + name);
            passed++;
        } else {
            System.out.println("[FAIL] " + name + " — expected " + expected + ", got " + actual);
            failed++;
        }
    }
}
