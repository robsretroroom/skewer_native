package dev.peanuts.amiibo;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.View;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import app.hearth.skewer.ui.Figure;
import app.hearth.skewer.ui.FiguresFacts;
import app.hearth.skewer.ui.PageItem;

/** The amiibo of a game for Skewer's page: the same lists, switch, search, import and questions as Peanuts' own area, which stays behind it. */
public final class SkewerAmiibo extends FiguresFacts {
    private final Activity a;
    private final String id, game;

    private SkewerAmiibo(Activity a) { this.a = a; id = AmiiboPage.titleId; game = AmiiboPage.game; }

    /** The area of the game Peanuts has open now */
    public static void open(Activity a) { FiguresFacts.setNow(AmiiboPage.owner == a && AmiiboPage.titleId != null ? new SkewerAmiibo(a) : null); }

    @Override public int version() { return AmiiboPage.version; }
    @Override public String game() { return game; }
    @Override public boolean on() { return AmiiboSwitch.on(a, id); }
    @Override public void turn(boolean on) { AmiiboSwitch.game(a, id, on); AmiiboPage.version++; }
    @Override public void bring() { AmiiboPage.importSheet(a); }

    private Figure own(AmiiboDb db, AmiiboStore.Own o) { return new Figure("own:" + o.key, o.id, db.get(o.id).title(), games(db, o.id), true); }
    private Figure any(AmiiboDb db, AmiiboDb.Amiibo x) { return new Figure("id:" + x.id, x.id, x.title(), games(db, x.id), false); }
    private static String games(AmiiboDb db, String id) {
        Set<String> s = new HashSet<>();
        for (String t : db.titles(id)) if (db.gameName(t) != null) s.add(db.gameName(t));
        return s.isEmpty() ? "" : s.size() == 1 ? "In 1 game" : "In " + s.size() + " games";
    }

    @Override public List<Figure> yours() {
        AmiiboDb db = AmiiboStand.db(a);
        List<Figure> out = new ArrayList<>();
        for (AmiiboStore.Own o : AmiiboStore.forGame(AmiiboStore.list(a.getFilesDir()), id, AmiiboPage.ids(db.fitting(id)))) out.add(own(db, o));
        return out;
    }

    @Override public int all() { return AmiiboStore.list(a.getFilesDir()).size(); }

    @Override public List<Figure> fit() {
        AmiiboDb db = AmiiboStand.db(a);
        List<AmiiboDb.Amiibo> fit = db.fitting(id);
        Set<String> mine = new HashSet<>();
        for (AmiiboStore.Own o : AmiiboStore.forGame(AmiiboStore.list(a.getFilesDir()), id, AmiiboPage.ids(fit))) mine.add(o.id);
        List<Figure> out = new ArrayList<>();
        for (AmiiboDb.Amiibo x : fit) if (!mine.contains(x.id)) out.add(any(db, x));
        return out;
    }

    @Override public List<Figure> find(String words) {
        AmiiboDb db = AmiiboStand.db(a);
        String q = words.toLowerCase(Locale.ROOT);
        List<Figure> out = new ArrayList<>();
        for (AmiiboStore.Own o : AmiiboStore.list(a.getFilesDir())) if (AmiiboPage.matches(db, db.get(o.id), q)) out.add(own(db, o));
        for (AmiiboDb.Amiibo x : db.all()) if (AmiiboPage.matches(db, x, q)) out.add(any(db, x));
        return out;
    }

    @Override public String about() {
        return (AmiiboSwitch.picturesOn(a) ? "Pictures and names come from AmiiboAPI." : "Names come from AmiiboAPI's list in the app. Pictures show once you turn them on in Settings, Saves.")
                + " Each game keeps its own data on an amiibo; nothing is written to a figure.";
    }

    @Override public void remove(Figure f) {
        AmiiboStore.Own o = AmiiboStore.find(a.getFilesDir(), f.key.substring(4));
        if (o != null) AmiiboPage.removeOwn(a, o, AmiiboStand.db(a).get(o.id));
    }

