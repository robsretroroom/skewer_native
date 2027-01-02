package dev.peanuts.ui;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import app.hearth.skewer.SkewerLook;
import app.hearth.skewer.ui.BuildFacts;
import app.hearth.skewer.ui.GameFacts;
import app.hearth.skewer.ui.GameTile;
import app.hearth.skewer.ui.HomeQueue;
import app.hearth.skewer.ui.Model;
import app.hearth.skewer.ui.SettingsCard;
import app.hearth.skewer.ui.SkewerPages;
import app.hearth.skewer.ui.Waiting;
import dev.peanuts.PeanutsPrefs;
import dev.peanuts.build.BuildHistory;
import dev.peanuts.build.BuildPipeline;
import dev.peanuts.build.BuildQueue;
import dev.peanuts.build.BuildTime;

/**
 * Between Peanuts' classes and Skewer's screens. Peanuts goes on collecting everything in its own (hidden) pages; the hooks in Library, GamePage, BuildsPage and
 * SettingsPage hand it over here, and Skewer's screens (app.hearth.skewer.ui) draw it. Main thread only.
 */
public final class SkewerBridge {
    private SkewerBridge() {}

    // ---- The library ----

    /** Library.render: the queue behind the running build, null when none waits */
    static HomeQueue queue(Activity a, List<BuildQueue.Item> waiting) {
        if (waiting.isEmpty()) return null;
        long all = 0;
        for (BuildQueue.Item i : waiting) all += estimate(a, i);
        return new HomeQueue(waiting.size(), Math.round(all / 60_000.0), () -> BuildsPage.open(a, null));
    }

    private static long estimate(Activity a, BuildQueue.Item i) {
        return BuildSteps.estimate(a, i.titleId(), i.request == null || !i.request.needsImport() ? 0 : BuildPipeline.importBytes(i.request), i.request != null && i.request.companionPackage != null).total;
    }

    private static final java.util.Map<String, Long> MINUTES = new java.util.HashMap<>();
    /** The page of every switch, for all games or one */
    public static void advanced(Activity a, LinearLayout content, String game, Runnable back) {
        Model.INSTANCE.setRows(new app.hearth.skewer.ui.RowsFacts("page", "Advanced", "Advanced", game == null ? "" : game, new ArrayList<>(), k -> {}, back, () -> SkewerMirror.read(content, 0)));
        SkewerPages.show(a, "rows");
    }

    // ---- Pages Peanuts has only as a row or a question ----

