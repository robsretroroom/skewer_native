package dev.peanuts.ui;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.hearth.skewer.ui.PageItem;

/**
 * Peanuts' pages of rows as data for Skewer's own page (app.hearth.skewer.ui.RowsPage): the hidden page stays the one that knows the settings; this reads its
 * headings, rows, switches, sliders, buttons and lines, and a press here is a press there. So a row Peanuts adds later shows up by itself.
 */
final class SkewerMirror {
    private SkewerMirror() {}

    /** The page's items from its first child on, without its header (skip children) */
    static List<PageItem> read(ViewGroup page, int skip) {
        List<PageItem> out = new ArrayList<>();
        for (int i = skip; i < page.getChildCount(); i++) walk(page.getChildAt(i), out);
        for (int i = out.size() - 1; i >= 0; i--) if (out.get(i).kind == PageItem.HEAD && (i == out.size() - 1 || out.get(i + 1).kind == PageItem.HEAD)) out.remove(i);   // a heading over nothing
        return out;
    }

    /** Settings, Second screen: its rows start after Peanuts' picture of the screens */
    static int firstHeading(ViewGroup page) {
        for (int i = 2; i < page.getChildCount(); i++) if (page.getChildAt(i) instanceof TextView && page.getChildAt(i).isAccessibilityHeading()) return i;
        return 2;
    }

    private static void walk(View v, List<PageItem> out) {
        if (v == null || v.getVisibility() != View.VISIBLE) return;
        if (v instanceof SeekBar) { slider((SeekBar) v, null, out); return; }
        if (v instanceof android.widget.ProgressBar) { android.widget.ProgressBar b = (android.widget.ProgressBar) v; PageItem p = new PageItem(PageItem.PROGRESS, "", "", v); p.at = b.isIndeterminate() || b.getMax() <= 0 ? -1 : b.getProgress() / (float) b.getMax(); p.does = false; out.add(p); return; }
        if (drawing(v)) { if (v.getWidth() > 0 && v.getHeight() > 0) { PageItem p = new PageItem(PageItem.PICTURE, words(v.getContentDescription()), "", v); p.does = false; out.add(p); } return; }
        if (v instanceof EditText) {
            EditText e = (EditText) v;
            String hint = words(e.getHint()), name = words(e.getContentDescription());
            boolean lines = (e.getInputType() & android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
            if (name.isEmpty() && lines && hint.indexOf(": ") > 0) { name = hint.substring(0, hint.indexOf(": ")); hint = hint.substring(name.length() + 2); hint = hint.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + hint.substring(1); }   // "Notes: what you did"
            PageItem p = new PageItem(PageItem.FIELD, name.isEmpty() ? hint.isEmpty() ? "Text" : hint : name, lines ? e.getText().toString() : words(e.getText()), v);
            if (lines) p.example = hint;
            out.add(p);
            return;
        }
        if (v instanceof CompoundButton) { CompoundButton b = (CompoundButton) v; if (!words(b.getText()).isEmpty()) {
                String[] two = b.getText().toString().split("\n", 2);   // a choice and its line
                PageItem p = new PageItem(PageItem.ROW, words(two[0]), two.length > 1 ? words(two[1]) : "", v);
                if (b instanceof android.widget.RadioButton) p.picked = b.isChecked(); else p.on = b.isChecked();
                out.add(p);
            } return; }
        if (v instanceof TextView) {
            String s = words(((TextView) v).getText());
            if (s.isEmpty()) return;
            if (((TextView) v).isAccessibilityHeading() && v.hasOnClickListeners() && v.isFocusable()) { PageItem p = new PageItem(PageItem.ROW, s.replaceFirst("^[\u25B8\u25BE] ", ""), "", v); p.opens = true; out.add(p); }   // a heading that folds
            else if (((TextView) v).isAccessibilityHeading()) out.add(new PageItem(PageItem.HEAD, s, "", v));
            else if (v.hasOnClickListeners() && v.isFocusable()) { PageItem p = new PageItem(PageItem.BUTTON, s, "", v); p.lit = v.isSelected(); p.enabled = v.isEnabled(); out.add(p); }
            else out.add(new PageItem(PageItem.TEXT, s, "", v));
            return;
        }
        if (v instanceof ImageView) { if (v.hasOnClickListeners() && v.getContentDescription() != null) out.add(new PageItem(PageItem.BUTTON, words(v.getContentDescription()), "", v)); return; }
        if (!(v instanceof ViewGroup)) {
            if (v.hasOnClickListeners() && v.getContentDescription() != null) { PageItem p = new PageItem(PageItem.BUTTON, words(v.getContentDescription()), "", v); p.lit = v.isSelected(); p.tint = tone(p.title); out.add(p); }
            return;
        }
        ViewGroup g = (ViewGroup) v;
        if (g.hasOnClickListeners() || SettingsPage.title(g) != null) { row(g, out); return; }
        for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out);
    }

    /** The background colours of a player's picture, by their names */
    private static int tone(String name) {
        for (int i = 0; i < dev.peanuts.users.UserPictures.BACKGROUND_NAMES.length; i++) if (dev.peanuts.users.UserPictures.BACKGROUND_NAMES[i].equals(name)) return dev.peanuts.users.UserPictures.BACKGROUNDS[i] | 0xFF000000;
        return 0;
    }

    /** A view that draws something of its own (a controller, a Mii, a preview), not one that is only a line, a gap or the moving background */
    private static boolean drawing(View v) {
        if (v instanceof ViewGroup || v instanceof TextView || v instanceof ImageView) return false;
        String n = v.getClass().getName();
        return n.startsWith("dev.peanuts") && !n.contains("Background") && !n.contains("Star") && !n.contains("Divider");
    }

