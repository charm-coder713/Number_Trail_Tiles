package numbertrail.model;

/**
 * Difficulty level – controls grid size, adjacency rule, and hint quota.
 */
public enum Difficulty {
    EASY  (5, Adjacency.ORTHOGONAL, 3),
    MEDIUM(6, Adjacency.DIAGONAL,   3),
    HARD  (7, Adjacency.DIAGONAL,   2);

    public final int      size;
    public final Adjacency adjacency;
    public final int      maxHints;

    Difficulty(int size, Adjacency adjacency, int maxHints) {
        this.size      = size;
        this.adjacency = adjacency;
        this.maxHints  = maxHints;
    }
}
