package numbertrail;

import numbertrail.ui.GameFrame;
import numbertrail.ui.Theme;

import javax.swing.*;
import java.awt.*;

/**
 * Application entry point.
 *
 * <p>Usage:
 * <pre>
 *   javac -d out -sourcepath src src/numbertrail/Main.java
 *   java  -cp out numbertrail.Main
 * </pre>
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        // Enable high-DPI rendering on Windows / macOS where supported
        System.setProperty("sun.java2d.uiScale", "1.0");

        // Apply a clean look-and-feel before any UI is constructed
        applyLookAndFeel();

        SwingUtilities.invokeLater(GameFrame::new);
    }

    private static void applyLookAndFeel() {
        try {
            // Prefer the system LAF on macOS / Linux; FlatLaf is not used
            // (no external libraries).  On Windows this gives us the native
            // decorations while we do all custom painting inside GridPanel.
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

            // Override default button font globally so our HUD matches Theme
            UIManager.put("Button.font",   Theme.UI_FONT);
            UIManager.put("Label.font",    Theme.UI_FONT);
            UIManager.put("ComboBox.font", Theme.UI_FONT);
        } catch (Exception e) {
            // Fall back to Metal silently
        }
    }
}
