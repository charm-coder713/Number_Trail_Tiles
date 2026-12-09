package numbertrail.ui;

import numbertrail.model.Difficulty;
import numbertrail.model.Problem;
import numbertrail.model.PuzzleModel;
import numbertrail.solver.PuzzleData;
import numbertrail.solver.Solver;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * Main application window for Number Trail Tiles.
 *
 * <p>Implements MVC-style separation:
 * <ul>
 *   <li>Model: {@link PuzzleModel} (held by {@code model}</li>
 *   <li>View:  {@link GridPanel}, {@link SidePanel}, {@link HudPanel}</li>
 *   <li>Controller: this class — wires UI events to model mutations</li>
 * </ul>
 */
public final class GameFrame extends JFrame {

    // ------------------------------------------------------------------ //
    //  Model                                                               //
    // ------------------------------------------------------------------ //

    /** Current puzzle model. Replaced atomically when a new puzzle loads. */
    private PuzzleModel model;

    /** Cached unique solution for hint / solve. May be null while computing. */
    private volatile int[] solution;

    /** Current difficulty selection. */
    private Difficulty currentDifficulty = Difficulty.EASY;

    /** Hints used in the current puzzle. */
    private int hintsUsed = 0;

    /** Index into the bundled puzzle list. */
    private int puzzleIndex = 0;

    /** Whether input is blocked (e.g. during success animation). */
    private volatile boolean inputBlocked = false;

    // ------------------------------------------------------------------ //
    //  View                                                                //
    // ------------------------------------------------------------------ //

    private GridPanel  gridPanel;
    private SidePanel  sidePanel;
    private HudPanel   hudPanel;

    // ------------------------------------------------------------------ //
    //  Construction                                                        //
    // ------------------------------------------------------------------ //

    public GameFrame() {
        super("Number Trail Tiles");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        buildUI();
        loadPuzzle(currentDifficulty, 0);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ------------------------------------------------------------------ //
    //  UI Construction                                                     //
    // ------------------------------------------------------------------ //

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Grid panel
        gridPanel = new GridPanel(
                () -> model,
                this::onCellClick);

        // Side panel
        sidePanel = new SidePanel();

        // HUD panel
        hudPanel = new HudPanel();

        // Wire HUD buttons
        hudPanel.onVerify        (e -> doVerify());
        hudPanel.onUndo          (e -> doUndo());
        hudPanel.onRedo          (e -> doRedo());
        hudPanel.onClear         (e -> doClear());
        hudPanel.onHint          (e -> doHint());
        hudPanel.onSolve         (e -> doSolve());
        hudPanel.onNewPuzzle     (e -> doNewPuzzle());
        hudPanel.onManualToggle  (e -> doToggleManual());
        hudPanel.onDifficultyChange(e -> {
            currentDifficulty = hudPanel.getDifficulty();
            puzzleIndex       = 0;
        });

        // Keyboard listener for manual mode
        gridPanel.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { handleKeyPress(e); }
        });

        // Title bar
        JLabel title = new JLabel("Number Trail Tiles");
        title.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 22));
        title.setForeground(Theme.ACCENT);
        title.setBorder(new EmptyBorder(0, 0, 4, 0));

        // Center – grid + side
        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setOpaque(false);

        JScrollPane gridScroll = new JScrollPane(gridPanel,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        gridScroll.setBorder(null);
        gridScroll.setOpaque(false);
        gridScroll.getViewport().setOpaque(false);

        center.add(gridScroll, BorderLayout.CENTER);
        center.add(sidePanel,  BorderLayout.EAST);

        root.add(title,    BorderLayout.NORTH);
        root.add(center,   BorderLayout.CENTER);
        root.add(hudPanel, BorderLayout.SOUTH);

        setContentPane(root);
    }

    // ------------------------------------------------------------------ //
    //  Puzzle loading                                                      //
    // ------------------------------------------------------------------ //

    /**
     * Loads a bundled puzzle of the given difficulty.
     * Solving for uniqueness runs off the EDT.
     */
    private void loadPuzzle(Difficulty diff, int index) {
        List<PuzzleData.PuzzleEntry> all = PuzzleData.all();

        // Filter to matching difficulty
        List<PuzzleData.PuzzleEntry> matching = all.stream()
                .filter(e -> e.difficulty() == diff)
                .toList();

        if (matching.isEmpty()) return;

        int safeIndex = index % matching.size();
        PuzzleData.PuzzleEntry entry = matching.get(safeIndex);

        setModel(entry.model());
        setTitle("Number Trail Tiles — " + entry.name());
        sidePanel.setStatus("Click the cell holding <b>1</b> to start your trail.");
        sidePanel.clearProblems();
        sidePanel.setHintsRemaining(diff.maxHints);
        gridPanel.clearErrors();
        gridPanel.clearHints();
        hudPanel.resetTimer();
        hudPanel.startTimer();
        hudPanel.setNextNumber(1);
        inputBlocked = false;
        hintsUsed    = 0;
        updateUndoRedo();

        // Solve in background
        solution = null;
        PuzzleModel snapshot = new PuzzleModel(entry.model());
        new SwingWorker<int[], Void>() {
            @Override protected int[] doInBackground() { return Solver.uniqueSolution(snapshot); }
            @Override protected void done() {
                try { solution = get(); }
                catch (Exception ex) { solution = null; }
            }
        }.execute();
    }

    private void setModel(PuzzleModel m) {
        model = m;
        model.clearTrail();       // ensure clean state
        // Rebuild grid panel preferred size
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    // ------------------------------------------------------------------ //
    //  Cell click (trail mode)                                             //
    // ------------------------------------------------------------------ //

    private void onCellClick(int r, int c) {
        if (inputBlocked) return;
        if (gridPanel.isManualMode()) return;

        List<int[]> trail = model.trail();
        int trailLen = trail.size();

        // Click on trail head → backtrack one step
        if (trailLen > 0) {
            int[] head = trail.get(trailLen - 1);
            if (head[0] == r && head[1] == c) {
                model.backtrackTo(trailLen - 1);
                afterModelChange();
                return;
            }
        }

        // Click on any other trail cell → backtrack to that position
        int existingIdx = model.trailIndexOf(r, c);
        if (existingIdx >= 0) {
            // Keep cells 0..existingIdx, remove the rest
            model.backtrackTo(existingIdx + 1);
            afterModelChange();
            return;
        }

        // Attempt to extend trail
        boolean ok = model.extendTrail(r, c);
        if (!ok) {
            gridPanel.shakeCell(r, c);
            int nextNum = model.trailLength() + 1;
            if (model.isFixed(r, c)) {
                sidePanel.setStatus("Fixed clue needs <b>" + model.get(r, c) +
                        "</b>, but next is <b>" + nextNum + "</b>.");
            } else if (!trail.isEmpty()) {
                sidePanel.setStatus("Cell (" + (r+1) + "," + (c+1) +
                        ") is not adjacent to the trail head.");
            } else {
                sidePanel.setStatus("Start from the cell containing <b>1</b>.");
            }
            return;
        }

        afterModelChange();

        // Auto-check win
        if (model.trailLength() == model.maxValue()) checkWin();
    }

    // ------------------------------------------------------------------ //
    //  Keyboard input (manual mode)                                        //
    // ------------------------------------------------------------------ //

    /**
     * Accumulates typed digits for multi-digit entry (e.g. "2" then "5" → 25).
     * A timer clears it after 1 second of inactivity, committing the current value.
     */
    private int    digitBuffer   = 0;
    private Timer  digitTimer    = null;

    private void handleKeyPress(KeyEvent e) {
        if (inputBlocked) return;
        if (!gridPanel.isManualMode()) return;

        int r = gridPanel.getSelectedRow(), c = gridPanel.getSelectedCol();
        if (r < 0 || c < 0) return;

        int code = e.getKeyCode();

        if (code == KeyEvent.VK_DELETE || code == KeyEvent.VK_BACK_SPACE) {
            commitDigit(0);          // clear
            model.clearCell(r, c);
            afterModelChange();
            return;
        }

        char ch = e.getKeyChar();
        if (ch >= '0' && ch <= '9') {
            int d = ch - '0';
            int candidate = digitBuffer * 10 + d;

            if (candidate > model.maxValue()) {
                // Too large — start fresh with this digit
                candidate = d;
            }
            digitBuffer = candidate;

            // Reset the commit timer
            if (digitTimer != null) digitTimer.stop();
            digitTimer = new Timer(900, ev -> {
                commitDigit(r, c);
            });
            digitTimer.setRepeats(false);
            digitTimer.start();

            // Immediate commit when the number is already at max digits
            if (digitBuffer >= 10 && model.maxValue() < 100) {
                commitDigit(r, c);
            }
        }
    }

    private void commitDigit(int r, int c) {
        if (digitTimer != null) { digitTimer.stop(); digitTimer = null; }
        int value = digitBuffer;
        digitBuffer = 0;
        if (value >= 1 && value <= model.maxValue()) {
            boolean placed = model.placeManual(r, c, value);
            if (!placed) gridPanel.shakeCell(r, c);
            afterModelChange();
        }
    }

    /** Overload to just clear the buffer without committing (for Delete). */
    private void commitDigit(int ignoredValue) {
        if (digitTimer != null) { digitTimer.stop(); digitTimer = null; }
        digitBuffer = 0;
    }

    // ------------------------------------------------------------------ //
    //  Action handlers                                                     //
    // ------------------------------------------------------------------ //

    private void doVerify() {
        if (inputBlocked) return;
        List<Problem> problems = model.verify();
        sidePanel.showProblems(problems);
        gridPanel.setErrorProblems(problems);
        if (problems.isEmpty()) checkWin();
    }

    private void doUndo() {
        if (inputBlocked) return;
        model.undo();
        gridPanel.clearErrors();
        afterModelChange();
    }

    private void doRedo() {
        if (inputBlocked) return;
        model.redo();
        gridPanel.clearErrors();
        afterModelChange();
    }

    private void doClear() {
        if (inputBlocked) return;
        model.clearTrail();
        gridPanel.clearErrors();
        gridPanel.clearHints();
        sidePanel.clearProblems();
        afterModelChange();
        hudPanel.setNextNumber(1);
    }

    private void doHint() {
        if (inputBlocked) return;
        int maxHints = currentDifficulty.maxHints;
        if (hintsUsed >= maxHints) {
            sidePanel.setStatus("<b>No hints remaining.</b>");
            return;
        }
        if (solution == null) {
            sidePanel.setStatus("Solver is still computing — try again in a moment.");
            return;
        }

        // Check if player's current trail is consistent with the solution
        int size = model.size();
        for (int i = 0; i < model.trailLength(); i++) {
            int r = model.trailRow(i), c = model.trailCol(i);
            int flatIdx = r * size + c;
            if (solution[flatIdx] != i + 1) {
                sidePanel.setStatus("Your trail diverges from the solution. Try backtracking.");
                return;
            }
        }

        int[] hint = Solver.nextHintCell(model, solution);
        if (hint == null) {
            sidePanel.setStatus("Trail is already complete!");
            return;
        }

        hintsUsed++;
        sidePanel.setHintsRemaining(maxHints - hintsUsed);
        gridPanel.showHint(hint[0], hint[1]);
        int nextNum = model.trailLength() + 1;
        sidePanel.setStatus("Hint: next number <b>" + nextNum + "</b> is at row "
                + (hint[0] + 1) + ", col " + (hint[1] + 1) + ".");
        hudPanel.setHintEnabled(hintsUsed < maxHints);
    }

    private void doSolve() {
        if (inputBlocked) return;
        if (solution == null) {
            sidePanel.setStatus("Solver is still computing — try again.");
            return;
        }
        int size = model.size();
        // Fill the entire grid from the solution
        model.clearTrail();
        for (int v = 1; v <= model.maxValue(); v++) {
            int[] pos = findInSolution(solution, v, size);
            if (pos != null && !model.isFixed(pos[0], pos[1])) {
                model.placeManual(pos[0], pos[1], v);
            }
        }
        model.rebuildTrailFromGrid();
        gridPanel.clearErrors();
        afterModelChange();
        checkWin();
    }

    private void doNewPuzzle() {
        puzzleIndex++;
        loadPuzzle(currentDifficulty, puzzleIndex);
        gridPanel.stopAnimations();
        pack();
    }

    private void doToggleManual() {
        boolean manual = hudPanel.isManualMode();
        gridPanel.setManualMode(manual);
        if (manual) {
            sidePanel.setStatus("Manual mode: select a cell and type a number.");
        } else {
            sidePanel.setStatus("Trail mode: click cells to draw your path.");
        }
    }

    // ------------------------------------------------------------------ //
    //  After every model mutation                                          //
    // ------------------------------------------------------------------ //

    private void afterModelChange() {
        gridPanel.repaint();
        updateUndoRedo();

        int trailLen = model.trailLength();
        int nextNum  = trailLen + 1;
        if (nextNum <= model.maxValue()) {
            hudPanel.setNextNumber(nextNum);
            if (!gridPanel.isManualMode())
                sidePanel.setStatus("Next number: <b>" + nextNum + "</b>");
        } else {
            hudPanel.clearNextNumber();
        }
    }

    private void updateUndoRedo() {
        hudPanel.setUndoEnabled(model.history().canUndo());
        hudPanel.setRedoEnabled(model.history().canRedo());
    }

    // ------------------------------------------------------------------ //
    //  Win detection                                                       //
    // ------------------------------------------------------------------ //

    private void checkWin() {
        List<Problem> problems = model.verify();
        if (problems.isEmpty()) {
            hudPanel.stopTimer();
            inputBlocked = true;
            long elapsed  = hudPanel.elapsedSeconds();
            sidePanel.setStatus("🎉 <b>Solved!</b> Time: " + formatTime(elapsed));
            sidePanel.clearProblems();
            gridPanel.runSuccessAnimation(() -> inputBlocked = false);
        }
    }

    // ------------------------------------------------------------------ //
    //  Helpers                                                             //
    // ------------------------------------------------------------------ //

    private static int[] findInSolution(int[] solution, int value, int size) {
        for (int i = 0; i < solution.length; i++)
            if (solution[i] == value) return new int[]{i / size, i % size};
        return null;
    }

    private static String formatTime(long seconds) {
        return "%02d:%02d".formatted(seconds / 60, seconds % 60);
    }
}
