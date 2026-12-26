package dev.peanuts.ui;

import android.app.Activity;
import android.view.View;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import app.hearth.skewer.ui.PageItem;
import dev.peanuts.app.SkewerPort;
import dev.peanuts.build.NspDirect;

/**
 * Settings, Building, Free up space: the copies Peanuts lists there (LibrarySettings.freeUpSpace, the same rules for which may go), to tick several and delete them together after one
 * question; and the builds of games no longer in the library, by Peanuts' own Storage. Nothing is ticked at first.
 */
public final class SkewerSpace {
    private static final class One { LibraryScanner.Title t; File f; boolean on, going; String name() { return t.name.isEmpty() ? t.titleId : t.name; } }

    private final Activity a;
    private final List<One> all = new ArrayList<>();
    private SkewerPort.OldBuilds old;
    private boolean oldOn, oldGoing;

    public SkewerSpace(Activity a) {
        this.a = a;
        Set<String> direct = new HashSet<>();
        for (LibraryScanner.Title t : Library.titlesNow()) if (t.base != null && t.base.isDirect()) direct.addAll(NspDirect.referencedFiles(t.base.file));
        for (LibraryScanner.Title t : Library.titlesNow()) {
            if (t.status != LibraryScanner.Status.READY || t.base == null || !t.base.isNup() || !t.base.file.isFile() || t.base.file.length() == 0) continue;
            for (LibraryScanner.Source s : t.originals) if (s.file.isFile() && !direct.contains(NspDirect.canon(s.file))) { One o = new One(); o.t = t; o.f = s.file; all.add(o); }
        }
        SkewerPort.oldBuilds(a, o -> old = o);
    }

    private static String gb(long n) { return String.format(Locale.ROOT, "%.1f GB", n / 1e9); }

    public List<PageItem> items() {
        View v = a.getWindow().getDecorView();
        List<PageItem> out = new ArrayList<>();
        long sum = 0, on = 0;
        boolean any = false;
        for (One o : all) { sum += o.f.length(); if (o.on && !o.going) { on += o.f.length(); any = true; } }
        if (old != null) { sum += old.bytes; if (oldOn && !oldGoing) { on += old.bytes; any = true; } }
        out.add(new PageItem(PageItem.TEXT, "all:" + (sum == 0 ? "" : gb(sum) + " can go"), "", v));
        if (sum > 0) out.add(new PageItem(PageItem.TEXT, "now:" + gb(on), "", v));
        if (all.isEmpty() && old == null) out.add(new PageItem(PageItem.TEXT, "Nothing to free. No built game still has your copy in your folders, or Skewer is still looking.", "", v));
        for (One o : all) {
            PageItem r = new PageItem(PageItem.ROW, o.name(), o.going ? "Deleting\u2026" : "Your copy, already built", v);
            r.on = o.on; r.value = gb(o.f.length()); r.enabled = !o.going; r.act = () -> { if (!o.going) o.on = !o.on; };
            r.help = o.f.getName();
            out.add(r);
        }
        if (old != null) {
            PageItem r = new PageItem(PageItem.ROW, "Old builds", oldGoing ? "Deleting\u2026" : old.count == 1 ? "1 of a game not in your library" : old.count + " of games not in your library", v);
            r.on = oldOn; r.value = gb(old.bytes); r.enabled = !oldGoing; r.act = () -> { if (!oldGoing) oldOn = !oldOn; };
            out.add(r);
        }
        PageItem b = new PageItem(PageItem.BUTTON, "Delete\u2026", "", v);
        b.enabled = any; b.act = this::ask;
        if (sum > 0) out.add(b);
        return out;
    }

    private void ask() {
        List<One> go = new ArrayList<>();
        StringBuilder s = new StringBuilder();
        for (One o : all) if (o.on && !o.going) { go.add(o); s.append(s.length() == 0 ? "" : ", ").append(o.f.getName()).append(" (").append(gb(o.f.length())).append(")"); }
        boolean builds = old != null && oldOn && !oldGoing;
        if (go.isEmpty() && !builds) return;
        String copies = go.isEmpty() ? "" : s + ". " + (go.size() == 1 ? go.get(0).name() + " keeps" : "The games keep") + " playing from " + (go.size() == 1 ? "its build, with its" : "their builds, with their")
                + " saves. To add a later update you need " + (go.size() == 1 ? "this file" : "these files") + " again.";
        String rest = !builds ? "" : (copies.isEmpty() ? "" : "\n\n") + "Old builds: " + old.names + ". Such a game is built again if you add it. Saves stay.";
        String title = go.isEmpty() ? "Delete the old builds?" : builds ? "Delete these?" : go.size() == 1 ? "Delete your copy?" : "Delete " + go.size() + " copies?";
        PUi.confirmDanger(a, title, copies + rest + "\n\nThis can't be undone.", "Delete", () -> {
            for (One o : go) o.going = true;
            if (builds) oldGoing = true;
            SkewerPort.OldBuilds packs = builds ? old : null;
            new Thread(() -> {
                long freed = 0;
                List<One> gone = new ArrayList<>();
                List<String> bad = new ArrayList<>();
                for (One o : go) {
                    LibraryScanner.icon(a, o.t);   // the icon with the .nup first, while its source is still there (as LibrarySettings.freeUpSpace)
                    long n = o.f.length();
                    if (o.f.isFile() && o.t.base.file.isFile() && o.t.base.file.length() > 0 && o.f.delete()) { freed += n; gone.add(o); } else bad.add(o.f.getName());   // the build checked again just before
                }
                if (packs != null) { freed += packs.delete(); bad.addAll(packs.problems); }
                long f = freed;
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    all.removeAll(gone);
                    for (One o : go) { o.going = false; o.on = false; }
                    if (packs != null) { old = null; oldGoing = oldOn = false; SkewerPort.oldBuilds(a, o -> old = o); }
                    if (bad.isEmpty()) Toasts.makeText(a, gb(f) + " freed", android.widget.Toast.LENGTH_LONG).show();
                    else PUi.explain(a, "Not everything was deleted", gb(f) + " freed.", String.join("\n", bad)).setPositiveButton("OK", null).show();
                    Library.rescan(a);
                });
            }, "skewer-space").start();
        });
    }
}
