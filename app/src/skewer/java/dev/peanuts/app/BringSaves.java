package dev.peanuts.app;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Bring saves from Peanuts" (app.hearth.skewer.ui.BringPage): what there is to bring over, and the copy itself, for all games at once. The sources are Peanuts' backups
 * (save-backups/&lt;title ID&gt;/&lt;date&gt; with its manifest) in the folders Skewer knows or in one that was picked, or a saves folder with the saves of now. They are only read.
 * The copy is Peanuts' own checked restore (SaveStore.restore): the save it replaces is backed up first, into Skewer's own storage, where the game's page lists it.
 */
public final class BringSaves {
    private BringSaves() {}

    public static final int PEANUTS = 0, SKEWER = 1, UNKNOWN = 2;
    static final String BACKUPS = "save-backups";
    private static final Pattern LIVE = Pattern.compile("([0-9A-Fa-f]{16})(?:_user_([0-9a-f]{32}))?");

    /** One save that could be brought over: a backup, or a game's folder in a saves folder */
    public static final class One {
        final File dir;
        public final long time;       // when it was made, or last changed
        public final int files, made;
        public final long bytes;
        public final String from;     // the saves folder a backup came from when nothing tells the app
        final String user, who;
        final SaveStore.Manifest manifest;   // null for a saves folder until it is compared
        One(File dir, long time, int files, long bytes, int made, String from, String user, String who, SaveStore.Manifest m) {
            this.dir = dir; this.time = time; this.files = files; this.bytes = bytes; this.made = made; this.from = from; this.user = user; this.who = who; manifest = m;
        }
        public String size() { return SaveStore.size(bytes); }
    }

    /** A game's save of one player: what there is, newest first, and the one that is chosen */
    public static final class Row {
        public final String id, uid, who;   // who: the name the backup recorded, "" when none did
        public String name;
        public boolean inLibrary;
        public final List<One> all = new ArrayList<>();
        public int pick = -1;               // -1: none by itself (only Skewer's own backups)
        public boolean ticked, same;        // same: Skewer has this very save already
        Row(String id, String uid, String who) { this.id = id; this.uid = uid; this.who = who; }
        /** The game, and whose save it is when it is not the first player's */
        public String label() { return Users.FIRST.equals(uid) ? name : name + ", " + (who.isEmpty() ? "another player" : who); }
        public One chosen() { return pick < 0 || pick >= all.size() ? null : all.get(pick); }
    }

    public static final class Found {
        public boolean live;                // the saves of a saves folder, not backups
        public File folder;                 // the picked folder, null for the folders Skewer knows
        public final List<Row> rows = new ArrayList<>();
    }

    /** What there is. folder: a picked one, null: the game and build folders; names: the library's games by title ID */
    public static Found look(Context c, File folder, Map<String, String> names) {
        Found out = new Found();
        out.folder = folder;
        LinkedHashSet<File> places = new LinkedHashSet<>();
        if (folder != null) {
            places.add(new File(folder, BACKUPS));
            places.add(folder);
            if (folder.getParentFile() != null && SavesFolder.idOf(folder.getName()) != null) places.add(folder.getParentFile());
        } else for (Collection<String> l : java.util.Arrays.asList(dev.peanuts.PeanutsPrefs.buildDirs(c), dev.peanuts.PeanutsPrefs.gameDirs(c))) for (String d : l) {
            places.add(new File(d, BACKUPS));
            if (new File(d).getParentFile() != null) places.add(new File(new File(d).getParentFile(), BACKUPS));   // of files that lie in the folder itself (Prefs.backupsDir)
        }
        Map<String, Row> rows = new TreeMap<>();
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (File p : places) backups(c, p, rows, seen);
        if (rows.isEmpty() && folder != null) { live(folder, rows); out.live = !rows.isEmpty(); }
        Map<String, String> profiles = new java.util.HashMap<>();
        for (Row r : rows.values()) {
            r.all.sort((a, b) -> Long.compare(b.time, a.time));
            r.name = names.get(r.id);
            r.inLibrary = r.name != null;
            if (r.name == null) {
                if (profiles.isEmpty()) for (Profile p : Profile.all()) profiles.put(p.titleId.toUpperCase(Locale.ROOT), p.name);
                r.name = profiles.getOrDefault(r.id, r.id);
            }
            for (int i = 0; i < r.all.size() && r.pick < 0; i++) if (r.all.get(i).made != SKEWER) r.pick = i;
            compare(c, r);
            out.rows.add(r);
        }
        out.rows.sort(java.util.Comparator.comparing((Row r) -> r.name, String.CASE_INSENSITIVE_ORDER).thenComparing(r -> !Users.FIRST.equals(r.uid)));
        return out;
    }

