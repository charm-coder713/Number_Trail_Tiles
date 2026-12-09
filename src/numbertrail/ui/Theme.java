package numbertrail.ui;

import java.awt.Color;
import java.awt.Font;

/**
 * Central repository of visual constants used across the UI.
 * Changing values here updates the entire application theme.
 */
public final class Theme {

    private Theme() {}

    // ------------------------------------------------------------------ //
    //  Colors                                                              //
    // ------------------------------------------------------------------ //

    /** Main window background */
    public static final Color BG               = new Color(0xF4F6FB);
    /** Grid panel background */
    public static final Color GRID_BG          = new Color(0xEBEEF5);
    /** Default cell fill */
    public static final Color CELL_BG          = new Color(0xFFFFFF);
    /** Cell border */
    public static final Color CELL_BORDER      = new Color(0xCDD2E0);
    /** Fixed clue cell background */
    public static final Color CLUE_BG          = new Color(0xD6DFF7);
    /** Fixed clue cell border */
    public static final Color CLUE_BORDER      = new Color(0x8898CC);
    /** Trail cell tint */
    public static final Color TRAIL_TINT       = new Color(0xC2, 0xD7, 0xFF, 120);
    /** Trail head highlight ring */
    public static final Color TRAIL_HEAD       = new Color(0x3B, 0x82, 0xD4);
    /** Trail path line */
    public static final Color TRAIL_LINE_START = new Color(0x3B, 0x82, 0xD4, 200);
    public static final Color TRAIL_LINE_END   = new Color(0x7C, 0x5C, 0xD8, 200);
    /** Hover cell tint */
    public static final Color HOVER_TINT       = new Color(0xE8, 0xF0, 0xFE, 160);
    /** Valid next-step dot */
    public static final Color NEXT_DOT         = new Color(0x3B, 0x82, 0xD4, 160);
    /** Error cell outline */
    public static final Color ERROR_OUTLINE    = new Color(0xE5, 0x3E, 0x3E);
    /** Hint cell highlight */
    public static final Color HINT_HIGHLIGHT   = new Color(0xFB, 0xBF, 0x24);
    /** Success overlay */
    public static final Color SUCCESS_BG       = new Color(0x1a, 0x1a, 0x2e, 200);
    public static final Color SUCCESS_TEXT     = new Color(0xFFFFFF);
    /** Star color */
    public static final Color STAR_COLOR       = new Color(0xFBBF24);
    /** Text – numbers */
    public static final Color NUMBER_COLOR     = new Color(0x1F2328);
    /** Text – clue numbers */
    public static final Color CLUE_NUMBER      = new Color(0x1A237E);
    /** Text – player numbers */
    public static final Color PLAYER_NUMBER    = new Color(0x3B5998);
    /** Muted text */
    public static final Color MUTED            = new Color(0x57606A);
    /** Accent blue */
    public static final Color ACCENT           = new Color(0x3B82D4);
    /** Side panel background */
    public static final Color SIDE_BG          = new Color(0xFFFFFF);
    /** Error text */
    public static final Color ERROR_TEXT       = new Color(0xE53E3E);
    /** Button default */
    public static final Color BUTTON_BG        = new Color(0x3B82D4);
    public static final Color BUTTON_FG        = Color.WHITE;
    public static final Color BUTTON_HOVER     = new Color(0x2563B0);

    // ------------------------------------------------------------------ //
    //  Fonts                                                               //
    // ------------------------------------------------------------------ //

    public static final String FONT_NAME  = "Segoe UI";
    public static final Font   NUM_FONT   = new Font(FONT_NAME, Font.BOLD, 18);
    public static final Font   CLUE_FONT  = new Font(FONT_NAME, Font.BOLD, 20);
    public static final Font   SMALL_FONT = new Font(FONT_NAME, Font.PLAIN, 12);
    public static final Font   UI_FONT    = new Font(FONT_NAME, Font.PLAIN, 13);
    public static final Font   TITLE_FONT = new Font(FONT_NAME, Font.BOLD, 28);

    // ------------------------------------------------------------------ //
    //  Sizes                                                               //
    // ------------------------------------------------------------------ //

    public static final int CELL_SIZE     = 72;   // px per cell
    public static final int CELL_GAP      = 4;    // gap between cells
    public static final int CELL_ARC      = 12;   // rounded corner arc
    public static final int GRID_PADDING  = 16;   // padding around the grid
    public static final int TRAIL_STROKE  = 6;    // trail line width (px)
    public static final int HEAD_RING     = 8;    // extra radius for head ring

    // ------------------------------------------------------------------ //
    //  Timings (ms)                                                        //
    // ------------------------------------------------------------------ //

    public static final int PULSE_PERIOD  = 1200;  // head ring pulse cycle
    public static final int SHAKE_PERIOD  = 30;    // shake frame duration
    public static final int SHAKE_STEPS   = 6;     // number of shake frames
    public static final int WAVE_DELAY    = 40;    // ms between wave steps
    public static final int WAVE_LINGER   = 1800;  // overlay display time
}