    /** One entry of a dialog's list, as Android's adapter draws it */
    static PageItem entry(View v, android.widget.ListView l, int i) {
        List<String> say = new ArrayList<>();
        look(v, say, new Found(), v);
        if (v instanceof TextView && ((TextView) v).getText().toString().indexOf('\n') > 0) { say.clear(); for (String s : ((TextView) v).getText().toString().split("\n", 2)) say.add(words(s)); }   // a choice and its line
        if (v instanceof TextView && say.isEmpty()) say.add(words(((TextView) v).getText()));
        PageItem p = new PageItem(PageItem.ROW, say.isEmpty() ? "" : say.remove(0), TextUtils.join(" \u00B7 ", say), v);
        p.enabled = l.getAdapter().isEnabled(i);
        p.act = () -> l.performItemClick(v, i, l.getAdapter().getItemId(i));
        return p;
    }

    private static void row(ViewGroup g, List<PageItem> out) {
        List<String> say = new ArrayList<>();
        Found f = new Found();
        hidden = g.getContext() instanceof dev.peanuts.app.ReadinessActivity;   // its details are folded in until a press
        look(g, say, f, g);
        hidden = false;
        String mark = say.isEmpty() ? "" : say.get(0);
        boolean marked = mark.length() == 1 && "\u2713!\u2715i".contains(mark);
        if (marked) say.remove(0);
        String own = SettingsPage.title(g), title = own != null && !own.isEmpty() ? own : say.isEmpty() ? words(g.getContentDescription()) : say.get(0);
        if (title.isEmpty()) return;
        say.remove(title);
        PageItem p = new PageItem(PageItem.ROW, title, TextUtils.join(" \u00B7 ", say), g);
        p.picture = f.picture;
        if (title.equals("App update")) p.loads = SkewerBridge.updateAt();
        else if (f.loads != null && p.line.startsWith("Downloading ")) p.loads = f.loads;   // a kit that comes; kits that are counted are no download
        List<PageItem> mii = dev.peanuts.mii.SkewerMiis.acts(g);
        if (!mii.isEmpty()) p.acts = mii;
        p.enabled = g.isEnabled();
        p.opens = f.toggle == null && g.hasOnClickListeners();
        p.does = g.hasOnClickListeners() || f.toggle != null;
        p.lit = marked ? mark.equals("\u2713") || mark.equals("i") : g.isSelected();
        if (f.toggle != null) { p.on = f.toggle.isChecked(); p.flip = f.toggle.isClickable() ? f.toggle : null; p.enabled = p.enabled && f.toggle.isEnabled(); }
        if (f.toggle == null && (title.equals("Bottom screen") || title.equals("Swap screens"))) { p.on = p.line.startsWith("On"); p.opens = false; }   // Peanuts' rows that say On or Off and turn with a press: switches here
        SettingsHelp.Help h = SettingsHelp.of(title);
        String game = GameHelp.of(title);
        p.help = game != null && GamePage.again() != null ? game : h != null ? h.text : game;
        out.add(p);
        for (View b : f.buttons) out.add(new PageItem(PageItem.BUTTON, words(b instanceof TextView && !words(((TextView) b).getText()).isEmpty() ? ((TextView) b).getText() : b.getContentDescription()), title, b));
        if (f.bar != null) slider(f.bar, title, out);
    }

    private static void slider(SeekBar b, String of, List<PageItem> out) {
        PageItem p = new PageItem(PageItem.SLIDER, of != null ? of : b.getContentDescription() != null ? words(b.getContentDescription()) : "Value", "", b);
        p.at = b.getMax() == 0 ? 0 : b.getProgress() / (float) b.getMax();
        out.add(p);
    }

    private static final class Found { Bitmap picture; CompoundButton toggle; SeekBar bar; Float loads; final List<View> buttons = new ArrayList<>(); }

    private static boolean hidden;
    private static void look(View v, List<String> say, Found f, View top) {
        if (v.getVisibility() != View.VISIBLE && !hidden) return;
        if (v instanceof SeekBar) { f.bar = (SeekBar) v; return; }
        if (v instanceof android.widget.ProgressBar) { android.widget.ProgressBar b = (android.widget.ProgressBar) v; f.loads = b.isIndeterminate() || b.getMax() <= 0 ? -1f : b.getProgress() / (float) b.getMax(); return; }
        if (v instanceof android.widget.CheckedTextView) { String s = words(((TextView) v).getText()); if (!s.isEmpty()) say.add(s); return; }
        if (v instanceof CompoundButton && !(v instanceof CheckBox && !words(((CheckBox) v).getText()).isEmpty())) { f.toggle = (CompoundButton) v; return; }
        if (v != top && v.hasOnClickListeners() && v.isFocusable()) { f.buttons.add(v); return; }   // a button inside a row stands under it
        if (v instanceof TextView) {
            String s = words(((TextView) v).getText());
            if (s.isEmpty() || v.getImportantForAccessibility() == View.IMPORTANT_FOR_ACCESSIBILITY_NO && s.codePointCount(0, s.length()) <= 2) return;   // a row's own little tile
            if (!say.contains(s)) say.add(s);
        } else if (v instanceof ImageView) {
            if (((ImageView) v).getDrawable() instanceof BitmapDrawable && f.picture == null) f.picture = ((BitmapDrawable) ((ImageView) v).getDrawable()).getBitmap();
        } else if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) look(((ViewGroup) v).getChildAt(i), say, f, top);
    }

    /** The words a view shows, in their order */
    static List<String> texts(View v) { List<String> l = new ArrayList<>(); look(v, l, new Found(), v); return l; }

    static String words(CharSequence s) { return s == null ? "" : s.toString().replace('\n', ' ').trim(); }
}
