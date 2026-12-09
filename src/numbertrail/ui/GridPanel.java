package numbertrail.ui;

import numbertrail.model.Adjacency;
import numbertrail.model.PuzzleModel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Custom-painted grid panel for Number Trail Tiles.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Render cells (clue vs. player, trail tint, hover, error, hint)</li>
 *   <li>Draw the trail path with a gradient line and trail-head pulse ring</li>
 *   <li>Show valid next-step dots</li>
 *   <li>Handle mouse clicks and keyboard input</li>
 *   <li>Run shake, pulse, and success-wave animations via javax.swing.Timer</li>
 * </ul>
 *
 * <p>All model mutations are routed through the callbacks injected at
 * construction time so the panel has no direct dependency on GameFrame.
 */
public final class GridPanel extends JPanel {

    // ------------------------------------------------------------------ //
    //  Injected state                                                      //
    // ------------------------------------------------------------------ //

    /** Live supplier of the current model (may change when a new puzzle loads). */
    private final Supplier<PuzzleModel> modelSupplier;

    /**
     * Called when the player clicks a cell.
     * Parameters: (row, col) – 0-based.
     */
    private final BiConsumer<Integer, Integer> onCellClick;

    // ------------------------------------------------------------------ //
    //  UI state                                                            //
    // ------------------------------------------------------------------ //

    private int hoverRow = -1, hoverCol = -1;
    private int selectedRow = -1, selectedCol = -1; // manual mode selection
    private boolean manualMode = false;

    /** Cells with error outlines after Verify. */
    private final Set<Long> errorCells  = new HashSet<>();
    /** Cells highlighted by Hint. */
    private final Set<Long> hintCells   = new HashSet<>();
    /** Cells in the success wave (step index). */
    private int waveStep = -1;

    // ------------------------------------------------------------------ //
    //  Animation state                                                     //
    // ------------------------------------------------------------------ //

    private Timer  pulseTimer;
    private float  pulsePhase = 0f;          // 0..1 for sine

    private Timer  shakeTimer;
    private int    shakeStep  = 0;
    private int    shakeRow   = -1, shakeCol = -1;

    private Timer  waveTimer;
    private boolean successOverlay = false;

    // ------------------------------------------------------------------ //
    //  Constructor                                                         //
    // ------------------------------------------------------------------ //