    /** Every folder Skewer uses, by what it is for */
    public static List<app.hearth.skewer.ui.PageItem> folders(Activity a) {
        List<app.hearth.skewer.ui.PageItem> out = new ArrayList<>();
        android.view.View v = a.getWindow().getDecorView();
        for (dev.peanuts.folders.FolderKind k : dev.peanuts.folders.FolderKinds.ALL) {
            List<String> dirs = k.list(a);
            if (dirs.isEmpty()) continue;
            out.add(new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.HEAD, k.label, "", v));
            for (int i = 0; i < dirs.size(); i++) {
                String p = dirs.get(i), held = LibraryFolders.holds(k, p);
                boolean there = new java.io.File(p).isDirectory();
                app.hearth.skewer.ui.PageItem x = new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.ROW, p, !there ? "Not there now" : held == null ? "" : held, v);
                x.lit = there; x.opens = true;
                x.help = k.about + (k.firstIsDefault && dirs.size() > 1 && i == 0 ? " This one is the default." : "");
                x.act = () -> LibraryFolders.folderSheet(a, k, p);
                app.hearth.skewer.ui.PageItem gone = new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.BUTTON, k.hooks.removeLabel(), "", v);
                gone.act = () -> remove(a, k, p);
                x.acts = java.util.Collections.singletonList(gone);
                out.add(x);
            }
        }
        app.hearth.skewer.ui.PageItem add = new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.BUTTON, "Add a folder", "", v);
        add.act = () -> LibraryFolders.addSheet(a);
        out.add(add);
        return out;
    }

    /** Report how it runs: true when Skewer's page opens for it. What is sent is Peanuts' own report. */
    static boolean report(Activity a, String titleId, String name) {
        if (!app.hearth.skewer.ui.Popups.hosts(a)) return false;
        app.hearth.skewer.ui.OwnPagesKt.report(a, name, k -> new Thread(() -> {
            String text = KitReport.text(a.getApplicationContext(), titleId, name, dev.peanuts.build.KitTestReport.ANSWERS[k][1]);
            a.runOnUiThread(() -> {
                KitReport.copy(a, text);   // also to paste, as Peanuts does
                android.net.Uri u = android.net.Uri.parse(KitReport.FORM).buildUpon().appendQueryParameter("title", "Test report: " + name).appendQueryParameter("report", text).build();
                try { a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, u)); }
                catch (android.content.ActivityNotFoundException e) { Toasts.makeText(a, "No browser here. The report is copied.", android.widget.Toast.LENGTH_LONG).show(); }
            });
        }, "kit-report").start(), () -> BuildLogUi.shareLog(a, titleId, name, null, null));
        return true;
    }

    /** Off the list, after a question: Peanuts' own where it has one, else that the files stay */
    private static void remove(Activity a, dev.peanuts.folders.FolderKind k, String path) {
        Runnable off = () -> k.hooks.removing(a, path, () -> { k.save(a, dev.peanuts.folders.FolderList.remove(k.list(a), path)); LibraryFolders.changed(a); });
        if (k.hooks.removeLabel().equals("Remove")) PUi.confirmDanger(a, "Remove this folder?", "It only goes off this list. The files in it stay where they are.", "Remove", off);
        else off.run();
    }

    /** What a TV or monitor shows: Peanuts' one row that switches, as the choice it is */
    public static List<app.hearth.skewer.ui.PageItem> tv(Activity a) {
        List<app.hearth.skewer.ui.PageItem> out = new ArrayList<>();
        android.view.View v = a.getWindow().getDecorView();
        boolean play = PeanutsPrefs.tvPlay(a);
        out.add(new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.HEAD, "What a TV shows", "", v));
        for (boolean on : new boolean[] {false, true}) {
            app.hearth.skewer.ui.PageItem x = new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.ROW, on ? "Play on the TV" : "As Android does it", on ? "The game is there, this screen goes black" : "The TV shows what Android sends it", v);
            x.picked = play == on;
            x.act = () -> { PeanutsPrefs.tvPlay(a, on); LibrarySettings.refreshRows(); };
            out.add(x);
        }
        out.add(new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.HEAD, "The companion", "", v));
        app.hearth.skewer.ui.PageItem c = new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.ROW, "Companion on a TV", "While you play on this device", v);
        c.on = PeanutsPrefs.tvCompanion(a); c.enabled = !play;
        c.act = () -> { PeanutsPrefs.tvCompanion(a, !PeanutsPrefs.tvCompanion(a)); LibrarySettings.refreshRows(); };
        out.add(c);
        out.add(new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.TEXT, dev.peanuts.screens.Screens.tvConnected(a) ? "TV connected" : "No TV connected", "", v));
        return out;
    }

    /** About how long a game's build takes here, 0 when nobody can say; asked once a run */
    static long minutes(Activity a, String id) {
        Long m = MINUTES.get(id);
        if (m == null) {
            long ms = 0;
            try { ms = BuildSteps.estimate(a, id, 0, false).total; } catch (RuntimeException e) { android.util.Log.w("skewer", "minutes: " + e); }
            MINUTES.put(id, m = Math.round(ms / 60_000.0));
        }
        return m;
    }

    /** A game's version and publisher from its files, the size of its build and how many mods are on; read on another thread */
    static void details(Activity a, Object g, String id, java.io.File pack, String version, Consumer<app.hearth.skewer.ui.GameDetails> to) {
        new Thread(() -> {
            long size = 0;
            int mods = 0, saves = 0;
            try {
                size = pack == null ? 0 : bytes(pack, 0);
                if (g != null && pack != null) for (dev.peanuts.mods.ModStore.Mod m : dev.peanuts.mods.ModRuntime.mods(dev.peanuts.mods.ModRuntime.home(a, id, dev.peanuts.app.SkewerPort.dir(g), pack.getParentFile()), id)) if (m.enabled) mods++;
                if (g != null) saves = dev.peanuts.app.SkewerPort.saves(a, g);
            } catch (RuntimeException e) { android.util.Log.w("skewer", "details: " + e); }
            String s = size <= 0 ? null : android.text.format.Formatter.formatShortFileSize(a, size);
            int n = mods, k = saves;
            String v = version == null || version.isEmpty() || version.startsWith("v") ? null : version;
            a.runOnUiThread(() -> {
                to.accept(new app.hearth.skewer.ui.GameDetails(v, null, s, n, k));
                if (g != null) dev.peanuts.app.SkewerPort.control(a, g, (ver, by) -> to.accept(new app.hearth.skewer.ui.GameDetails(ver == null || ver.isEmpty() ? v : ver, by == null || by.isEmpty() ? null : by, s, n, k)));
            });
        }, "skewer-details").start();
    }

    private static long bytes(java.io.File f, int deep) {
        if (f.isFile()) return f.length();
        long n = 0;
        java.io.File[] l = deep > 12 ? null : f.listFiles();
        if (l != null) for (java.io.File x : l) n += bytes(x, deep + 1);
        return n;
    }

    /** MainActivity.buildHome: the library, or the first start's setup */
    public static void home(Activity a) { idle = null; if (SetupPage.needed(a)) setup(a); else SkewerPages.show(a, "home"); }

    /** "about 4 hours" for every game that can be built, null when nobody can say */
    private static String time(Activity a) {
        long min = 0;
        for (LibraryScanner.Title t : Library.titlesNow()) if (t.status == LibraryScanner.Status.BUILD) min += minutes(a, t.titleId);
        return min <= 0 ? null : min < 90 ? "about " + min + " minutes" : "about " + Math.round(min / 60.0) + " hours";
    }

    // ---- Skewer's own update (app.hearth.skewer.ui.SkewerUpdate) ----

    /** A version as the screens say it */
    public static String offered(String v) { return UpdatePage.offered(v); }
    public static void look(Activity a) { if (UpdatePage.source != null) dev.peanuts.update.Updates.check(a, UpdatePage.source); }
    /** Without words when it fails: nobody asked */
    public static void lookQuietly(Activity a) { if (UpdatePage.source != null) dev.peanuts.update.Updates.betaChanged(a, UpdatePage.source, PeanutsPrefs.betaUpdates(a)); }

    /** What went wrong with the download or the installation, and what helps (Peanuts' own words and steps) */
    public static void updateFailed(Activity a, dev.peanuts.update.Problem p) {
        if (p == null || a.isFinishing() || a.isDestroyed()) return;
        dev.peanuts.update.Offer o = dev.peanuts.update.Updates.offer();
        boolean install = dev.peanuts.update.Updates.failedIn() == dev.peanuts.update.Updates.Phase.INSTALLING;
        Runnable again = install ? () -> dev.peanuts.update.Updates.install(a) : () -> dev.peanuts.update.Updates.download(a, false);
        String word = install ? "Install" : dev.peanuts.update.Updates.done() > 0 ? "Go on" : "Try again";
        Runnable run = again;
        switch (p.why.next) {
            case ANYWAY: word = "Download now"; run = () -> dev.peanuts.update.Updates.download(a, true); break;
            case STORAGE: word = "Open storage"; run = () -> dev.peanuts.update.Updates.openStorage(a); break;
            case AGAIN: word = "Download again"; run = () -> dev.peanuts.update.Updates.download(a, false); break;
            case PAGE: if (o != null && o.page != null) { word = "Open release page"; run = () -> dev.peanuts.update.Updates.openPage(a); } break;
            default:
                if (p.why == dev.peanuts.update.Problem.Why.NOT_ALLOWED) { word = "Continue"; run = () -> app.hearth.skewer.ui.SkewerUpdate.permission(a); }
                break;
        }
        Runnable go = run;
        new Sheet(a).setTitle(p.why.title.replace("Peanuts Native", "Skewer")).setMessage(p.text.replace("Peanuts Native", "Skewer")).setPositiveButton(word, (d, w) -> go.run()).setNegativeButton("Not now", null).show();
    }

    /** "Version 0.3.0 is available": the newer version of Skewer there is, null without one */
    public static String update() { dev.peanuts.update.Offer o = dev.peanuts.update.Updates.offer(); return o == null ? null : "Version " + UpdatePage.offered(o.version) + " is available"; }
    /** How far its download is, null while none runs */
    public static Float updateAt() { return dev.peanuts.update.Updates.phase() != dev.peanuts.update.Updates.Phase.RUNNING ? null : dev.peanuts.update.Updates.total() <= 0 ? -1f : dev.peanuts.update.Updates.done() / (float) dev.peanuts.update.Updates.total(); }

    /** SetupPage.fill: the setup, drawn by Skewer; every choice is Peanuts' own (Settings › Library's pickers) */
    static void setup(Activity a) {
        dev.peanuts.setup.SetupSteps.State st = SetupPage.state(a);
        List<String> games = PeanutsPrefs.gameDirs(a), builds = PeanutsPrefs.buildDirs(a);
        java.io.File hearth = null;
        if (st.access) try {
            for (java.io.File f : SkewerPages.hearthGames(a)) if (f.isDirectory()) { hearth = f; break; }
        } catch (RuntimeException ignored) { /* no Hearth folder */ }
        final java.io.File h = hearth;
        String fw = LibrarySettings.firmwareState();
        if (!again) SkewerLook.prefs(a).edit().putBoolean("setup_runs", true).apply();   // it goes on until it is finished (SetupPage.needed)
        boolean second = again;
        List<String> saves = dev.peanuts.folders.FolderKinds.SAVES.list(a);
        app.hearth.skewer.ui.SetupFacts setup = new app.hearth.skewer.ui.SetupFacts(st.access, st.keys, SetupPage.keysRejected, st.firmware, fw, new ArrayList<>(games), Library.titlesNow().size(),
                builds.isEmpty() ? null : builds.get(0), st.kits,
                () -> access(a), () -> LibrarySettings.pickKeys(a), () -> LibrarySettings.pickFirmwareSource(a),
                () -> LibraryFolders.pick(a, dev.peanuts.folders.FolderKinds.GAMES, false), () -> LibraryFolders.pick(a, dev.peanuts.folders.FolderKinds.BUILDS, false),
                h == null ? null : h.getPath(), () -> { if (h != null) LibraryFolders.picked(a, dev.peanuts.folders.FolderKinds.GAMES, h.getPath(), null); },
                kits -> {
                    app.hearth.skewer.SetupMarks.end(a);
                    if (second) again = false; else app.hearth.skewer.ui.SkewerTour.due(a);
                    dev.peanuts.build.KitsAhead.allow(a, kits);
                    dev.peanuts.build.KitsAhead.schedule(a);
                    dev.peanuts.build.PnkFeedClient.markFeedPromptSeen(a);
                    SetupPage.finish(a);
                }, time(a), () -> a.getWindow().getDecorView().postDelayed(() -> buildAll(a), 1500));
        int open = 0;
        for (LibraryScanner.Title t : Library.titlesNow()) if (t.status == LibraryScanner.Status.BUILD) open++;
        setup.open = open;
        setup.saves = saves.isEmpty() ? null : saves.get(0);
        setup.pickSaves = () -> savesPlace(a);
        if (app.hearth.skewer.ui.Bring.installed(a)) setup.bringSaves = () -> app.hearth.skewer.ui.Bring.open(a, null);
        if (st.access) setup.backup = app.hearth.skewer.ui.BackupAsk.offer(a, !second ? 0 : fromLibrary ? 2 : 1);
        if (second) {
            setup.kitsNow = dev.peanuts.build.PnkFeedClient.feedAllowed(a);
            setup.leave = () -> { again = false; app.hearth.skewer.SetupMarks.end(a); if (fromLibrary) { home(a); return; } dev.peanuts.app.SkewerPort.settings(a); SettingsPage.openKey("app"); };
        }
        if (h != null) {
            Library now = Library.now();
            setup.hearthFound = now != null && now.scanningNow() ? -1 : gamesIn(h.getPath());
            setup.dropHearth = () -> dropGames(a, h.getPath());
        }
        Model.INSTANCE.setSetup(setup);
        SkewerPages.show(a, "setup");
    }

    /** "Run the setup again": it shows although nothing is missing (SetupPage.needed), until its end or the way back on its first step. Nothing is lost */
    private static boolean again;
    /** Whether it runs now, also after a backup was restored in it and Skewer started anew */
    static boolean again(Activity a) {
        int r = again ? 0 : app.hearth.skewer.SetupMarks.again(a);
        if (r != 0) { again = true; fromLibrary = r == 2; }
        return again;
    }
    /** It was asked for in the empty library: its way back leads there */
    private static boolean fromLibrary;
    public static void setupAgain(Activity a) {
        app.hearth.skewer.SetupMarks.end(a);
        again = true;
        fromLibrary = "home".equals(app.hearth.skewer.ui.Model.INSTANCE.getPage());
        if (fromLibrary) { setup(a); return; }
        SettingsPage.homeBuilt();
        a.getWindow().getDecorView().post(() -> { SkewerPages.back(a); dev.peanuts.app.SkewerPort.home(a); setup(a); });
    }

    /** Settings, Players and saves; Add a folder; the setup: where every game's save goes. With a folder: Peanuts' own sheet, to pick another or turn it off */
    public static void savesPlace(Activity a) {
        dev.peanuts.folders.FolderKind k = dev.peanuts.folders.FolderKinds.SAVES;
        List<String> l = k.list(a);
        if (!l.isEmpty()) { LibraryFolders.folderSheet(a, k, l.get(0)); return; }
        app.hearth.skewer.ui.SavesPlace.ask(a, () -> LibraryFolders.pick(a, k, false), dir -> LibraryFolders.picked(a, k, dir, null));
    }

    /** "Another folder" on the page that brings saves over */
    public static void bringFolder(Activity a) { LibraryFolders.pick(a, dev.peanuts.folders.FolderKinds.BRING, false); }

    /** "14 games", "No games yet", "Not there now": a game folder's own */
    public static String gamesOf(String dir) {
        if (!new java.io.File(dir).isDirectory()) return "Not there now";
        int n = gamesIn(dir);
        return n == 0 ? "No games yet" : n == 1 ? "1 game" : n + " games";
    }

    /** How many of the library's games lie in this folder */
    private static int gamesIn(String dir) {
        List<String> one = java.util.Collections.singletonList(dir);
        int n = 0;
        for (LibraryScanner.Title t : Library.titlesNow()) {
            boolean in = t.base != null && dev.peanuts.folders.FolderList.holding(one, t.base.file.getPath()) != null;
            for (LibraryScanner.Source s : t.originals) in |= dev.peanuts.folders.FolderList.holding(one, s.file.getPath()) != null;
            if (in) n++;
        }
        return n;
    }

    /** A game folder off the list, as its own Remove in Settings does; its files stay */
    private static void dropGames(Activity a, String dir) {
        dev.peanuts.folders.FolderKind k = dev.peanuts.folders.FolderKinds.GAMES;
        k.save(a, dev.peanuts.folders.FolderList.remove(k.list(a), dir));
        LibraryFolders.changed(a);
    }

    public static void buildAll(Activity a) { Library.buildAll(a); }
    public static void rescan(Activity a) { Library.rescan(a); }
    public static void access(Activity a) { app.hearth.skewer.ui.Access.files(a); }
    public static List<app.hearth.skewer.ui.PageItem> search(Activity a, String words) { return SkewerMirror.read(SettingsPage.found(a, words), 0); }

    // ---- A game's page ----

    /** GamePage.lay: a game's page was made; area null: its tiles, which Skewer draws. play: Peanuts' own button (Play, Build, Add keys), label: its words */
    static void game(Activity a, GamePage.Facts f, String area, List<String> shown, Function<String, CharSequence> line, View play, String label, View shader, View news, Consumer<String> open, LinearLayout pane) {
        if (started(a, f.titleId)) return;   // Build was pressed here: the build screen
        if (area != null) { area(a, f, area, shown, open, pane); return; }
        boolean toBuild = !f.built && f.sheet != null && f.missing == null && GameSheet.titleOf(f.titleId) != null;
        List<GameTile> tiles = new ArrayList<>();
        if (shader != null) tiles.add(new GameTile("@shader", "Shader update", "Optional"));
        Boolean local = f.play == null || f.gameDir == null || f.packDir == null ? null : dev.peanuts.local.PlayTogether.offered(f.titleId, f.packDir, () -> { });   // the page comes again once that is read
        for (String k : inOrder(shown)) {
            if (toBuild && k.equals(GameAreas.BUILD)) continue;   // its rows stand beside Build
            GameAreas.Area ar = GameAreas.area(k);
            CharSequence l = k.equals(GameAreas.BUILD) && f.built ? parts(a, f, line.apply(k)) : k.equals(GameAreas.FILES) ? f.built ? "Folders, shortcut, remove from list" : "Import a build, shortcut" : k.equals(GameAreas.HELP) ? f.built ? "Log, report, play time" : "Build log" : line.apply(k);
            if (k.equals(GameAreas.HELP)) {   // before Help, the last but one: what the game can do besides
                if (Boolean.TRUE.equals(local)) tiles.add(new GameTile("@local", "Play together", "With others on this Wi-Fi"));
                if (news != null) tiles.add(new GameTile("@news", "What's new", said(news)));
            }
            tiles.add(new GameTile(k, name(ar), l == null ? null : l.toString(), l != null && (k.equals(GameAreas.SAVES) || k.equals(GameAreas.COMPANION) || k.equals(GameAreas.BUILD) || k.equals(GameAreas.MODS)) && !l.toString().startsWith("No") && !l.toString().startsWith("Off")));
        }
        boolean builds = f.sheet != null && Library.now() != null && Library.now().building(f.titleId);
        boolean plays = f.play != null;
        Runnable run = builds ? () -> BuildsPage.open(a, f.titleId) : play == null ? null : play::performClick;
        String action = builds ? "Show the build" : play == null ? null : plays ? "Play" : label;
        java.util.Map<String, dev.peanuts.launch.PlayLedger.Entry> times = dev.peanuts.launch.PlayTime.all(a);
        dev.peanuts.launch.PlayLedger.Entry e = times.get(f.titleId.toUpperCase(java.util.Locale.ROOT));
        String state = Library.homeState(f.titleId);
        java.io.File pack = f.packDir == null || f.packDir.isEmpty() ? null : new java.io.File(f.packDir);
        String built = f.built && pack != null ? android.text.format.DateUtils.formatDateTime(a, new java.io.File(pack, "pack.tsv").lastModified(), android.text.format.DateUtils.FORMAT_SHOW_DATE | android.text.format.DateUtils.FORMAT_ABBREV_MONTH) : null;
        String why = missing(f);
        GameFacts g = new GameFacts(f.titleId.toUpperCase(java.util.Locale.ROOT), f.name, f.built, action, run, why,
                builds ? "Building" : state != null ? state : why != null ? why.endsWith(NEEDS_KIT) ? "Kit available" : "Not supported yet" : f.built ? "Ready" : "Not built", plays || builds,
                e == null ? null : SkewerPages.hours(e.ms), e == null || e.last <= 0 ? null : SkewerPages.ago(e.last), null, built, tiles,
                k -> {
                    if (k.equals("@local")) dev.peanuts.local.PlayTogether.open(a, f.titleId, f.name, f.gameDir, f.packDir, f.play);
                    else if (k.equals("@kit")) { android.widget.Button b = kit(pane.getParent()); if (b != null) b.performClick(); }
                    else if (k.equals("@shader")) shader.performClick();
                    else if (k.equals("@news")) news.performClick();
                    else open.accept(k);
                }, () -> SkewerPages.back(a));
        for (String k : inOrder(shown)) if (!TILES.contains(k)) { g.more = k; break; }
        g.marks = marks(a, f, pack);
        g.notice = () -> { android.widget.Button b = kit(pane.getParent()); return b == null ? null : new GameTile("@kit", SkewerMirror.words(b.getText()), SkewerMirror.words(b.getContentDescription()), true); };
        if (toBuild) {   // Peanuts' Build area out of sight on the same page: its rows are the ones beside Build, and a choice there comes back as a page made again
            LinearLayout body = new LinearLayout(a);
            body.setOrientation(LinearLayout.VERTICAL);
            pane.addView(body);
            f.sheet.area(body, f.again);
            g.parts = new app.hearth.skewer.ui.RowsFacts("area", GameAreas.BUILD, "Build", "", new ArrayList<>(), open, () -> { }, () -> build(body, 0));
        }
        GameFacts was = Model.INSTANCE.getGame();
        if (was != null && was.id.equals(g.id)) { g.setVersion(was.getVersion()); g.setPublisher(was.getPublisher()); }
        if (f.meta != null) f.meta.accept((icon, version, publisher) -> a.runOnUiThread(() -> {
            if (version != null && !version.isEmpty()) g.setVersion(version);
            if (publisher != null && !publisher.isEmpty()) g.setPublisher(publisher);
            if (icon != null && !Model.INSTANCE.getIcons().containsKey(g.id)) Model.icon(g.id, icon);
        }));
        Model.INSTANCE.setGame(g);
        SkewerPages.show(a, "game");
    }

    private static final String NEEDS_KIT = " needs a build kit first.";

    /** Why the game cannot be played: where only its build kit is missing, that. Peanuts' other reasons (a kit for a newer version, a dump that lacks something) stay as they are */
    private static String missing(GamePage.Facts f) {
        if (f.missing == null || !f.missing.endsWith("Install an app version that includes it.")) return f.missing;
        dev.peanuts.build.PnkFeedClient.FeedEntry kit = KitsUi.cachedEntry(f.titleId);
        if (KitsUi.pnkCanDownload(kit)) return (f.name == null || f.name.isEmpty() ? "This game" : f.name) + NEEDS_KIT;
        return kit == null && KitsUi.kitsKnown() ? "There is no build kit for this game yet." : f.missing;
    }

    /** The areas in the board's order: the six of the page's tiles first */
    private static final List<String> TILES = java.util.Arrays.asList(GameAreas.GRAPHICS, GameAreas.MODS, GameAreas.COMPANION, GameAreas.SAVES, GameAreas.BUILD, GameAreas.FILES);
    private static final List<String> ORDER = java.util.Arrays.asList(GameAreas.GRAPHICS, GameAreas.MODS, GameAreas.COMPANION, GameAreas.SAVES, GameAreas.OPTIONS, GameAreas.CONTROLS, GameAreas.AMIIBO, GameAreas.BUILD, GameAreas.FILES, GameAreas.HELP, GameAreas.ADVANCED);

    private static List<String> inOrder(List<String> shown) {
        List<String> l = new ArrayList<>(shown);
        l.sort(java.util.Comparator.comparingInt(k -> ORDER.contains(k) ? ORDER.indexOf(k) : 99));
        return l;
    }

    private static void area(Activity a, GamePage.Facts f, String area, List<String> shown, Consumer<String> open, LinearLayout pane) {
        List<kotlin.Pair<String, String>> tabs = new ArrayList<>();
        for (String k : inOrder(shown)) tabs.add(new kotlin.Pair<>(k, name(GameAreas.area(k))));
        GameAreas.Area ar = GameAreas.area(area);
        if (GameAreas.AMIIBO.equals(area)) dev.peanuts.amiibo.SkewerAmiibo.open(a);
        Model.INSTANCE.setRows(new app.hearth.skewer.ui.RowsFacts("area", area, name(ar), ar.line, tabs, open, () -> SkewerPages.back(a), GameAreas.BUILD.equals(area) ? () -> build(pane, 1) : () -> SkewerMirror.read(pane, 1)));
        SkewerPages.show(a, "rows");
    }

    /** Peanuts' Build area as rows: on a narrow page a file's version stands in its name, on a wide one beside it, as here */
    static List<app.hearth.skewer.ui.PageItem> build(android.view.ViewGroup body, int skip) {
        List<app.hearth.skewer.ui.PageItem> l = SkewerMirror.read(body, skip);
        for (int i = 0; i < l.size(); i++) {
            app.hearth.skewer.ui.PageItem p = l.get(i);
            if (p.kind != app.hearth.skewer.ui.PageItem.ROW) continue;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(Update|Base) ([0-9][^ ]*)").matcher(p.title);
            if (m.matches()) l.set(i, p.named(m.group(1), m.group(2) + (p.line.isEmpty() ? "" : " \u00B7 " + p.line)));
        }
        return l;
    }

    private static String idle;   // the game whose page showed while it was not building

    /** Whether this game began to build, or went into the queue, since its page showed: then the build screen takes the page's place */
    private static boolean started(Activity a, String id) {
        Library l = Library.now();
        boolean busy = l != null && l.building(id) || Library.queued(id) != null;
        boolean now = busy && id.equalsIgnoreCase(idle);
        idle = busy ? null : id;
        if (now) a.getWindow().getDecorView().post(() -> { if (!a.isFinishing()) BuildsPage.open(a, id); });
        return now;
    }

    /** What is in the game's build: "Update 1.2.1, 1 DLC, kit 1.3" */
    private static CharSequence parts(Activity a, GamePage.Facts f, CharSequence line) {
        LibraryScanner.Title t = GameSheet.titleOf(f.titleId);
        if (t == null || line == null || !line.toString().equals("Built")) return line;   // something waits to be said: an update found, a build that stopped
        dev.peanuts.build.FileChoice c = GameSheet.choice(a, t);
        List<String> l = new ArrayList<>();
        for (LibraryScanner.Source u : t.updates) if (c.update(u.version)) { String v = t.profileBuilds.get(u.version); if (v == null || v.isEmpty()) v = t.versionText(); if (!v.isEmpty()) l.add("Update " + v); break; }
        int n = 0;
        for (LibraryScanner.Source d : t.dlcs) if (c.dlc(d.titleId)) n++;
        if (n > 0) l.add(n + " DLC");
        String kit = dev.peanuts.build.Kits.version(a, f.titleId);
        if (!kit.isEmpty()) l.add((l.isEmpty() ? "Kit " : "kit ") + kit);
        return l.isEmpty() ? "Update, DLC, build kit" : String.join(", ", l);
    }

    /** Peanuts' own button for a newer kit, which it shows once it has looked; null while there is none */
    private static android.widget.Button kit(android.view.ViewParent at) {
        return at instanceof android.view.ViewGroup ? kit((android.view.ViewGroup) at) : null;
    }
    private static android.widget.Button kit(android.view.ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v.getVisibility() != View.VISIBLE) continue;
            if (v instanceof android.widget.Button && String.valueOf(((android.widget.Button) v).getText()).matches("Update kit.*|Get kit|Signed kit")) return (android.widget.Button) v;
            if (v instanceof android.view.ViewGroup) { android.widget.Button b = kit((android.view.ViewGroup) v); if (b != null) return b; }
        }
        return null;
    }

    /** The kit's news, as its line says it: the version, its day, its first sentence */
    private static String said(View news) {
        List<String> l = SkewerMirror.texts(news);
        return l.size() > 1 ? l.get(1) : "In the build kit";
    }

    /** What sets the game apart: the Switch 2 Edition, a kit nobody signed */
    private static String marks(Activity a, GamePage.Facts f, java.io.File pack) {
        String kit = f.built ? dev.peanuts.build.Kits.mark(a, f.titleId, pack) : dev.peanuts.build.Kits.mark(a, f.titleId, null);
        return f.edition ? kit == null ? "Switch 2 Edition" : "Switch 2 Edition \u00B7 " + kit : kit;
    }

    /** Whether a game's page has this area, for the menu of the library: amiibo and the testers' switches are not for every game */
    public static boolean has(Activity a, String id, String area) {
        return GameAreas.AMIIBO.equals(area) ? dev.peanuts.amiibo.AmiiboStand.usesAmiibo(a, id) : true;
    }

    private static String name(GameAreas.Area ar) {
        switch (ar.key) {
            case GameAreas.GRAPHICS: return "Picture and speed";
            case GameAreas.MODS: return "Mods and cheats";
            case GameAreas.FILES: return "Storage";
            case GameAreas.BUILD: return "Build";
            default: return ar.label;
        }
    }

    // ---- Builds ----

    /** BuildsPage.render and live: what builds now and what waits; the hidden page keeps the buttons (History, the queue's menus) */
    static void builds(Activity a, boolean now, BiConsumer<BuildQueue, BuildQueue.Item> menu, Consumer<BuildSteps.Now> stop, Runnable stopAll, Runnable history) {
        idle = null;
        if (!now) { SkewerPages.show(a, ""); return; }
        BuildSteps.Now n = BuildSteps.now(a);
        BuildQueue q = BuildPipeline.queue(a);
        List<BuildQueue.Item> list = q.waiting();
        BuildQueue.Item next = n == null && !list.isEmpty() ? list.get(0) : null;
        float copy = 0, code = 0, shaders = 0;
        String detail = "", after = "", with = null, left = "";
        Runnable pause = null, resume = null, end = null, goOn = null;
        if (n != null) {
            float at = n.stagePercent < 0 ? 0.05f : Math.min(0.99f, Math.max(0.02f, n.stagePercent / 100f));
            int s = n.stage;
            boolean kits = n.mods;
            if (kits) { copy = 1; code = n.percent / 100f; }
            else {
                copy = s > BuildHistory.IMPORT ? 1 : s == BuildHistory.IMPORT ? at : 0;
                code = s > 1 ? 1 : s == 1 ? at : 0;
                shaders = s > 3 ? 1 : s == 3 ? 0.1f + 0.9f * at : s == 2 ? 0.1f * at : 0;   // finding them, then making them: one piece
            }
            detail = short_(n.detail);
            after = kits ? "With your mods, apart from the game's own build" : s == 4 ? "Finishing up" : s == 5 ? "Installing the companion" : n.companion ? "Then it finishes up and adds the companion" : "Then it finishes up";
            left = kits || n.left < 0 ? "" : BuildTime.leftWords(n.left);
            with = q.get(n.id) == null ? null : place(q, q.get(n.id));
            final BuildSteps.Now run = n;
            if (!kits) pause = () -> BuildPipeline.pause(a);
            end = () -> stop.accept(run);
            if (BuildPipeline.goOnOffered(n.titleId)) { after = "Waiting: the device is hot. It goes on by itself when it has cooled down."; goOn = () -> BuildPipeline.goOnAnyway(a); }
        } else if (next != null) {
            String w = BuildPipeline.waitReason();
            after = BuildPipeline.held() ? "The queue is paused. Resume goes on where it stopped." : w == null ? "Starts in a moment" : BuildQueue.waitText(w);
            if (BuildPipeline.held()) resume = () -> BuildPipeline.release(a);
            else if (BuildQueue.WAIT_HEAT.equals(w)) goOn = () -> BuildPipeline.goOnAnyway(a);
            end = stopAll;
        }
        List<Waiting> waiting = new ArrayList<>();
        for (BuildQueue.Item i : list) if (i != next) waiting.add(new Waiting(i.titleId(), i.name(), Math.max(1, Math.round(estimate(a, i) / 60_000.0)) + " min", () -> menu.accept(q, i)));
        Model.INSTANCE.setBuild(new BuildFacts(n != null ? n.titleId : next != null ? next.titleId() : null, n != null ? n.name : next != null ? next.name() : "", n != null ? n.percent : 0, left,
                copy, code, shaders, detail, after, with, waiting, pause, resume, end, goOn, () -> Library.buildAll(a), history, () -> SkewerPages.back(a),
                PeanutsPrefs.buildOnlyCharging(a), PeanutsPrefs.buildOvernight(a),
                () -> { PeanutsPrefs.buildOnlyCharging(a, !PeanutsPrefs.buildOnlyCharging(a)); BuildPipeline.lookAgain(a); BuildsPage.again(); },
                () -> { boolean on = !PeanutsPrefs.buildOvernight(a); PeanutsPrefs.buildOvernight(a, on); BuildPipeline.lookAgain(a); if (on) LibrarySettings.askAlarms(a); BuildsPage.again(); }));
        SkewerPages.show(a, "builds");
    }

    /** BuildsPage's History: the builds that ended, or the one that stopped (why) with what helps */
    static void history(Activity a, BuildHistory.Record why, Consumer<BuildHistory.Record> show, Runnable now) {
        BuildHistory h = BuildPipeline.history(a);
        List<BuildHistory.Record> list = h == null ? new ArrayList<>() : h.list();
        if (why != null) {
            LinearLayout acts = new LinearLayout(a);
            acts.setOrientation(LinearLayout.VERTICAL);
            BuildsPage.stopActions(a, acts, why, GameSheet.titleOf(why.titleId), true);
            List<kotlin.Pair<String, Runnable>> buttons = new ArrayList<>();
            LibraryScanner.Title of = GameSheet.titleOf(why.titleId);
            boolean update = needsUpdate(why, of);
            if (update) {   // the update is added on the game's page, where its files are; tried again, the build takes what was added since
                buttons.add(new kotlin.Pair<>("Add the update\u2026", () -> addUpdate(a, why.titleId)));
                buttons.add(new kotlin.Pair<>("Try again", () -> { if (Library.now() != null) Library.now().resumeBuild(of); }));
            }
            boolean page = false;
            for (app.hearth.skewer.ui.PageItem i : SkewerMirror.read(acts, 0)) if (i.kind == app.hearth.skewer.ui.PageItem.BUTTON) {
                String n = i.title.equals("Retry") ? "Try again" : i.title.equals("Share build log") ? "Share the log" : i.title.equals("Open the game page") ? "Game page" : i.title;
                if (n.equals("Dismiss")) continue;   // X
                if (n.equals("Game page")) { if (update || page) continue; page = true; }
                if (update && n.equals("Try again")) continue;
                buttons.add(new kotlin.Pair<>(n, i::press));
            }
            if (!update && !page) buttons.add(Math.min(buttons.size(), 2), new kotlin.Pair<>("Game page", () -> GameSheet.open(a, why.titleId)));
            int s = why.stage;
            final BuildHistory.Record r = why;
            Model.INSTANCE.setStopped(new app.hearth.skewer.ui.StoppedFacts(why.name(), BuildSteps.cause(why.code, why.message), s < 0 ? -1 : s <= BuildHistory.IMPORT ? 0 : s == 1 ? 1 : 2, buttons,
                    () -> { BuildPipeline.dismiss(a, r); show.accept(null); }, () -> show.accept(null), () -> SkewerPages.back(a), update,
                    PeanutsPrefs.buildOnlyCharging(a), PeanutsPrefs.buildOvernight(a),
                    () -> { PeanutsPrefs.buildOnlyCharging(a, !PeanutsPrefs.buildOnlyCharging(a)); BuildPipeline.lookAgain(a); history(a, r, show, now); },
                    () -> { boolean on = !PeanutsPrefs.buildOvernight(a); PeanutsPrefs.buildOvernight(a, on); BuildPipeline.lookAgain(a); if (on) LibrarySettings.askAlarms(a); history(a, r, show, now); }));
            SkewerPages.show(a, "stopped");
            return;
        }
        List<app.hearth.skewer.ui.Finished> out = new ArrayList<>();
        for (BuildHistory.Record r : list) {
            long took = r.ended - r.started;
            String line = r.ready() ? "Ready" + (r.started > 0 && took > 0 ? ", in " + BuildTime.about(took).replace("About ", "about ") : "") : r.companionOnly() ? "Ready, without its companion" : BuildSteps.shortCause(r.code);
            out.add(new app.hearth.skewer.ui.Finished(r.id + ":" + r.ended, BuildsPage.dayWords(a, r.ended), r.mods ? r.name() + " with mods" : r.name(), line, android.text.format.DateFormat.getTimeFormat(a).format(new java.util.Date(r.ended)), r.ready(),
                    r.ready() ? () -> GameSheet.open(a, r.titleId) : () -> show.accept(r), () -> { BuildPipeline.dismiss(a, r); show.accept(null); }));
        }
        Model.INSTANCE.setHistory(new app.hearth.skewer.ui.HistoryFacts(out, now));
        SkewerPages.show(a, "history");
    }

    /** It stopped because the game needs an update that is not there */
    private static boolean needsUpdate(BuildHistory.Record r, LibraryScanner.Title t) {
        if (r.code == null || t == null || r.mods) return false;
        switch (r.code) {
            case dev.peanuts.build.BuildListener.VERSION_UNPLAYABLE: return true;
            case dev.peanuts.build.BuildListener.FILE_MISSING: return r.message != null && r.message.toLowerCase(java.util.Locale.ROOT).contains("update file");
            case dev.peanuts.build.BuildListener.WRONG_VERSION: return t.recommendedVersion > t.version();
            default: return false;
        }
    }

    /** The game's page, and on it Peanuts' own choice of the update: the ones found, or a file */
    private static void addUpdate(Activity a, String titleId) {
        GameSheet.open(a, titleId);
        View v = a.getWindow().getDecorView();
        int[] tries = {0};
        v.postDelayed(new Runnable() {
            @Override public void run() {
                GameSheet s = GameSheet.current;
                if (s != null && s.titleId.equalsIgnoreCase(titleId) && s.scanned()) s.chooseUpdate();
                else if (tries[0]++ < 15) v.postDelayed(this, 200);
            }
        }, 300);
    }

    /** Add a folder, its Saves while there is a saves folder already (Peanuts then leaves it out, there is only one): the folder, to pick another or turn it off. Null without one */
    public static app.hearth.skewer.ui.PageItem savesFolder(Activity a) {
        List<String> l = dev.peanuts.folders.FolderKinds.SAVES.list(a);
        if (l.isEmpty()) return null;
        app.hearth.skewer.ui.PageItem x = new app.hearth.skewer.ui.PageItem(app.hearth.skewer.ui.PageItem.ROW, "Saves", l.get(0), a.getWindow().getDecorView());
        x.act = () -> LibraryFolders.folderSheet(a, dev.peanuts.folders.FolderKinds.SAVES, l.get(0));
        return x;
    }

    private static String place(BuildQueue q, BuildQueue.Item i) { String p = q.placeText(i); return p.isEmpty() ? null : "Build " + p; }

    /** The step's own words without what the step is called: "Making shaders for this phone: 9,140 of 14,700" is "9,140 of 14,700" */
    private static String short_(String d) {
        if (d == null) return "";
        int i = d.lastIndexOf(": ");
        return i > 0 && i < d.length() - 2 ? d.substring(i + 2) : d;
    }

    // ---- Settings ----

    /** Leads to the first tab that is no tile (the game page's Options button and X) */
    private static LinearLayout page;

    /** SettingsPage: the cards show (hub) or one card's page */
    static void settings(Activity a, boolean hub) { settings(a, hub, null); }

    static void settings(Activity a, boolean hub, LinearLayout section) {
        List<SettingsCard> l = new ArrayList<>();
        for (String[] c : SkewerSections.CARDS) {
            SettingsSections.Section s = SettingsSections.section(c[0]);
            if (s != null) l.add(new SettingsCard(s.key, s.label, c[1]));
        }
        Model.INSTANCE.setCards(l);
        String now = SettingsPage.current();
        if (!hub && now.equals("about")) { SettingsPage.openKey("app"); return; }   // About is a group of System
        if (!hub && section != null) {
            List<kotlin.Pair<String, String>> tabs = new ArrayList<>();
            for (SettingsCard c : l) {
                if (c.key.equals("look")) tabs.add(new kotlin.Pair<>("", ""));   // the thin line: what every Firelight app has follows
                tabs.add(new kotlin.Pair<>(c.key, c.title));
            }
            SettingsSections.Section s = SettingsSections.section(now);
            Model.INSTANCE.setRows(new app.hearth.skewer.ui.RowsFacts("settings", now, s.label, s.line, tabs, SettingsPage::openKey, () -> SkewerPages.back(a), () -> SkewerMirror.read(section, now.equals("screens") ? SkewerMirror.firstHeading(section) : 2)));
            SkewerPages.show(a, "rows");
            return;
        }
        SkewerPages.show(a, hub ? "settings" : "");
    }

    /** One of Peanuts' deeper screens as rows (app.hearth.skewer.ui.DeepPages) */
    public static List<app.hearth.skewer.ui.PageItem> page(android.view.ViewGroup under) { return SkewerMirror.read(under, 0); }

    /** Name, what it is, its licence, its page (Peanuts' own list of credits) */
    public static List<String[]> licences() {
        List<String[]> l = new ArrayList<>(java.util.Arrays.asList(AboutData.BUILT_ON));
        l.addAll(java.util.Arrays.asList(AboutData.THIRD_PARTY));
        return l;
    }
    public static void answersOnline(Activity a) { app.hearth.skewer.ui.AboutScreenKt.web(a, dev.peanuts.app.SkewerPort.ANSWERS); }

    /** Hearth's button map, for every game (Settings, Controls) */
    private static void mapping(Activity a, PUi.Setting row) { dev.peanuts.app.SkewerPort.mapping(a, () -> row.value(dev.peanuts.app.SkewerPort.mappingLabel(a))); }

    public static void section(Activity a, String key) { SettingsPage.openKey(key); }

    /** L1 and R1 on a card's page: the card before or after */
    public static boolean step(int by) {
        String now = SettingsPage.current();
        for (int i = 0; i < SkewerSections.CARDS.length; i++) if (SkewerSections.CARDS[i][0].equals(now)) {
            SettingsPage.openKey(SkewerSections.CARDS[Math.floorMod(i + by, SkewerSections.CARDS.length)][0]);
            return true;
        }
        return false;
    }

    /** MainActivity.buildSettings: Skewer's own rows, which SettingsPage puts on their cards by their titles */
    public static void rows(Activity a, LinearLayout content) {
        PUi.add(content, PUi.section(a, "Skewer"), 16);
        LinearLayout c = PUi.listCard(a);
        PUi.add(content, c, 6);
        boolean there = SkewerLook.hearthThere(a), follows = SkewerLook.followsHearth(a);
        c.addView(new PUi.Setting(a, "", app.hearth.skewer.ui.WordsKt.GLASS_ROW, null).value(app.hearth.skewer.ui.WordsKt.glassLine(a)).toggle(a, SkewerLook.seeThrough(a), (b, on) -> SkewerLook.put(a, "see_through", on)).view);
        String mode = SkewerLook.modeName(a), accent = SkewerLook.accentName(a);
        c.addView(new PUi.Setting(a, "", "Match Hearth", null).value(there ? "Theme, accent colour and sound volume come from Hearth" : "Hearth is not installed. Skewer uses its own look")
                .toggle(a, follows, (b, on) -> SkewerLook.put(a, "follow_hearth", on)).view);
        if (SkewerLook.hearthConfirms(a)) c.addView(new PUi.Setting(a, "", "Use Hearth's button layout", null).value("The same button confirms in both apps")
                .toggle(a, SkewerLook.hearthButtons(a), (b, on) -> SkewerLook.put(a, "hearth_buttons", on)).view);
        String[] shows = {"Auto\nHints while a controller is connected", "On\nAlways button hints", "Off\nTouch buttons on a narrow screen"}, showsNow = {"Auto", "On", "Off"};
        int show = SkewerLook.controller(a).ordinal();
        c.addView(new PUi.Setting(a, "", "Controller", v -> choose(a, "Controller", shows, show, i -> SkewerLook.controller(a, i))).chevron(a).value(showsNow[show]).view);
        boolean hearths = SkewerLook.hearthButtons(a) && SkewerLook.hearthConfirms(a);
        boolean swapped = SkewerLook.letters(a).getSwapped(), bFirst = swapped;   // the button printed A stands first
        app.hearth.skewer.firelight.FireLetters one = new app.hearth.skewer.firelight.FireLetters(bFirst, swapped), two = new app.hearth.skewer.firelight.FireLetters(!bFirst, swapped);
        String[] confirms = {one.getValue() + "\n" + one.getBack() + " leads back", two.getValue() + "\n" + two.getBack() + " leads back"};
        PUi.Setting layout = new PUi.Setting(a, "", "Button layout", hearths ? null : v -> choose(a, "Button layout", confirms, SkewerLook.confirmB(a) == bFirst ? 0 : 1, i -> SkewerLook.put(a, "confirm_b", (i == 0) == bFirst))).value(SkewerLook.letter(a, true) + " confirms");
        if (hearths) layout.view.setEnabled(false); else layout.chevron(a);
        c.addView(layout.view);
        PUi.Setting learn = new PUi.Setting(a, "", app.hearth.skewer.ui.ConfirmAskKt.LEARN_ROW, hearths ? null : v -> app.hearth.skewer.ui.ConfirmAsk.learn(a)).value("");
        if (hearths) learn.view.setEnabled(false); else learn.chevron(a);
        c.addView(learn.view);
        boolean said = SkewerLook.hearthLetter(a);
        PUi.Setting print = new PUi.Setting(a, "", app.hearth.skewer.ui.ConfirmAskKt.LETTER_ROW, said ? null : v -> app.hearth.skewer.ui.ConfirmAsk.letter(a)).value(SkewerLook.letterKnown(a) ? SkewerLook.letter(a, true) : "Not set");
        if (said) print.view.setEnabled(false); else print.chevron(a);
        c.addView(print.view);
        String place = SkewerLook.place(a);   // never locked: Hearth does not send it
        c.addView(new PUi.Setting(a, "", app.hearth.skewer.ui.ConfirmAskKt.PLACE_ROW, v -> app.hearth.skewer.ui.ConfirmAsk.place(a)).chevron(a).value(place == null ? "Not set" : place.equals("right") ? "Right" : "Bottom").view);
        List<String> folder = dev.peanuts.folders.FolderKinds.SAVES.list(a);
        c.addView(new PUi.Setting(a, "", "Saves place", v -> savesPlace(a)).chevron(a).value(folder.isEmpty() ? "" : folder.get(0)).view);
        c.addView(new PUi.Setting(a, "", app.hearth.skewer.ui.WordsKt.BRING, v -> app.hearth.skewer.ui.Bring.open(a, null)).chevron(a).value("All games at once").view);
        c.addView(new PUi.Setting(a, "", "Check automatically", null).value("At most once a day").toggle(a, app.hearth.skewer.ui.SkewerUpdate.automatic(a), (b, on) -> app.hearth.skewer.ui.SkewerUpdate.automatic(a, on)).view);
        PUi.Setting restore = new PUi.Setting(a, "", "Restore", v -> app.hearth.skewer.ui.BackupAsk.restore(a)).chevron(a).value(app.hearth.skewer.ui.BackupAsk.newest(a));
        c.addView(new PUi.Setting(a, "", "Back up now", v -> app.hearth.skewer.ui.BackupAsk.now(a, () -> restore.value(app.hearth.skewer.ui.BackupAsk.newest(a)))).chevron(a).value(app.hearth.skewer.ui.BackupAsk.line(a)).view);
        c.addView(new PUi.Setting(a, "", "Weekly backup", null).value("Keeps the newest ten").toggle(a, app.hearth.skewer.SkewerBackup.weekly(a), (b, on) -> app.hearth.skewer.SkewerBackup.weekly(a, on)).view);
        c.addView(restore.view);
        for (app.hearth.skewer.ui.Access.Kind k : app.hearth.skewer.ui.Access.Kind.values()) {
            PUi.Setting may = new PUi.Setting(a, "", k.row, v -> app.hearth.skewer.ui.Access.press(a, k)).chevron(a).value(app.hearth.skewer.ui.Access.line(a, k));
            fresh(may.view, () -> may.value(app.hearth.skewer.ui.Access.line(a, k)));
            c.addView(may.view);
        }
        String asHearth = there && follows ? "As in Hearth. " : "";
        c.addView(new PUi.Setting(a, "", "Look", v -> choose(a, "Look", new String[] {"Dark", "Light", "AMOLED", "Follow system"}, SkewerLook.INSTANCE.getMODES().indexOf(mode),
                i -> SkewerLook.choose(a, "mode", SkewerLook.INSTANCE.getMODES().get(i)))).chevron(a).value(asHearth + (mode.equals("amoled") ? "AMOLED" : mode.equals("system") ? "Follow system" : up(mode))).view);
        String[] names = new String[SkewerLook.INSTANCE.getACCENTS().size()];
        int at = 0;
        for (int i = 0; i < names.length; i++) { names[i] = SkewerLook.INSTANCE.getACCENTS().get(i).getFirst(); if (names[i].equals(accent)) at = i; }
        c.addView(new PUi.Setting(a, "", "Accent", v -> choose(a, "Accent", names, java.util.Arrays.asList(names).indexOf(accent), i -> SkewerLook.choose(a, "accent", names[i]))).chevron(a).value(asHearth + names[at]).view);
        c.addView(new PUi.Setting(a, "", "Animations", null).value(app.hearth.skewer.firelight.FireSettingWords.ANIMATIONS_SUB).toggle(a, app.hearth.skewer.SkewerFeel.on(a, "animations"), (b, on) -> SkewerLook.put(a, "animations", on)).view);
        c.addView(new PUi.Setting(a, "", "Interface sounds", null).value(app.hearth.skewer.firelight.FireSettingWords.SOUNDS_SUB).toggle(a, SkewerLook.sounds(a), (b, on) -> SkewerLook.put(a, "sounds", on)).view);
        PUi.Setting vol = new PUi.Setting(a, "", "Sound volume", null).chevron(a).value(asHearth + volumeWord(SkewerLook.volume(a)));
        vol.view.setOnClickListener(v -> volume(a, vol));
        c.addView(vol.view);
        PUi.Setting soft = new PUi.Setting(a, "", BLUR, null).chevron(a).value((SkewerLook.hearthBlurs(a) ? "As in Hearth. " : "") + blurWord(SkewerLook.blur(a)));
        soft.view.setOnClickListener(v -> blur(a, soft));
        c.addView(soft.view);
        c.addView(new PUi.Setting(a, "", "Open game page first", null).value(SkewerLook.letter(a, true) + " on a game opens its page. Off: the game starts at once").toggle(a, SkewerLook.gamePageFirst(a), (b, on) -> SkewerLook.put(a, "game_page_first", on)).view);
        PUi.Setting view = new PUi.Setting(a, "", "View", null).chevron(a).value(app.hearth.skewer.ui.LibraryViewsKt.viewName(a));
        view.view.setOnClickListener(v -> app.hearth.skewer.ui.LibraryViewsKt.chooseView(a, () -> view.value(app.hearth.skewer.ui.LibraryViewsKt.viewName(a))));
        c.addView(view.view);
        String[] sorts = {"Last played", "A to Z", "Recently added", "Play time"}, sortLines = {"Last played\nMost recent first", "A to Z", "Recently added\nNewest in the library first", "Play time\nMost hours first"};
        PUi.Setting sort = new PUi.Setting(a, "", "Sort by", null).chevron(a).value(sorts[SkewerLook.sort(a)]);
        sort.view.setOnClickListener(v -> choose(a, "Sort by", sortLines, SkewerLook.sort(a), i -> { SkewerLook.sort(a, i); sort.value(sorts[i]); }));
        c.addView(sort.view);
        PUi.Setting map = new PUi.Setting(a, "", "Button mapping", null).chevron(a).value(dev.peanuts.app.SkewerPort.mappingLabel(a));
        map.view.setOnClickListener(v -> mapping(a, map));
        c.addView(map.view);
        c.addView(new PUi.Setting(a, "", "Answers", v -> SkewerPages.show(a, "answers")).chevron(a).value("Short ones, by topic").view);
        if (there) {
            java.util.List<java.io.File> roms = SkewerPages.hearthGames(a);
            if (!roms.isEmpty()) {
                String dir = roms.get(0).getPath();
                PUi.Setting same = new PUi.Setting(a, "", "Hearth's game folder", null).chevron(a);
                Runnable say = () -> {
                    int n = gamesIn(dir);
                    same.value("Use the same games \u00B7 " + (!PeanutsPrefs.gameDirs(a).contains(dir) ? "Off" : n == 0 ? "On, no games yet" : n == 1 ? "On, 1 game" : "On, " + n + " games"));
                };
                same.view.setOnClickListener(v -> {
                    if (PeanutsPrefs.gameDirs(a).contains(dir)) dropGames(a, dir); else LibraryFolders.picked(a, dev.peanuts.folders.FolderKinds.GAMES, dir, null);
                    say.run();
                    Library.rescan(a, say);   // the number, once the folder was looked through
                });
                say.run();
                c.addView(same.view);
            }
            android.content.Intent open = a.getPackageManager().getLaunchIntentForPackage("app.hearth.home");
            if (open != null) c.addView(new PUi.Setting(a, "", "Open Hearth", v -> a.startActivity(open)).chevron(a).view);
        }
        if (dev.peanuts.companion.Companion.hasSecondDisplay(a)) second(a, c);
        c.addView(new PUi.Setting(a, "", "Tour of Skewer", v -> { app.hearth.skewer.ui.SkewerTour.due(a); SettingsPage.homeBuilt(); a.getWindow().getDecorView().post(() -> { SkewerPages.back(a); dev.peanuts.app.SkewerPort.home(a); }); }).chevron(a).value("The cards from the first start").view);
        c.addView(new PUi.Setting(a, "", "Setup again", v -> setupAgain(a)).chevron(a).value(app.hearth.skewer.firelight.FireSettingWords.SETUP_SUB).view);
        // the group About, the same first three rows in every app (the guide), then Skewer's own
        String source = app.hearth.skewer.ui.AboutScreenKt.SOURCE;
        c.addView(new PUi.Setting(a, "", app.hearth.skewer.ui.WordsKt.ABOUT_ROW, v -> app.hearth.skewer.ui.AboutWindow.open(a)).chevron(a).value(app.hearth.skewer.firelight.FireAboutWords.INSTANCE.version(app.hearth.skewer.ui.AboutScreenKt.version())).view);
        c.addView(new PUi.Setting(a, "", app.hearth.skewer.firelight.FireAboutWords.SOURCE, v -> app.hearth.skewer.ui.AboutScreenKt.web(a, "https://" + source)).chevron(a).value(source).view);
        c.addView(new PUi.Setting(a, "", app.hearth.skewer.firelight.FireAboutWords.LICENCES, v -> SkewerPages.show(a, "licences")).chevron(a).value(app.hearth.skewer.firelight.FireAboutWords.LICENCES_SUB).view);
    }

    /** What the second screen shows in a game without a companion: Peanuts' row goes round its three with each press, here they are a choice. False: nothing to choose while the screen is left to Android */
    public static boolean secondPage(Activity a) {
        if (!PeanutsPrefs.bottomScreen(a)) return false;
        int now = !PeanutsPrefs.bottomScreenInGames(a) ? 2 : PeanutsPrefs.bottomScreenGamesPage(a).equals(PeanutsPrefs.GAMES_STATS) ? 0 : 1;
        choose(a, "Games without a companion", new String[] {"Frame rate\nWith a few buttons for the game", "The cover\nOnly the game's picture", "Android's own\nSkewer leaves that screen alone"}, now, i -> {
            PeanutsPrefs.bottomScreenInGames(a, i < 2);
            if (i < 2) PeanutsPrefs.bottomScreenGamesPage(a, i == 0 ? PeanutsPrefs.GAMES_STATS : PeanutsPrefs.GAMES_COVER);
            LibrarySettings.refreshRows();
        });
        return true;
    }

    /** The second screen's page while a game without a companion runs (StatsView): its brightness, what spares the screen, its graph. Peanuts has these behind a button on that page */
    private static void second(Activity a, LinearLayout c) {
        PUi.Setting light = new PUi.Setting(a, "", "Second screen brightness", null).value(PeanutsPrefs.statsBrightness(a) + "%");
        android.widget.SeekBar bar = new android.widget.SeekBar(a);
        bar.setMax(14);   // 30 to 100 %, in steps of 5
        bar.setProgress((PeanutsPrefs.statsBrightness(a) - 30) / 5);
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar b, int p, boolean user) { PeanutsPrefs.statsBrightness(a, 30 + p * 5); light.value(30 + p * 5 + "%"); }
            @Override public void onStartTrackingTouch(android.widget.SeekBar b) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar b) {}
        });
        light.view.addView(bar, new LinearLayout.LayoutParams(PUi.dp(a, 140), LinearLayout.LayoutParams.WRAP_CONTENT));
        c.addView(light.view);
        c.addView(new PUi.Setting(a, "", "Black background", null).toggle(a, SkewerLook.secondBlack(a), (b, on) -> SkewerLook.prefs(a).edit().putBoolean("second_black", on).apply()).view);
        c.addView(new PUi.Setting(a, "", "Shift the picture", null).toggle(a, PeanutsPrefs.statsGuard(a, StatsConfig.SHIFT), (b, on) -> PeanutsPrefs.statsGuard(a, StatsConfig.SHIFT, on)).view);
        c.addView(new PUi.Setting(a, "", "Dim after 10 minutes", null).toggle(a, PeanutsPrefs.statsGuard(a, StatsConfig.AUTO_DIM), (b, on) -> PeanutsPrefs.statsGuard(a, StatsConfig.AUTO_DIM, on)).view);
        String[] graphs = {"Last 30 seconds", "Live"}, lines = {"Last 30 seconds\nThe slowest frame of each moment", "Live\nEvery frame as it comes"};
        PUi.Setting graph = new PUi.Setting(a, "", "Frame time graph", null).chevron(a).value(graphs[PeanutsPrefs.statsGraphLive(a) ? 1 : 0]);
        graph.view.setOnClickListener(v -> choose(a, "Frame time graph", lines, PeanutsPrefs.statsGraphLive(a) ? 1 : 0, i -> { PeanutsPrefs.statsGraphLive(a, i == 1); graph.value(graphs[i]); }));
        c.addView(graph.view);
    }

    /** Says a row again whenever its screen is in front again: the answer was given in Android's settings */
    private static void fresh(View v, Runnable say) {
        android.view.ViewTreeObserver.OnWindowFocusChangeListener l = has -> { if (has) say.run(); };
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View x) { x.getViewTreeObserver().addOnWindowFocusChangeListener(l); say.run(); }
            @Override public void onViewDetachedFromWindow(View x) { x.getViewTreeObserver().removeOnWindowFocusChangeListener(l); }
        });
    }

    private static String up(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private static void choose(Activity a, String title, String[] words, int now, java.util.function.IntConsumer pick) {
        new Sheet(a).setTitle(title).setSingleChoiceItems(words, now, (d, i) -> { d.dismiss(); pick.accept(i); }).setNegativeButton("Cancel", null).show();
    }

    /** Steps of 5; the new volume is heard while it moves; Cancel brings the old one back */
    private static void volume(Activity a, PUi.Setting row) {
        app.hearth.skewer.ui.SliderWindow.open(a, "Sound volume", 0, 100, 5, SkewerLook.volume(a), "%", SkewerLook::loud, v -> { SkewerLook.keepVolume(a, v); row.value(volumeWord(v)); });
    }
    private static String volumeWord(int v) { return v == 0 ? "Off" : v + "%"; }

    /** How soft the picture behind Showcase and the upright game page is: seen at once; Cancel brings the old one back */
    private static void blur(Activity a, PUi.Setting row) {
        app.hearth.skewer.ui.SliderWindow.open(a, BLUR, 0, 30, 1, SkewerLook.blur(a), "", v -> SkewerLook.blur(a, v), v -> { SkewerLook.blur(a, v); row.value(blurWord(v)); });
    }
    private static String blurWord(int v) { return v == 0 ? "Off" : String.valueOf(v); }
    private static final String BLUR = app.hearth.skewer.ui.WordsKt.BLUR_ROW;
}
