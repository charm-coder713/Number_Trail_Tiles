package numbertrail.model;

/**
 * Immutable description of a single problem found during Verify.
 */
public final class Problem {

    public enum Type {
        EMPTY_CELL,
        DUPLICATE_NUMBER,
        NON_ADJACENT_SUCCESSOR,
        FIXED_CLUE_CHANGED
    }

    public final Type   type;
    public final int    row, col;
    public final String message;

    public Problem(Type type, int row, int col, String message) {
        this.type    = type;
        this.row     = row;
        this.col     = col;
        this.message = message;
    }

    @Override
    public String toString() { return message; }
}
