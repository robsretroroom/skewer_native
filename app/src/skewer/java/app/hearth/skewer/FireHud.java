package app.hearth.skewer;

/**
 * The colours of the frame rate overlay (dev.peanuts.overlay): Firelight's dark palette in the accent, set once a process by {@link SkewerMenuLook#load}. The
 * overlay is drawn with Android's own canvas in the game's process, without Compose, so it cannot read FirePal itself. The moving bars, which the host paints
 * (engine/peanuts/peanuts_graph.c), get SUB and EMBER through Bridge.graphColors.
 */
public final class FireHud {
    private FireHud() {}

    /** FirePal.solid and line: over a game the panel is never see-through, and dark with the Light look too */
    public static int SOLID = 0xFF1F120C, LINE = 0x24FFC496;
    public static int TEXT = 0xFFFFF3E6, SUB = 0xFFE8C9AE;
    /** A lit ember (all is well) and an unlit coal */
    public static int EMBER = 0xFFFF8A3D, COAL = 0xFF5A4A42;
    /** A value a little off, and one clearly off, light on a filled red: the same with every accent, so a warning always stands out (Paul's decision, for the overlay only) */
    public static final int WARN = 0xFFFFC107, HOT = 0xFFF44336, ON_HOT = 0xFFFFFFFF;

    /** The colour of a value at level 0 (fine), 1 (a little off) or 2 (clearly off) */
    public static int level(int level) { return level >= 2 ? HOT : level == 1 ? WARN : TEXT; }
}