    private static void backups(Context c, File place, Map<String, Row> rows, LinkedHashSet<String> seen) {
        File[] games = place.listFiles(f -> f.isDirectory() && SavesFolder.idOf(f.getName()) != null);
        if (games == null) return;
        for (File g : games) {
            String id = SavesFolder.idOf(g.getName());
            for (SaveStore.Backup b : SaveStore.list(g)) {
                if (b.files == 0 || !seen.add(canon(b.dir))) continue;
                SaveStore.Manifest m;
                try { m = SaveStore.readManifest(new File(g, b.name + SaveStore.MANIFEST)); } catch (IOException | RuntimeException e) { continue; }
                File from = b.source.isEmpty() ? null : new File(b.source);
                int made = madeBy(c, b.source);
                row(rows, id, b.user, b.who).all.add(new One(b.dir, time(b.name, b.dir), b.files, b.bytes, made, made == UNKNOWN && from != null && from.getParent() != null ? from.getParent() : "", b.user, b.who, m));
            }
        }
    }

    private static void live(File folder, Map<String, Row> rows) {
        File[] l = folder.listFiles(File::isDirectory);
        if (l == null) return;
        for (File d : l) {
            Matcher m = LIVE.matcher(d.getName());
            if (!m.matches() || SavesFolder.holdsGameFiles(d)) continue;
            long[] s = new long[3];   // files, bytes, the newest change
            for (File p : SaveStore.parts(d).values()) sum(p, s);
            if (s[0] == 0) continue;
            String uid = SaveStore.userOf(d);
            row(rows, m.group(1).toUpperCase(Locale.ROOT), uid, "").all.add(new One(d, s[2], (int) s[0], s[1], PEANUTS, "", uid, "", null));
        }
    }

    private static Row row(Map<String, Row> rows, String id, String uid, String who) {
        Row r = rows.get(id + uid);
        if (r == null) rows.put(id + uid, r = new Row(id, uid, who));
        return r;
    }

    /** The app a backup is from, by the folder its save lay in: an app's own storage names it, and so does Skewer's own saves folder; any other folder does not */
    static int madeBy(Context c, String source) {
        if (source.contains("/dev.nxnative.android")) return PEANUTS;
        if (source.contains("/" + c.getPackageName() + "/")) return SKEWER;
        String mine = dev.peanuts.PeanutsPrefs.saveDir(c);
        if (mine != null && !source.isEmpty() && SaveStore.inside(new File(source), new File(mine))) return SKEWER;
        return source.matches("(?i).*/hearth/saves/skewer/[^/]+/?") ? SKEWER : UNKNOWN;
    }

    private static final String STAMP = "yyyyMMdd-HHmmss";
    private static long time(String name, File dir) {
        Date d = name.length() < STAMP.length() ? null : new SimpleDateFormat(STAMP, Locale.ROOT).parse(name.substring(0, STAMP.length()), new ParsePosition(0));
        return d != null ? d.getTime() : dir.lastModified();
    }
    /** "28 Dec 2026, 00:12", or "12:12 am" where the phone has 12 hours */
    public static String when(android.content.Context c, long t) { return new SimpleDateFormat("d MMM yyyy, ", Locale.US).format(new Date(t)) + android.text.format.DateFormat.getTimeFormat(c).format(new Date(t)); }

    private static void sum(File f, long[] s) {
        File[] l = f.listFiles();
        if (l == null) return;
        for (File x : l) {
            if (x.isDirectory()) { sum(x, s); continue; }
            s[0]++; s[1] += x.length(); s[2] = Math.max(s[2], x.lastModified());
        }
    }
    private static String canon(File f) { try { return f.getCanonicalPath(); } catch (IOException e) { return f.getAbsolutePath(); } }

    // ---- What Skewer has ----

    /** A game's save folder here, the first player's */
    private static File base(Context c, String id) {
        for (Game g : Game.load(c)) if (g.titleId.equalsIgnoreCase(id)) return Folders.save(c, g);
        return Folders.save(c, id, new File(c.getFilesDir(), "none").getPath());
    }
    private static File target(Context c, String id, String uid) { return Users.saveDir(base(c, id), uid); }