    public GridPanel(Supplier<PuzzleModel> modelSupplier,
                     BiConsumer<Integer, Integer> onCellClick) {
        this.modelSupplier = modelSupplier;
        this.onCellClick   = onCellClick;

        setFocusable(true);
        setOpaque(false);

        // Mouse motion for hover
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int[] rc = pixelToCell(e.getX(), e.getY());
                if (rc != null) { hoverRow = rc[0]; hoverCol = rc[1]; }
                else            { hoverRow = -1; hoverCol = -1; }
                repaint();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e)  { hoverRow = -1; hoverCol = -1; repaint(); }
            @Override public void mouseClicked(MouseEvent e) { handleClick(e); }
        });

        // Pulse timer for trail head ring
        pulseTimer = new Timer(16, ev -> {
            pulsePhase = (pulsePhase + 0.013f) % 1f;
            repaint();
        });
        pulseTimer.start();
    }

    // ------------------------------------------------------------------ //
    //  Preferred size                                                      //
    // ------------------------------------------------------------------ //

    @Override
    public Dimension getPreferredSize() {
        PuzzleModel m = modelSupplier.get();
        int n = m != null ? m.size() : 5;
        int side = n * (Theme.CELL_SIZE + Theme.CELL_GAP) - Theme.CELL_GAP + 2 * Theme.GRID_PADDING;
        return new Dimension(side, side);
    }

    // ------------------------------------------------------------------ //
    //  External setters called by GameFrame                                //
    // ------------------------------------------------------------------ //

    public void setManualMode(boolean manual) {
        this.manualMode = manual;
        if (!manual) { selectedRow = -1; selectedCol = -1; }
        repaint();
    }

    public boolean isManualMode() { return manualMode; }

    public void setErrorCells(java.util.Collection<long[]> cells) {
        errorCells.clear();
        for (long[] rc : cells) errorCells.add(key((int)rc[0], (int)rc[1]));
        repaint();
    }

    public void setErrorProblems(List<numbertrail.model.Problem> problems) {
        errorCells.clear();
        for (numbertrail.model.Problem p : problems) errorCells.add(key(p.row, p.col));
        repaint();
    }

    public void clearErrors() { errorCells.clear(); repaint(); }

    public void showHint(int row, int col) {
        hintCells.clear();
        hintCells.add(key(row, col));
        repaint();
        // auto-clear after 1.5 s
        Timer t = new Timer(1500, e -> { hintCells.clear(); repaint(); });
        t.setRepeats(false);
        t.start();
    }

    public void clearHints() { hintCells.clear(); repaint(); }

    public int  getSelectedRow() { return selectedRow; }
    public int  getSelectedCol() { return selectedCol; }

    /** Trigger a brief shake animation on cell (r,c). */
    public void shakeCell(int r, int c) {
        if (shakeTimer != null && shakeTimer.isRunning()) shakeTimer.stop();
        shakeRow = r; shakeCol = c; shakeStep = 0;
        shakeTimer = new Timer(Theme.SHAKE_PERIOD, ev -> {
            shakeStep++;
            if (shakeStep >= Theme.SHAKE_STEPS) {
                ((Timer)ev.getSource()).stop();
                shakeRow = -1; shakeCol = -1;
            }
            repaint();
        });
        shakeTimer.start();
    }

    /**
     * Runs the success wave animation then shows the overlay.
     * The overlay auto-clears after {@link Theme#WAVE_LINGER} ms.
     */
    public void runSuccessAnimation(Runnable onDone) {
        waveStep = 0;
        successOverlay = false;
        PuzzleModel m = modelSupplier.get();
        int N = m != null ? m.maxValue() : 25;

        waveTimer = new Timer(Theme.WAVE_DELAY, null);
        waveTimer.addActionListener(ev -> {
            waveStep++;
            repaint();
            if (waveStep >= N) {
                ((Timer)ev.getSource()).stop();
                successOverlay = true;
                repaint();
                Timer linger = new Timer(Theme.WAVE_LINGER, e2 -> {
                    successOverlay = false;
                    waveStep = -1;
                    repaint();
                    if (onDone != null) onDone.run();
                });
                linger.setRepeats(false);
                linger.start();
            }
        });
        waveTimer.start();
    }

    public void stopAnimations() {
        if (waveTimer  != null) waveTimer.stop();
        successOverlay = false;
        waveStep       = -1;
        repaint();
    }

    // ------------------------------------------------------------------ //
    //  Painting                                                            //
    // ------------------------------------------------------------------ //

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        PuzzleModel m = modelSupplier.get();
        if (m == null) { g2.dispose(); return; }

        int n = m.size();

        // Background
        g2.setColor(Theme.GRID_BG);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);

        // Trail path line (drawn before cells so it goes under numbers)
        drawTrailPath(g2, m);

        // Cells
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                drawCell(g2, m, r, c);

        // Valid-next-step dots
        drawNextStepDots(g2, m);

        // Success overlay
        if (successOverlay) drawSuccessOverlay(g2, m);

        g2.dispose();
    }

    // ------------------------------------------------------------------ //

    private void drawCell(Graphics2D g2, PuzzleModel m, int r, int c) {
        int x = cellX(c), y = cellY(r);

        // Shake offset
        int sx = 0;
        if (r == shakeRow && c == shakeCol) {
            sx = (int)(4 * Math.sin(shakeStep * Math.PI / 2.0));
        }

        int arc = Theme.CELL_ARC;
        RoundRectangle2D rect = new RoundRectangle2D.Float(x + sx, y, Theme.CELL_SIZE, Theme.CELL_SIZE, arc, arc);

        // Fill
        Color fill = m.isFixed(r, c) ? Theme.CLUE_BG : Theme.CELL_BG;

        // Trail tint
        if (waveStep >= 0) {
            int trailIdx = m.trailIndexOf(r, c);
            if (trailIdx >= 0 && trailIdx < waveStep) {
                fill = blend(fill, new Color(0x3B82D4), 0.35f);
            }
        } else if (m.isOnTrail(r, c)) {
            fill = blend(fill, Theme.TRAIL_TINT, 0.6f);
        }

        // Hover
        if (r == hoverRow && c == hoverCol && !successOverlay)
            fill = blend(fill, Theme.HOVER_TINT, 0.5f);

        // Hint
        if (hintCells.contains(key(r, c)))
            fill = blend(fill, Theme.HINT_HIGHLIGHT, 0.45f);

        // Manual selection
        if (r == selectedRow && c == selectedCol)
            fill = blend(fill, Theme.ACCENT, 0.25f);

        g2.setColor(fill);
        g2.fill(rect);

        // Border
        Color border = m.isFixed(r, c) ? Theme.CLUE_BORDER : Theme.CELL_BORDER;
        if (errorCells.contains(key(r, c))) {
            border = Theme.ERROR_OUTLINE;
            g2.setStroke(new BasicStroke(2.5f));
        } else {
            g2.setStroke(new BasicStroke(1.5f));
        }
        g2.setColor(border);
        g2.draw(rect);

        // Number text
        int val = m.get(r, c);
        if (val > 0) {
            Font font  = m.isFixed(r, c) ? Theme.CLUE_FONT : Theme.NUM_FONT;
            Color textColor = m.isFixed(r, c) ? Theme.CLUE_NUMBER : Theme.PLAYER_NUMBER;
            g2.setFont(font);
            g2.setColor(textColor);
            String s   = String.valueOf(val);
            FontMetrics fm = g2.getFontMetrics();
            int tx = x + sx + (Theme.CELL_SIZE - fm.stringWidth(s)) / 2;
            int ty = y + (Theme.CELL_SIZE - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(s, tx, ty);
        }

        // Trail head pulse ring
        List<int[]> trail = m.trail();
        if (!trail.isEmpty()) {
            int[] head = trail.get(trail.size() - 1);
            if (head[0] == r && head[1] == c) {
                float t = (float)(0.5 + 0.5 * Math.sin(pulsePhase * 2 * Math.PI));
                int alpha  = (int)(80 + 100 * t);
                int expand = (int)(3 + 5 * t);
                g2.setColor(new Color(
                        Theme.TRAIL_HEAD.getRed(),
                        Theme.TRAIL_HEAD.getGreen(),
                        Theme.TRAIL_HEAD.getBlue(), alpha));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(x + sx - expand, y - expand,
                        Theme.CELL_SIZE + 2 * expand, Theme.CELL_SIZE + 2 * expand,
                        arc + expand, arc + expand);
            }
        }
    }

    // ------------------------------------------------------------------ //

    private void drawTrailPath(Graphics2D g2, PuzzleModel m) {
        List<int[]> trail = m.trail();
        if (trail.size() < 2) return;

        int total = trail.size() - 1;
        for (int i = 0; i < total; i++) {
            float t = (float) i / total;
            Color c = interpolateColor(Theme.TRAIL_LINE_START, Theme.TRAIL_LINE_END, t);
            // semi-transparent
            c = new Color(c.getRed(), c.getGreen(), c.getBlue(), 160);

            int[] a = trail.get(i), b = trail.get(i + 1);
            int x1 = cellX(a[1]) + Theme.CELL_SIZE / 2;
            int y1 = cellY(a[0]) + Theme.CELL_SIZE / 2;
            int x2 = cellX(b[1]) + Theme.CELL_SIZE / 2;
            int y2 = cellY(b[0]) + Theme.CELL_SIZE / 2;

            g2.setColor(c);
            g2.setStroke(new BasicStroke(Theme.TRAIL_STROKE,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x1, y1, x2, y2);
        }
    }

    // ------------------------------------------------------------------ //

    private void drawNextStepDots(Graphics2D g2, PuzzleModel m) {
        if (manualMode || successOverlay) return;
        List<int[]> trail = m.trail();
        if (trail.isEmpty()) return;

        int[] head = trail.get(trail.size() - 1);
        int hr = head[0], hc = head[1];
        int n  = m.size();
        Adjacency adj = m.adjacency();

        for (int dr = -1; dr <= 1; dr++)
            for (int dc = -1; dc <= 1; dc++) {
                if (!adj.isValid(dr, dc)) continue;
                int nr = hr + dr, nc = hc + dc;
                if (nr < 0 || nr >= n || nc < 0 || nc >= n) continue;
                if (m.isOnTrail(nr, nc)) continue;

                int cx = cellX(nc) + Theme.CELL_SIZE / 2;
                int cy = cellY(nr) + Theme.CELL_SIZE / 2;
                g2.setColor(new Color(Theme.NEXT_DOT.getRed(),
                        Theme.NEXT_DOT.getGreen(), Theme.NEXT_DOT.getBlue(), 140));
                g2.fillOval(cx - 5, cy - 5, 10, 10);
            }
    }

    // ------------------------------------------------------------------ //

    private void drawSuccessOverlay(Graphics2D g2, PuzzleModel m) {
        g2.setColor(Theme.SUCCESS_BG);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);

        g2.setColor(Theme.SUCCESS_TEXT);
        g2.setFont(Theme.TITLE_FONT);
        String msg = "Trail Complete!";
        FontMetrics fm = g2.getFontMetrics();
        int tx = (getWidth()  - fm.stringWidth(msg)) / 2;
        int ty = getHeight() / 2 - 10;
        g2.drawString(msg, tx, ty);

        // Draw 3 stars
        drawStars(g2, 3, getWidth() / 2, ty + 50);
    }

    private void drawStars(Graphics2D g2, int count, int cx, int cy) {
        int starSize = 28;
        int spacing  = starSize + 8;
        int startX   = cx - (count * spacing) / 2 + spacing / 2;
        g2.setColor(Theme.STAR_COLOR);
        for (int i = 0; i < count; i++) {
            drawStar(g2, startX + i * spacing, cy, starSize / 2);
        }
    }

    private void drawStar(Graphics2D g2, int cx, int cy, int r) {
        int points = 5;
        int[] xp = new int[points * 2], yp = new int[points * 2];
        for (int i = 0; i < points * 2; i++) {
            double angle = Math.PI / points * i - Math.PI / 2;
            int radius   = (i % 2 == 0) ? r : r / 2;
            xp[i] = cx + (int)(radius * Math.cos(angle));
            yp[i] = cy + (int)(radius * Math.sin(angle));
        }
        g2.fillPolygon(xp, yp, points * 2);
    }

    // ------------------------------------------------------------------ //
    //  Mouse handling                                                      //
    // ------------------------------------------------------------------ //

    private void handleClick(MouseEvent e) {
        if (successOverlay) return;
        int[] rc = pixelToCell(e.getX(), e.getY());
        if (rc == null) return;
        int r = rc[0], c = rc[1];

        if (manualMode) {
            selectedRow = r;
            selectedCol = c;
            repaint();
            requestFocusInWindow();
        } else {
            onCellClick.accept(r, c);
        }
    }

    // ------------------------------------------------------------------ //
    //  Coordinate helpers                                                  //
    // ------------------------------------------------------------------ //

    private int cellX(int col) {
        return Theme.GRID_PADDING + col * (Theme.CELL_SIZE + Theme.CELL_GAP);
    }

    private int cellY(int row) {
        return Theme.GRID_PADDING + row * (Theme.CELL_SIZE + Theme.CELL_GAP);
    }

    /**
     * Converts pixel coordinates to (row, col), or null if outside the grid.
     */
    private int[] pixelToCell(int px, int py) {
        PuzzleModel m = modelSupplier.get();
        if (m == null) return null;
        int n    = m.size();
        int step = Theme.CELL_SIZE + Theme.CELL_GAP;
        int ox   = px - Theme.GRID_PADDING;
        int oy   = py - Theme.GRID_PADDING;
        if (ox < 0 || oy < 0) return null;
        int col = ox / step, row = oy / step;
        if (col >= n || row >= n) return null;
        // Check pixel is inside the cell, not the gap
        if (ox % step >= Theme.CELL_SIZE) return null;
        if (oy % step >= Theme.CELL_SIZE) return null;
        return new int[]{row, col};
    }

    // ------------------------------------------------------------------ //
    //  Color utilities                                                     //
    // ------------------------------------------------------------------ //

    private static Color blend(Color base, Color overlay, float alpha) {
        int r = (int)(base.getRed()   * (1 - alpha) + overlay.getRed()   * alpha);
        int g = (int)(base.getGreen() * (1 - alpha) + overlay.getGreen() * alpha);
        int b = (int)(base.getBlue()  * (1 - alpha) + overlay.getBlue()  * alpha);
        return new Color(clamp(r), clamp(g), clamp(b));
    }

    private static Color interpolateColor(Color a, Color b, float t) {
        return new Color(
                (int)(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    private static long key(int r, int c) { return ((long) r << 16) | c; }
}
