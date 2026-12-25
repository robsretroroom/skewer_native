package dev.peanuts.app;

import android.app.Activity;

/** What Skewer's screens need of MainActivity, whose page changes are closed to other packages. */
public final class SkewerPort {
    public static int accent(android.content.Context c) { return c.getColor(R.color.pn_accent); }

    private SkewerPort() {}

    public static void settings(Activity a) { if (a instanceof MainActivity) ((MainActivity) a).page(true); }
    @SuppressWarnings("deprecation") public static void back(Activity a) { a.onBackPressed(); }
    private static java.lang.ref.WeakReference<GameActivity> playing = new java.lang.ref.WeakReference<>(null);
    static void playing(GameActivity a) { playing = new java.lang.ref.WeakReference<>(a); }
    /** The quick menu at one of its tabs (the second screen) */
    public static void menu(String tab) { GameActivity a = playing.get(); if (a != null) InGamePanel.openAt(a, tab); }
    public static void picture(java.util.function.Consumer<Boolean> done) { GameActivity a = playing.get(); if (a != null) a.capture(done); else done.accept(false); }

    public static void home(Activity a) { if (a instanceof MainActivity) ((MainActivity) a).page(false); }
    /** A game that stopped, from its beginning */
    public static void restart(Activity a) { ModsPanel.restart(a); }
    public static boolean inSettings(Activity a) { return a instanceof MainActivity && ((MainActivity) a).inSettings(); }
}
