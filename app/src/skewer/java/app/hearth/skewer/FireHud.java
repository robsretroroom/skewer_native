package app.hearth.skewer;

/**
 * The colours of the frame rate overlay (dev.peanuts.overlay), from the Firelight kit's dark palette (FirePalette.kt). The overlay is drawn with Android's
 * own canvas in the game's process, without Compose, so it cannot read FirePal itself. engine/peanuts/peanuts_graph.c has SUB and EMBER for the moving bars.
 */
public final class FireHud {
    private FireHud() {}

    /** FirePal.solid and line: over a game the panel is never see-through */
    public static final int SOLID = 0xFF1F120C, LINE = 0x24FFC496;
    public static final int TEXT = 0xFFFFF3E6, SUB = 0xFFE8C9AE, ON_ACCENT = 0xFF2A1208;
    /** A lit ember (all is well; as a text colour: a little slow or warm) and an unlit coal */
    public static final int EMBER = 0xFFFF8A3D, COAL = 0xFF5A4A42;
    /** Clearly slow or too hot: the value is dark on a filled ember. One step beside EMBER, so the drawing can tell the two apart */
    public static final int HOT = 0xFFFF8A3C;

    /** The colour of a value at level 0 (fine), 1 (a little off) or 2 (clearly off) */
    public static int level(int level) { return level >= 2 ? HOT : level == 1 ? EMBER : TEXT; }
}
