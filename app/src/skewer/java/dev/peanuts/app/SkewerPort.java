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
    /** Where each game's mods are, by title ID; null where the game is on a card that is out (SkewerSwitches) */
    public static java.util.Map<String, java.io.File> mods(android.content.Context c) {
        java.util.Map<String, java.io.File> out = new java.util.TreeMap<>();
        for (Game g : Game.load(c)) {
            if (!dev.peanuts.PeanutsPrefs.validTitleId(g.titleId)) continue;
            String id = g.titleId.toUpperCase(java.util.Locale.ROOT);
            java.io.File home = dev.peanuts.build.NspDirect.gameHome(new java.io.File(g.gameDir)), mods = home == null ? null : dev.peanuts.mods.ModRuntime.modsRoot(home);
            if (mods != null && mods.isDirectory()) out.put(id, mods); else if (home == null || !home.isDirectory()) out.putIfAbsent(id, null);
        }
        for (String root : dev.peanuts.PeanutsPrefs.buildDirs(c)) {   // a game that is not built yet has its mods there
            java.io.File[] l = new java.io.File(root).listFiles(java.io.File::isDirectory);
            if (l != null) for (java.io.File d : l) {
                java.io.File mods = dev.peanuts.mods.ModRuntime.modsRoot(d);
                if (dev.peanuts.PeanutsPrefs.validTitleId(d.getName()) && mods.isDirectory()) out.putIfAbsent(d.getName().toUpperCase(java.util.Locale.ROOT), mods);
            }
        }
        return out;
    }
    /** The button map of every game */
    public static void mapping(Activity a, Runnable done) { ControllersBridge.editPadMap(a, done); }
    public static String mappingLabel(Activity a) { return ControllersBridge.ownPadMap(a) ? "Your own" : "Default"; }

    /** The builds Peanuts' Storage lists of games that are in no list any more, to delete with its own guards (Free up space) */
    public static final class OldBuilds {
        public final int count; public final long bytes; public final String names;
        public final java.util.List<String> problems = new java.util.ArrayList<>();
        private final Activity a; private final StorageScan.Roots roots; private final java.util.List<StorageScan.Item> items;
        OldBuilds(Activity a, StorageScan.Roots r, java.util.List<StorageScan.Item> l) {
            this.a = a; roots = r; items = l; count = l.size(); bytes = StorageScan.total(l);
            java.util.List<String> n = new java.util.ArrayList<>();
            for (StorageScan.Item i : l) n.add(i.label);
            names = String.join(", ", n);
        }
        /** Off the UI thread: the bytes that are free again */
        public long delete() {
            String why = StorageUi.busy(a, Game.load(a));   // something may have started while the page showed
            if (why != null) { problems.add(why); return 0; }
            StorageScan.Result r = StorageScan.delete(roots, items);
            problems.addAll(r.problems);
            return r.freed;
        }
    }
    /** to: null when there are none, or nothing may be looked at now */
    public static void oldBuilds(Activity a, java.util.function.Consumer<OldBuilds> to) {
        new Thread(() -> {
            OldBuilds o = null;
            try {
                java.util.List<Game> games = Game.load(a);
                if (StorageUi.busy(a, games) == null) {
                    StorageScan.Roots r = StorageUi.roots(a.getApplicationContext(), games);
                    java.util.List<StorageScan.Item> l = new java.util.ArrayList<>();
                    for (StorageScan.Item i : StorageScan.scan(r, StorageUi.listed(games), BuildConfig.NX_DMSH_VK_CHAIN, Updater.pending())) if (i.kind == StorageScan.Kind.UNUSED_PACKS) l.add(i);
                    if (!l.isEmpty()) o = new OldBuilds(a, r, l);
                }
            } catch (RuntimeException e) { android.util.Log.w("skewer", "old builds: " + e); }
            OldBuilds got = o;
            a.runOnUiThread(() -> to.accept(got));
        }, "skewer-old-builds").start();
    }

    /** Remove from list, asked first; from the game's own page back in the library, as Peanuts' button there does */
    public static void remove(Activity a, Object g) {
        if (!(a instanceof MainActivity) || !(g instanceof Game)) return;
        if ("game".equals(app.hearth.skewer.ui.Model.INSTANCE.getPage())) home(a);
        ((MainActivity) a).confirmRemove((Game) g);
    }
    /** The newest log, sent as Peanuts sends one (the self-test's own screen has nothing for it) */
    public static void shareNewest(Activity a) {
        java.io.File log = LogProvider.newest(a, null);
        if (log == null) return;
        android.net.Uri uri = LogProvider.uri(log);
        android.content.Intent send = new android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_STREAM, uri)
                .putExtra(android.content.Intent.EXTRA_SUBJECT, "Skewer log " + log.getName()).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(android.content.ClipData.newRawUri(log.getName(), uri));
        app.hearth.skewer.ui.SkewerShare.open(a, send, log.getName(), "Log \u00B7 " + app.hearth.skewer.ui.SkewerShare.size(a, log), "Share " + log.getName(), null);
    }
    public static void home(Activity a) { if (a instanceof MainActivity) ((MainActivity) a).page(false); }
    /** A game that stopped, from its beginning */
    public static void restart(Activity a) { ModsPanel.restart(a); }
    public static boolean inSettings(Activity a) { return a instanceof MainActivity && ((MainActivity) a).inSettings(); }
}
