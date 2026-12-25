package dev.peanuts.app;

import android.app.Activity;

/** What Skewer's screens need of MainActivity, whose page changes are closed to other packages. */
public final class SkewerPort {
    public static int accent(android.content.Context c) { return c.getColor(R.color.pn_accent); }

    private SkewerPort() {}

    public static void settings(Activity a) { if (a instanceof MainActivity) ((MainActivity) a).page(true); }
    @SuppressWarnings("deprecation") public static void back(Activity a) { a.onBackPressed(); }
    public static boolean inSettings(Activity a) { return a instanceof MainActivity && ((MainActivity) a).inSettings(); }
}