    /** The players here: {uid, name} */
    public static List<String[]> players(Context c) {
        List<String[]> l = new ArrayList<>();
        for (Users.User u : Users.list(c)) l.add(new String[] {u.uid, u.name});
        return l;
    }
    public static boolean player(Context c, String uid) { for (Users.User u : Users.list(c)) if (u.uid.equals(uid)) return true; return false; }

    /** Whether this player has a save of the game */
    public static boolean has(Context c, String id, String uid) {
        File t = target(c, id, uid);
        return SaveStore.hasFiles(t) || !SaveStore.accountOnly(t) && SaveStore.hasFiles(SaveStore.device(t));
    }
    /** When that save was changed last */
    public static long changed(Context c, String id, String uid) {
        long[] s = new long[3];
        File t = target(c, id, uid);
        sum(t, s);
        if (!SaveStore.accountOnly(t)) sum(SaveStore.device(t), s);
        return s[2];
    }

    /** Whether the player's save here is the very same as this one */
    static boolean same(Context c, String id, String uid, One o) {
        if (!has(c, id, uid)) return false;
        try {
            File t = target(c, id, uid);
            SaveStore.Manifest a = o.manifest != null ? o.manifest : SaveStore.scanParts(SaveStore.parts(o.dir));
            SaveStore.Manifest main = a.layout < 2 ? a : a.sub(SaveStore.MAIN);
            if (main.diff(t.isDirectory() ? SaveStore.scan(t) : new SaveStore.Manifest(), true) != null) return false;
            if (SaveStore.accountOnly(t) || a.layout < 2 || !a.entries.containsKey(SaveStore.DEVICE)) return true;
            File dev = SaveStore.device(t);
            return a.sub(SaveStore.DEVICE).diff(dev.isDirectory() ? SaveStore.scan(dev) : new SaveStore.Manifest(), true) == null;
        } catch (IOException | RuntimeException e) { return false; }
    }

    /** After another one was chosen: whether it is here already, and with that whether it is ticked */
    public static void compare(Context c, Row r) {
        One o = r.chosen();
        r.same = o != null && player(c, r.uid) && same(c, r.id, r.uid, o);
        r.ticked = o != null && !r.same;
    }
    /** Whether bringing this one over would replace a different save of that player */
    public static boolean differs(Context c, Row r, String uid) { return has(c, r.id, uid) && !same(c, r.id, uid, r.chosen()); }
    public static boolean sameFor(Context c, Row r, String uid) { return same(c, r.id, uid, r.chosen()); }

    // ---- The copy ----

    /** Why nothing can be brought over now, null when it can: the saves folder that is set is out of reach */
    public static String blocked(Context c) {
        String dir = dev.peanuts.PeanutsPrefs.saveDir(c);
        return dir != null && DefaultSaves.unreachable(c, dir) != null ? "Your saves folder can\u2019t be reached now, so nothing was copied." : null;
    }

    /** Brings the row's chosen save over to this player; null when it is there and checked, else why not, in a few words. Not on the main thread */
    public static String bring(Context c, Row r, String uid) {
        One o = r.chosen();
        if (o == null) return "Nothing was chosen";
        File base = base(c, r.id), to = Users.saveDir(base, uid);
        if (o.manifest == null) {
            // the other app's game may be writing it: its lock is only looked at, never made there
            if (SaveStore.lockFile(o.dir).exists() && SaveStore.inUse(o.dir)) return "The game is running in Peanuts";
            if (SaveStore.pending(o.dir)) return "Start it once in Peanuts, its last save is unfinished";
        }
        try {
            SaveStore.Lock l = SaveStore.same(base, to) ? null : SaveStore.lock(base);   // as UserSaves.locked: no other player's save changes while the game runs
            try { SaveStore.restore(o.dir, to, SaveZip.appBackups(AppStorage.root(c), r.id), SaveUi.stamp()); }
            finally { if (l != null) l.close(); }
            return null;
        } catch (IOException | RuntimeException e) {
            android.util.Log.w("nxnative", "[RED] a save of " + r.id + " was not brought over: " + e);
            String m = String.valueOf(e.getMessage());
            return m.contains("in use") ? "The game is running" : m.contains("damaged") ? "This backup is damaged" : m.contains("device save") ? "This backup is not complete" : m.contains("overlap") ? "It is this save already" : "It couldn\u2019t be copied";
        }
    }
}
