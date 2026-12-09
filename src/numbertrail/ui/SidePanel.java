package numbertrail.ui;

import numbertrail.model.Problem;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Side panel that shows Verify results (error messages) and a hint counter.
 */
public final class SidePanel extends JPanel {

    private final JLabel       statusLabel;
    private final JPanel       errorPanel;
    private final JLabel       hintLabel;

    public SidePanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.SIDE_BG);
        setBorder(new EmptyBorder(16, 12, 16, 12));
        setPreferredSize(new Dimension(230, 0));

        // Status / instructions
        statusLabel = new JLabel("<html><b>Click the cell holding 1<br>to start your trail.</b></html>");
        statusLabel.setFont(Theme.UI_FONT);
        statusLabel.setForeground(Theme.MUTED);
        statusLabel.setVerticalAlignment(SwingConstants.TOP);

        // Error list
        errorPanel = new JPanel();
        errorPanel.setLayout(new BoxLayout(errorPanel, BoxLayout.Y_AXIS));
        errorPanel.setBackground(Theme.SIDE_BG);
        errorPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Theme.CELL_BORDER, 1, true),
                "Verify Results",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                Theme.SMALL_FONT, Theme.MUTED));

        JScrollPane scroll = new JScrollPane(errorPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setBackground(Theme.SIDE_BG);
        scroll.getViewport().setBackground(Theme.SIDE_BG);

        // Hint counter
        hintLabel = new JLabel("Hints remaining: 3");
        hintLabel.setFont(Theme.SMALL_FONT);
        hintLabel.setForeground(Theme.MUTED);

        // Layout
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(statusLabel, BorderLayout.NORTH);
        top.add(hintLabel,   BorderLayout.SOUTH);

        add(top,   BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    /** Updates the "Next number: N" status line. */
    public void setStatus(String html) {
        statusLabel.setText("<html>" + html + "</html>");
    }

    /** Updates the hint remaining counter. */
    public void setHintsRemaining(int n) {
        hintLabel.setText("Hints remaining: " + n);
        hintLabel.setForeground(n > 0 ? Theme.ACCENT : Theme.ERROR_TEXT);
    }

    /**
     * Shows the list of problems returned by Verify.
     * Clears previous results first.
     */
    public void showProblems(List<Problem> problems) {
        errorPanel.removeAll();

        if (problems.isEmpty()) {
            JLabel ok = new JLabel("✓ No problems found!");
            ok.setFont(Theme.UI_FONT);
            ok.setForeground(new Color(0x22863A));
            ok.setBorder(new EmptyBorder(4, 4, 4, 4));
            errorPanel.add(ok);
        } else {
            for (Problem p : problems) {
                JLabel lbl = new JLabel("<html><b style='color:#E53E3E'>[" + typeName(p.type) + "]</b> "
                        + escapeHtml(p.message) + "</html>");
                lbl.setFont(Theme.SMALL_FONT);
                lbl.setForeground(Theme.ERROR_TEXT);
                lbl.setBorder(new EmptyBorder(3, 4, 3, 4));
                lbl.setVerticalAlignment(SwingConstants.TOP);
                errorPanel.add(lbl);
                errorPanel.add(Box.createVerticalStrut(2));
            }
        }

        errorPanel.revalidate();
        errorPanel.repaint();
    }

    /** Clears the error list panel. */
    public void clearProblems() {
        errorPanel.removeAll();
        errorPanel.revalidate();
        errorPanel.repaint();
    }

    // ------------------------------------------------------------------ //

    private static String typeName(Problem.Type t) {
        return switch (t) {
            case EMPTY_CELL            -> "Empty";
            case DUPLICATE_NUMBER      -> "Duplicate";
            case NON_ADJACENT_SUCCESSOR -> "Not adjacent";
            case FIXED_CLUE_CHANGED    -> "Clue changed";
        };
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
