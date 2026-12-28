package app.hearth.skewer;

/** A game's Extra environment as the player sees it: the line the app writes itself at every start (dev.peanuts.build.GameEnv) is kept, but not shown. */
public final class OwnLines {
    private OwnLines() {}

    private static boolean own(String line) { return line.trim().startsWith("PN_BUILD_ID="); }
    private static String lines(String text, boolean own) {
        StringBuilder out = new StringBuilder();
        for (String l : (text == null ? "" : text).split("\n")) if (own(l) == own && !(own && l.trim().isEmpty())) out.append(out.length() == 0 ? "" : "\n").append(l);
        return out.toString().trim();
    }

    public static String shown(String text) { return lines(text, false); }
    public static String hidden(String text) { return lines(text, true); }
    /** What is saved: the player's lines, then the app's; a line of that name the player typed gives way */
    public static String with(String typed, String hidden) {
        String mine = shown(typed);
        return hidden.isEmpty() ? typed.trim() : mine.isEmpty() ? hidden : mine + "\n" + hidden;
    }
}
