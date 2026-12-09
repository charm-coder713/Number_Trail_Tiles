package numbertrail.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a snapshot of every player-controlled cell for undo / redo.
 * Fixed clue values are never stored in a Move – they cannot change.
 */
public final class Move {

    /** One changed cell: row, column, old value (0 = empty), new value. */
    public record CellChange(int row, int col, int oldValue, int newValue) {}

    private final List<CellChange> changes;

    public Move(List<CellChange> changes) {
        this.changes = Collections.unmodifiableList(new ArrayList<>(changes));
    }

    public List<CellChange> changes() { return changes; }

    /** Convenience: single-cell move. */
    public static Move single(int row, int col, int oldValue, int newValue) {
        return new Move(List.of(new CellChange(row, col, oldValue, newValue)));
    }
}
