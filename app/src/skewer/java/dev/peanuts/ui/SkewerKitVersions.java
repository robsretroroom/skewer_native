package dev.peanuts.ui;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.hearth.skewer.ui.PageItem;
import dev.peanuts.build.KitNotes;
import dev.peanuts.build.KitRun;

/** The versions of a build kit or a companion as a page of Skewer's: Peanuts' sheet (KitVersions) stays the one that knows them and does what is asked; this says them as rows. */
final class SkewerKitVersions {
    private SkewerKitVersions() {}

    /** The game's version, and for a kit its companion; asked once for each sheet, off the main thread */
    private static final class More { String game; KitShelf.Item companion; }
    private static final Map<KitVersions, More> MORE = new WeakHashMap<>();

    /** The sheet a dialog's content belongs to, null for any other dialog */
    static KitVersions in(View v) {
        if (v == null) return null;
        if (v.getTag() instanceof KitVersions) return (KitVersions) v.getTag();
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { KitVersions k = in(((ViewGroup) v).getChildAt(i)); if (k != null) return k; }
        return null;
    }

    private static More more(KitVersions k) {
        More m = MORE.get(k);
        if (m != null) return m;
        More n = new More();
        MORE.put(k, n);
        android.content.Context c = k.a.getApplicationContext();
        KitShelf.Item i = k.item;
        new Thread(() -> {
            String game = null; KitShelf.Item other = null;
            try {
                LibraryScanner.Title t = KitShelf.titleOf(c, i.titleId);
                game = KitShelf.gameVersion(t);
                if (!i.companion) {
                    Map<String, List<CompanionPort.Item>> all = KitShelf.catalog(false);
                    other = KitShelf.companionOf(c, all == null ? null : all.get(i.titleId), i.titleId, i.name, t);
                }
            } catch (RuntimeException e) { android.util.Log.w("skewer", "kit versions: " + e); }
            String g = game; KitShelf.Item o = other;
            k.a.runOnUiThread(() -> { n.game = g; n.companion = o; });
        }, "skewer-kit").start();
        return n;
    }

    private static PageItem item(int kind, String title, String line, View v) { return new PageItem(kind, title, line, v); }

    static List<PageItem> items(KitVersions k) {
        View v = k.a.getWindow().getDecorView();
        More more = more(k);
        List<PageItem> out = new ArrayList<>();
        out.add(item(PageItem.TEXT, "game:" + k.item.name, "", v));
        out.add(item(PageItem.TEXT, "part:" + (k.item.companion ? "companion" : "kit"), "", v));
        if (more.game != null) out.add(item(PageItem.TEXT, "version:" + more.game, "", v));
        if (k.entries == null) { PageItem p = item(PageItem.PROGRESS, "", "", v); p.at = -1; p.does = false; out.add(p); }
        else if (k.entries.isEmpty()) out.add(item(PageItem.TEXT, k.item.companion ? "No companion for this game yet." : "No build kit for this game yet.", "", v));
        else for (KitVersions.Entry e : k.entries) out.add(row(k, e, v));
        if (more.companion != null && more.companion.state != KitShelf.State.NONE) {
            KitShelf.Item c = more.companion;
            out.add(item(PageItem.HEAD, "Companion", "", v));
            PageItem r = item(PageItem.ROW, c.have != null ? "Companion " + KitShelf.number(c.have) : "Companion", c.have == null ? "Not on this device" : c.updates() && c.next != null ? c.next + " is there" : "For the second screen", v);
            r.value = c.have == null ? "Get" : c.updates() ? "Update" : "In use";
            r.mark = c.have != null && !c.updates();
            r.act = () -> KitVersions.open(k.a, c, null);
            r.opens = true;
            out.add(r);
        }
        PageItem f = item(PageItem.BUTTON, "From a file", "", v);
        f.act = () -> KitFile.pick(k.a, k.item.companion, k.item.titleId, () -> k.load(false));
        out.add(f);
        return out;
    }

