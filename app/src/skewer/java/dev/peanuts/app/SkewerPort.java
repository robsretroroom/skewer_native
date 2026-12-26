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

    /** Peanuts' own answers, online */
    public static final String ANSWERS = MainActivity.WIKI_URL;
    /** A game's version and publisher, as its files say them */
    public static void control(Activity a, Object of, java.util.function.BiConsumer<String, String> to) {
        Game g = (Game) of;
        GameMeta.loadControl(new java.io.File(g.gameDir), Edition.control(a, g), m -> to.accept(m.version, m.publisher));
    }
    /** How many saves a game has to go back to (off the UI thread) */
    public static int saves(Activity a, Object g) { return SaveStore.list(SaveUi.target(a, (Game) g)).size(); }
    public static java.io.File dir(Object g) { return new java.io.File(((Game) g).gameDir); }
    /** The button map of every game */
    public static void mapping(Activity a, Runnable done) { ControllersBridge.editPadMap(a, done); }
    public static String mappingLabel(Activity a) { return ControllersBridge.ownPadMap(a) ? "Your own" : "Default"; }

    public static void home(Activity a) { if (a instanceof MainActivity) ((MainActivity) a).page(false); }
    /** A game that stopped, from its beginning */
    public static void restart(Activity a) { ModsPanel.restart(a); }
    public static boolean inSettings(Activity a) { return a instanceof MainActivity && ((MainActivity) a).inSettings(); }
}
