package dev.peanuts.mii;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.View;

import java.util.Arrays;
import java.util.function.Consumer;

import app.hearth.skewer.ui.MiiDo;

/** The Mii that Peanuts' editor has open, for Skewer's page: every change, Undo, Random, the name and the saving are the editor's own. */
public final class SkewerMiiEdit implements MiiDo {
    private final MiiEditor e;

    public SkewerMiiEdit(Activity a) { e = (MiiEditor) a; }

    /** Skewer's page lies over the editor, so its own pictures need not be made */
    static boolean here() { return true; }

    @Override public int get(String field) { return e.m.get(field); }
    @Override public int least(String field) { return MiiStore.field(field).min; }
    @Override public int most(String field) { return MiiStore.field(field).max; }
    @Override public void set(String field, int value) { MiiStore.Field f = MiiStore.field(field); e.change(field, Math.max(f.min, Math.min(f.max, value)), true); }
    @Override public String name() { return e.m.name; }
    @Override public boolean isNew() { return e.index < 0; }
    @Override public boolean canUndo() { return !e.undo.isEmpty(); }
    @Override public void undo() { e.undo(); }
    @Override public void random() { e.random(); }
    @Override public void save() { e.done(); }
    @Override public void leave() { e.leave(); }
    @Override public void rename() { e.rename(); }
    @Override public void back(String[] fields) { e.reset(fields); }
    @Override public boolean parts() { return e.parts; }
    @Override public int stamp() { return Arrays.hashCode(MiiStore.charInfo(e.m)) * 31 + e.undo.size(); }
    @Override public int[] first(String field) { return MiiEditor.classic(field); }
    @Override public int rgb(int palette, int k) { return 0xff000000 | (palette == MiiEditor.COMMON ? MiiLook.common(k) : palette == MiiEditor.SKIN ? MiiLook.skin(k) : MiiLook.favorite(k)); }

    @Override public View look() {
        MiiView v = new MiiView(e);
        if (e.mode != 2) e.preview = v;   // the right stick turns this one; with a second screen, the large one there
        v.show(e.m);
        return v;
    }
    @Override public void show(View v) { ((MiiView) v).show(e.m); }

    /** This Mii with another style, as the editor's own pictures */
    @Override public void picture(String field, int k, float zoom, int px, Consumer<Bitmap> done) {
        MiiStore.Mii v = e.m.copy(e.m.name);
        v.set(field, k);
        if (field.equals("mole_type") && k == 1) v.set("mole_scale", Math.max(4, v.get("mole_scale")));
        String key = field + ":" + k + ":" + v.v.hashCode();
        Bitmap b = e.tiles.get(key);
        if (b != null) { done.accept(b); return; }
        MiiGl.get(e).picture(v, px, 0, zoom, bmp -> { if (bmp != null) { e.tiles.put(key, bmp); done.accept(bmp); } });
    }
}