    @Override public void picture(String figure, int px, Consumer<Bitmap> done) { AmiiboPictures.load(a, figure, px, done); }

    /** One amiibo's page: what Peanuts says on it, in the same words; null when it has been removed meanwhile */
    @Override public List<PageItem> details(Figure f) {
        AmiiboDb db = AmiiboStand.db(a);
        AmiiboStore.Own own = f.own ? AmiiboStore.find(a.getFilesDir(), f.key.substring(4)) : null;
        if (f.own && own == null) return null;
        AmiiboDb.Amiibo x = db.get(f.id);
        View v = a.getWindow().getDecorView();
        List<PageItem> out = new ArrayList<>();
        String series = db.series(x), type = db.type(x);
        out.add(new PageItem(PageItem.TEXT, "name:" + x.title(), "", v));
        out.add(new PageItem(PageItem.TEXT, "kind:" + (series == null ? type == null ? "" : type : type == null ? series : series + " \u00B7 " + type), "", v));
        out.add(new PageItem(PageItem.TEXT, "figure:" + f.id, "", v));
        out.add(new PageItem(PageItem.HEAD, "In " + game, "", v));
        List<String> uses = db.usesIn(id, f.id);
        if (uses.isEmpty()) out.add(new PageItem(PageItem.TEXT, "AmiiboAPI lists no use of it in this game. The game may still take it.", "", v));
        for (String s : uses) out.add(new PageItem(PageItem.TEXT, s.endsWith(".") ? s : s + ".", "", v));
        out.add(new PageItem(PageItem.HEAD, "Game data on it", "", v));
        boolean has = own != null && AmiiboStore.hasData(own, id), keeps = db.keepsData(id, f.id), fromFile = own != null && !has && AmiiboStore.dumpData(own);
        String words = has ? game + " keeps its data on this amiibo."
                : fromFile ? "It came with game data from its file. " + game + " reads it when it shares that data, as on a console."
                : own == null ? (keeps ? game + " keeps data on an amiibo. It starts once you place this one." : game + " keeps no data on an amiibo.")
                : game + " keeps no data on this amiibo.";
        if (own != null && !has && !fromFile && own.encryptedDump())
            words += " Its file was encrypted, so game data on the figure stayed behind. A decrypted dump of it brings that data along.";
        out.add(new PageItem(PageItem.TEXT, words, "", v));
        if (own != null) {
            long[] p = AmiiboStore.placedIn(own, id);
            out.add(new PageItem(PageItem.HEAD, "Yours", "", v));
            out.add(new PageItem(PageItem.TEXT, (own.imported() ? "Imported from " + (own.file.isEmpty() ? "a file" : own.file) + "." : "Picked from the list.")
                    + (p[0] == 0 ? " Not placed in this game yet." : " Placed " + (p[0] == 1 ? "once" : p[0] + " times") + " in this game, last on " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(p[1])) + "."), "", v));
        }
        List<String> others = new ArrayList<>();
        for (String t : db.titles(f.id)) if (!t.equalsIgnoreCase(id) && db.gameName(t) != null && !others.contains(db.gameName(t))) others.add(db.gameName(t));
        if (!others.isEmpty()) { out.add(new PageItem(PageItem.HEAD, "Also used by", "", v)); out.add(new PageItem(PageItem.TEXT, String.join(", ", others) + ".", "", v)); }
        if (own != null) {
            AmiiboStore.Own o = own;
            PageItem reset = new PageItem(PageItem.BUTTON, "Reset game data", "", v), gone = new PageItem(PageItem.BUTTON, "Remove from yours", "", v);
            reset.enabled = has; reset.act = () -> { if (has) AmiiboPage.resetData(a, o); };
            gone.act = () -> AmiiboPage.removeOwn(a, o, x);
            out.add(reset); out.add(gone);
        }
        return out;
    }
}