    private static PageItem row(KitVersions k, KitVersions.Entry e, View v) {
        KitWork.Step s = KitWork.of(k.item.key());
        boolean busy = s != null && s.runs(), mine = s != null && s.version.equals(e.version);
        String day = e.date == null || e.date.isEmpty() ? null : KitsUi.day(e.date);
        String line = mine ? !s.runs() ? "Not downloaded. " + s.failed : s.waiting ? "Next in line" : s.checking ? "Checking it and putting it in place"
                : "Downloading" + (s.total > 0 ? ", " + dev.peanuts.build.BuildLogBundle.size(s.done) + " of " + dev.peanuts.build.BuildLogBundle.size(s.total) : "")
                : (e.says != null ? (e.primary ? "New, " + small(e.says.words()) : e.says.words()) : e.primary ? "New" : e.state.equals("In use") || e.state.isEmpty() ? day == null ? "On this device" : "From " + day : e.state)
                + (!e.usable && e.app != null && !e.app.isEmpty() ? " \u00B7 Needs app " + e.app : "");
        PageItem r = item(PageItem.ROW, KitShelf.number(e.version), line, v);
        r.mark = e.state.equals("In use") && !(mine && s.runs());
        r.value = mine && s.runs() ? s.waiting ? "Waits" : s.permille() / 10 + "%" : r.mark ? "In use" : e.action == null ? "" : e.action.startsWith("Go back") ? "Go back" : e.action.startsWith("Update") ? "Update" : e.action.startsWith("Switch") ? "Switch" : "Get";
        if (mine && s.runs() && !s.waiting && !s.checking) r.loads = s.total > 0 ? s.permille() / 1000f : -1f;
        r.opens = e.run != null;
        r.idle = e.run == null || busy;
        r.act = () -> { if (e.run != null && (KitWork.of(k.item.key()) == null || !KitWork.of(k.item.key()).runs())) e.run.run(); };
        int all = KitTests.count(e.runs), here = 0;
        if (e.me != null) for (List<KitRun> l : e.runs.values()) for (KitRun x : l) if (x.gpu.equals(e.me.gpu)) here++;
        r.help = all == 0 ? k.item.companion ? null : "Nobody has reported a run of kit " + KitShelf.number(e.version) + " yet."
                : "Kit " + KitShelf.number(e.version) + " was tried " + (all == 1 ? "once" : all + " times") + (here == 0 ? ", not yet with your chip." : all == here ? ", with your chip." : ", " + here + (here == 1 ? " time" : " times") + " with your chip.");
        PageItem news = item(PageItem.BUTTON, "What's new", KitShelf.number(e.version), v);
        news.act = () -> news(k, e);
        r.acts = Collections.singletonList(news);
        if (e.stages.size() > 1 || all > 0) {
            PageItem t = item(PageItem.BUTTON, "See the tests", KitShelf.number(e.version), v);
            t.act = () -> tests(k, e);
            r.beside = t;
        }
        return r;
    }

    private static String small(String s) { return s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1); }

    private static void tests(KitVersions k, KitVersions.Entry e) { KitTests.open(k.a, k.item.name, KitShelf.number(e.version), e.stages, e.runs, e.mine, e.me); }

    /** What a version changed, and the way to its tests on a screen held upright */
    private static void news(KitVersions k, KitVersions.Entry e) {
        Activity a = k.a;
        StringBuilder b = new StringBuilder();
        for (KitNotes.Note n : e.notes) b.append(b.length() == 0 ? "" : "\n\n").append(n.text);
        if (b.length() == 0 && e.text != null) for (GitHubText.Block x : GitHubText.parseRelease(e.text)) if (!x.text.trim().isEmpty() && x.kind != GitHubText.Kind.IMAGE) b.append(b.length() == 0 ? "" : "\n\n").append(x.text.trim());
        if (b.length() == 0) b.append("This version has no notes.");
        if (e.app != null && !e.app.isEmpty()) b.append("\n\nIt needs the app ").append(e.app).append(" or newer.");
        android.app.AlertDialog.Builder d = new Sheet(a).setTitle("What's new in " + KitShelf.number(e.version)).setMessage(b).setPositiveButton("Close", null);
        if (e.stages.size() > 1 || KitTests.count(e.runs) > 0) d.setNeutralButton("See the tests", (x, w) -> tests(k, e));
        d.show();
    }
}
