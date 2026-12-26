package dev.peanuts.ui;

import android.app.Activity;

import java.util.ArrayList;
import java.util.List;

import dev.peanuts.app.BuildConfig;
import dev.peanuts.update.Shown;
import dev.peanuts.update.Updates;

/** What changed: Skewer's versions with their notes, newest first, from its releases; without the internet the one that runs, whose notes Peanuts keeps. */
public final class SkewerChanges {
    private SkewerChanges() {}

    /** A version. [state]: "now" the one that runs, "new" a later one, "" one before */
    public static final class One {
        public final String version, state, day;
        /** {kind, text}: "head", "point", "text" */
        public final List<String[]> notes;
        public One(String version, String state, String day, List<String[]> notes) { this.version = version; this.state = state; this.day = day; this.notes = notes; }
    }

    private static List<One> known;   // read once while the app runs

    /** to: the versions, and what to say under them when they could not all be read (null: they are all there) */
    public interface Got { void got(List<One> all, String bad); }

    public static List<One> first() {
        if (known != null) return known;
        List<One> l = new ArrayList<>();
        l.add(new One(Shown.version(BuildConfig.VERSION_NAME), "now", "", new ArrayList<>()));
        return l;
    }

    public static void load(Activity a, Got to) {
        if (known != null) { to.got(known, null); return; }
        Updates.Source from = UpdatePage.source;
        new Thread(() -> {
            List<One> l = new ArrayList<>();
            boolean now = false;
            try {
                if (from != null) for (String[] r : from.all()) { now |= r[3].equals("now"); l.add(new One(r[0], r[3], day(r[1]), blocks(r[2]))); }
            } catch (java.io.IOException | RuntimeException e) { android.util.Log.w("skewer", "changes: " + e); }
            boolean there = !l.isEmpty(), own = now;
            a.runOnUiThread(() -> {
                if (a.isFinishing() || a.isDestroyed()) return;
                if (there && own) { known = l; to.got(l, null); return; }
                // the one that runs has no release, or nothing could be read: its notes as they were kept
                Updates.changelog(a, there ? null : from, (md, bad) -> {
                    List<One> all = new ArrayList<>();
                    int at = 0;
                    for (One o : l) { all.add(o); if (o.state.equals("new")) at = all.size(); }
                    all.add(at, new One(Shown.version(BuildConfig.VERSION_NAME), "now", "", blocks(md)));
                    to.got(all, there ? null : "The versions come from GitHub. Connect, then open this page again.");
                });
            });
        }, "skewer-changes").start();
    }

    private static String day(String iso) {
        try { return java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale.ENGLISH)); }
        catch (RuntimeException e) { return ""; }
    }

    static List<String[]> blocks(String md) {
        List<String[]> out = new ArrayList<>();
        if (md != null) add(out, GitHubText.parseRelease(md));
        return out;
    }

    private static void add(List<String[]> out, List<GitHubText.Block> l) {
        for (GitHubText.Block b : l) {
            String t = b.text == null ? "" : b.text.trim();
            boolean head = b.kind == GitHubText.Kind.HEADING || b.kind == GitHubText.Kind.DETAILS;
            if (b.kind != GitHubText.Kind.IMAGE && !t.isEmpty()) out.add(new String[] {head ? "head" : b.kind == GitHubText.Kind.BULLET ? "point" : "text", b.kind == GitHubText.Kind.NUMBER && b.label != null ? b.label + " " + t : b.kind == GitHubText.Kind.ROW ? t.replace("\t", " \u00B7 ") : t});
            if (b.inside != null) add(out, b.inside);
        }
    }
}
