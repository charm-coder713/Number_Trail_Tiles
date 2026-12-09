package numbertrail.ui;

import numbertrail.model.Difficulty;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionListener;

/**
 * HUD panel at the bottom of the window.
 * Contains: difficulty selector, all action buttons, timer, and mode toggle.
 */
public final class HudPanel extends JPanel {

    // ------------------------------------------------------------------ //
    //  Widgets                                                             //
    // ------------------------------------------------------------------ //

    private final JComboBox<String> difficultyCombo;
    private final JButton btnVerify, btnUndo, btnRedo, btnClear;
    private final JButton btnHint,   btnNew,  btnSolve;
    private final JToggleButton btnManual;

    private final JLabel timerLabel;
    private final JLabel nextLabel;

    // ------------------------------------------------------------------ //
    //  Timer state                                                         //
    // ------------------------------------------------------------------ //

    private Timer  swingTimer;
    private long   startEpoch = 0;
    private boolean running   = false;

    // ------------------------------------------------------------------ //
    //  Constructor                                                         //
    // ------------------------------------------------------------------ //

    public HudPanel() {
        setLayout(new BorderLayout(12, 0));
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(10, 16, 10, 16));

        // ---- Left: difficulty + new puzzle ----
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);

        difficultyCombo = new JComboBox<>(new String[]{"Easy", "Medium", "Hard"});
        difficultyCombo.setFont(Theme.UI_FONT);
        difficultyCombo.setFocusable(false);

        btnNew = makeButton("New Puzzle");

        JLabel diffLabel = new JLabel("Difficulty:");
        diffLabel.setFont(Theme.UI_FONT);
        left.add(diffLabel);
        left.add(difficultyCombo);
        left.add(btnNew);

        // ---- Center: main actions ----
        JPanel center = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        center.setOpaque(false);

        btnVerify = makeButton("Verify");
        btnUndo   = makeButton("Undo");
        btnRedo   = makeButton("Redo");
        btnClear  = makeButton("Clear Trail");
        btnHint   = makeButton("Hint");
        btnSolve  = makeButton("Solve");

        btnManual = new JToggleButton("Manual Mode");
        btnManual.setFont(Theme.UI_FONT);
        btnManual.setFocusable(false);
        styleToggle(btnManual);

        center.add(btnVerify);
        center.add(btnUndo);
        center.add(btnRedo);
        center.add(btnClear);
        center.add(btnHint);
        center.add(btnSolve);
        center.add(btnManual);

        // ---- Right: timer + next-number status ----
        JPanel right = new JPanel(new GridLayout(2, 1, 0, 2));
        right.setOpaque(false);

        timerLabel = new JLabel("00:00", SwingConstants.RIGHT);
        timerLabel.setFont(new Font(Theme.FONT_NAME, Font.BOLD, 16));
        timerLabel.setForeground(Theme.ACCENT);

        nextLabel = new JLabel(" ", SwingConstants.RIGHT);
        nextLabel.setFont(Theme.UI_FONT);
        nextLabel.setForeground(Theme.MUTED);

        right.add(timerLabel);
        right.add(nextLabel);

        add(left,   BorderLayout.WEST);
        add(center, BorderLayout.CENTER);
        add(right,  BorderLayout.EAST);
    }

    // ------------------------------------------------------------------ //
    //  Button wiring                                                       //
    // ------------------------------------------------------------------ //

    public void onVerify   (ActionListener l) { btnVerify.addActionListener(l); }
    public void onUndo     (ActionListener l) { btnUndo  .addActionListener(l); }
    public void onRedo     (ActionListener l) { btnRedo  .addActionListener(l); }
    public void onClear    (ActionListener l) { btnClear .addActionListener(l); }
    public void onHint     (ActionListener l) { btnHint  .addActionListener(l); }
    public void onSolve    (ActionListener l) { btnSolve .addActionListener(l); }
    public void onNewPuzzle(ActionListener l) { btnNew   .addActionListener(l); }
    public void onManualToggle(ActionListener l) { btnManual.addActionListener(l); }
    public void onDifficultyChange(ActionListener l) { difficultyCombo.addActionListener(l); }

    public boolean isManualMode()   { return btnManual.isSelected(); }
    public Difficulty getDifficulty() {
        return Difficulty.values()[difficultyCombo.getSelectedIndex()];
    }

    public void setUndoEnabled(boolean b) { btnUndo.setEnabled(b); }
    public void setRedoEnabled(boolean b) { btnRedo.setEnabled(b); }
    public void setHintEnabled(boolean b) { btnHint.setEnabled(b); }

    // ------------------------------------------------------------------ //
    //  Timer control                                                       //
    // ------------------------------------------------------------------ //

    public void startTimer() {
        startEpoch = System.currentTimeMillis();
        running    = true;
        if (swingTimer != null) swingTimer.stop();
        swingTimer = new Timer(500, e -> refreshTimer());
        swingTimer.start();
        refreshTimer();
    }

    public void stopTimer() {
        running = false;
        if (swingTimer != null) swingTimer.stop();
    }

    public void resetTimer() {
        stopTimer();
        timerLabel.setText("00:00");
    }

    private void refreshTimer() {
        if (!running) return;
        long elapsed = (System.currentTimeMillis() - startEpoch) / 1000;
        timerLabel.setText("%02d:%02d".formatted(elapsed / 60, elapsed % 60));
    }

    public long elapsedSeconds() {
        if (!running) return 0;
        return (System.currentTimeMillis() - startEpoch) / 1000;
    }

    // ------------------------------------------------------------------ //
    //  Status line                                                         //
    // ------------------------------------------------------------------ //

    public void setNextNumber(int n) {
        nextLabel.setText(n > 0 ? "Next: " + n : " ");
    }

    public void clearNextNumber() { nextLabel.setText(" "); }

    // ------------------------------------------------------------------ //
    //  Helpers                                                             //
    // ------------------------------------------------------------------ //

    private JButton makeButton(String label) {
        JButton b = new JButton(label);
        b.setFont(Theme.UI_FONT);
        b.setFocusable(false);
        b.setBackground(Theme.BUTTON_BG);
        b.setForeground(Theme.BUTTON_FG);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                b.setBackground(Theme.BUTTON_HOVER);
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                b.setBackground(Theme.BUTTON_BG);
            }
        });
        return b;
    }

    private void styleToggle(JToggleButton b) {
        b.setBackground(Theme.CELL_BG);
        b.setForeground(Theme.NUMBER_COLOR);
        b.setBorderPainted(true);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addChangeListener(e -> {
            if (b.isSelected()) {
                b.setBackground(Theme.ACCENT);
                b.setForeground(Color.WHITE);
            } else {
                b.setBackground(Theme.CELL_BG);
                b.setForeground(Theme.NUMBER_COLOR);
            }
        });
    }
}
