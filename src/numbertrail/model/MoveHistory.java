package numbertrail.model;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Classic undo / redo stack backed by two deques.
 * Performing a new action clears the redo stack.
 */
public final class MoveHistory {

    private final Deque<Move> undoStack = new ArrayDeque<>();
    private final Deque<Move> redoStack = new ArrayDeque<>();

    /** Push a new forward move; clears the redo stack. */
    public void push(Move move) {
        undoStack.push(move);
        redoStack.clear();
    }

    /** Returns true if there is something to undo. */
    public boolean canUndo() { return !undoStack.isEmpty(); }

    /** Returns true if there is something to redo. */
    public boolean canRedo() { return !redoStack.isEmpty(); }

    /** Pops the latest move for undoing and pushes it to redo. */
    public Move undo() {
        if (!canUndo()) throw new IllegalStateException("Nothing to undo");
        Move m = undoStack.pop();
        redoStack.push(m);
        return m;
    }

    /** Pops the latest undone move for redoing and pushes it back to undo. */
    public Move redo() {
        if (!canRedo()) throw new IllegalStateException("Nothing to redo");
        Move m = redoStack.pop();
        undoStack.push(m);
        return m;
    }

    /** Clears both stacks (e.g. when a new puzzle is loaded). */
    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}
