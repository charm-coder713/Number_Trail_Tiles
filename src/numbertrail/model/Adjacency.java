package numbertrail.model;

/**
 * Defines the adjacency rule for the puzzle:
 * ORTHOGONAL – only the 4 cardinal neighbours,
 * DIAGONAL   – all 8 Moore neighbours.
 */
public enum Adjacency {
    ORTHOGONAL, DIAGONAL;

    /** True when (dr, dc) represents a valid step under this rule. */
    public boolean isValid(int dr, int dc) {
        if (dr == 0 && dc == 0) return false;
        if (Math.abs(dr) > 1 || Math.abs(dc) > 1) return false;
        return this == DIAGONAL || (dr == 0 || dc == 0);
    }
}
