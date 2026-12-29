package app.hearth.skewer;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import dev.peanuts.app.R;

/**
 * Firelight's focus on Peanuts' own views (PadFocus.watch): a row, a button or a tab is filled with the focus colour, its words and line icons turn to the
 * colour that reads on it, and a ring in the accent stands inside its edge. Large things (cards, covers, pictures) keep their look and get only the ring.
 * What a page writes in its own colours while the focus stands there (a value that changes) turns too, before it is drawn.
 */
public final class FireFocus {
    /** A view that draws something of its own on the focus */
    public interface Lit { void lit(boolean on); }
    /** A part of a row that draws itself in a colour it is given: the one that reads on the focus, 0 for its own */
    public interface Inked { void ink(int color); }

    private static final java.util.Set<View> RED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** "Stop the game" and the button that does it, red as Hearth's Power off (Paul's decision, for Skewer only): red with white words, on the focus a little brighter with a cream ring */
    public static void red(View v, float radiusPx) {
        RED.add(v);
        GradientDrawable g = new GradientDrawable();
        g.setColor(SkewerMenuLook.danger);
        g.setCornerRadius(radiusPx);
        int l = v.getPaddingLeft(), t = v.getPaddingTop(), e = v.getPaddingRight(), b = v.getPaddingBottom();
        v.setBackground(g);
        v.setPadding(l, t, e, b);
        white(v);
    }
    private static void white(View v) {
        if (v instanceof TextView) ((TextView) v).setTextColor(SkewerMenuLook.onDanger);
        else if (v instanceof ImageView) ((ImageView) v).setColorFilter(SkewerMenuLook.onDanger, android.graphics.PorterDuff.Mode.SRC_IN);
        else if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) white(((ViewGroup) v).getChildAt(i));
    }

    private View lit;
    private Drawable background, foreground, mine;
    private final List<Runnable> back = new ArrayList<>();
    private final List<View> inked = new ArrayList<>();
    private int on;   // the colour that reads on the fill
    private final java.util.Map<TextView, ColorStateList[]> inks = new java.util.HashMap<>(), hints = new java.util.HashMap<>();   // the page's own colour and the one on the focus
    private final java.util.Map<Object, ColorFilter[]> icons = new java.util.HashMap<>();   // of a picture view, or of the icon beside a field's words
    private android.view.ViewTreeObserver watched;
    private final android.view.ViewTreeObserver.OnPreDrawListener keep = () -> { keep(); return true; };
    private static final FireFocus MAIN = new FireFocus();
    private int quietInk, accentInk;   // the in-game menus' own colours on the focus, 0: the pages'

    /** The focus went from one view of a window to another (null: none, or a touch) */
    public static void move(View now) {
        if (now == null || now.isInTouchMode() || now.getWidth() == 0) { MAIN.off(); return; }
        if (WINDOWS.contains(now.getRootView())) { MAIN.window(now, -1); return; }
        Context c = now.getContext();
        MAIN.quietInk = MAIN.accentInk = 0;
        MAIN.set(now, -1, c.getColor(R.color.pn_primary), c.getColor(R.color.pn_on_primary), c.getColor(R.color.pn_primary_deep));
    }

    /** The same in a menu or a dialog over the game, each window with its own; radiusPx: the view's corners, under 0 for the usual ones */
    public void menu(View now, float radiusPx) {
        if (now == null) { off(); return; }
        quietInk = SkewerMenuLook.onFillSub;
        accentInk = SkewerMenuLook.onFillAccent;
        now.setDefaultFocusHighlightEnabled(false);
        set(now, radiusPx, SkewerMenuLook.fill, SkewerMenuLook.onFill, dev.peanuts.ingame.Look.YELLOW);
    }

    /** Windows of Skewer's look over a game (SkewerWindow): the focus there has the look's own colours, not those of the pages */
    private static final java.util.Set<View> WINDOWS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    public static void window(View decor) { WINDOWS.add(decor); }

    /** The focus of the kit's windows: filled with the focus colour, its dark words and the thin edge in the accent; radiusPx as in {@link #menu} */
    public void window(View now, float radiusPx) {
        if (now == null) { off(); return; }
        if (now == lit) return;
        quietInk = SkewerMenuLook.onFillSub;
        accentInk = SkewerMenuLook.onFillAccent;
        now.setDefaultFocusHighlightEnabled(false);
        set(now, radiusPx, SkewerMenuLook.fill, SkewerMenuLook.onFill, SkewerMenuLook.edge);
    }

    private void set(View now, float radius, int fill, int on, int ring) {
        off();
        if (RED.contains(now)) { ring = fill; fill = SkewerMenuLook.dangerFocus; on = SkewerMenuLook.onDanger; }
        float dp = now.getContext().getResources().getDisplayMetrics().density;
        lit = now;
        background = now.getBackground();
        foreground = now.getForeground();
        float r = Math.min(14 * dp, Math.min(now.getWidth(), now.getHeight()) / 2f);
        if (now instanceof android.widget.Button || now.getHeight() <= 50 * dp && now.getWidth() < 260 * dp) r = now.getHeight() / 2f;
        if (radius >= 0) r = Math.min(radius, now.getHeight() / 2f);
        boolean whole = now.getHeight() <= (quietInk != 0 ? 170 : 110) * dp && !hasPicture(now);
        if (whole) {
            GradientDrawable g = new GradientDrawable();
            g.setColor(fill);
            g.setCornerRadius(r);
            int l = now.getPaddingLeft(), t = now.getPaddingTop(), e = now.getPaddingRight(), b = now.getPaddingBottom();
            now.setBackground(mine = g);
            now.setPadding(l, t, e, b);
            this.on = on;
            ink(now);
            watched = now.getViewTreeObserver();
            watched.addOnPreDrawListener(keep);
            title(now);
            if (now instanceof Lit) ((Lit) now).lit(true);
        }
        now.setForeground(new Ring(now, ring, r, 2 * dp));
    }

    public void off() {
        View v = lit;
        if (v == null) return;
        lit = null;
        if (watched != null && watched.isAlive()) watched.removeOnPreDrawListener(keep);
        if (v.getViewTreeObserver() != watched) v.getViewTreeObserver().removeOnPreDrawListener(keep);   // merged into its window's own since
        watched = null;
        v.setForeground(foreground);
        if (mine != null && v.getBackground() == mine) {
            int l = v.getPaddingLeft(), t = v.getPaddingTop(), e = v.getPaddingRight(), b = v.getPaddingBottom();
            v.setBackground(background);
            v.setPadding(l, t, e, b);
        }
        for (Runnable x : back) x.run();
        back.clear();
        inks.forEach((t, c) -> { if (t.getTextColors() == c[1]) t.setTextColor(c[0]); });
        hints.forEach((t, c) -> { if (t.getHintTextColors() == c[1]) t.setHintTextColor(c[0]); });
        icons.forEach((i, f) -> { if (i instanceof ImageView) ((ImageView) i).setColorFilter(f[0]); else ((Drawable) i).setColorFilter(f[0]); });
        for (View i : inked) ((Inked) i).ink(0);
        inks.clear(); hints.clear(); icons.clear(); inked.clear();
        background = null; foreground = null; mine = null;
        if (v instanceof Lit) ((Lit) v).lit(false);
    }

    /** A row that names a game (its cover stands before the name): the name in the serif while it has the focus, as in Hearth's lists */
    private void title(View row) {
        if (!(row instanceof ViewGroup) || ((ViewGroup) row).getChildCount() < 2 || quietInk != 0) return;
        if (row.getContext().getClass().getName().contains(".users.") || row.getContext().getClass().getName().contains(".amiibo.")) return;
        View first = ((ViewGroup) row).getChildAt(0);
        if (!(first instanceof TextView) || !(first.getBackground() instanceof BitmapDrawable)) return;
        TextView t = words(((ViewGroup) row).getChildAt(1));
        if (t == null) return;
        android.graphics.Typeface was = t.getTypeface();
        t.setTypeface(SkewerLook.serif(t.getContext()));
        back.add(() -> t.setTypeface(was));
    }
    private static TextView words(View v) {
        if (v instanceof TextView) return (TextView) v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { TextView t = words(((ViewGroup) v).getChildAt(i)); if (t != null) return t; }
        return null;
    }

    private static boolean hasPicture(View v) {
        if (v instanceof ImageView) { Drawable d = ((ImageView) v).getDrawable(); return d instanceof BitmapDrawable; }
        if (v.getBackground() instanceof BitmapDrawable) return true;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View k = ((ViewGroup) v).getChildAt(i);
            if (k.getWidth() > v.getWidth() / 2 && hasPicture(k)) return true;
        }
        return false;
    }

    /** Before each frame: words, hints and icons the page wrote, or added, while the focus stands here */
    private void keep() { if (lit != null && mine != null) ink(lit); }

    /** Words, hints and line icons take the colour that reads on the focus; each gets its own back unless the page changed it meanwhile */
    private void ink(View v) {
        if (v instanceof Switch) return;
        if (v instanceof Inked) { if (!inked.contains(v)) { inked.add(v); ((Inked) v).ink(on); } return; }
        if (v != lit && ground(v)) return;   // it stands on a colour of its own, not on the focus
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            ColorStateList now = t.getTextColors();
            ColorStateList[] was = inks.get(t);
            if (android.graphics.Color.alpha(now.getDefaultColor()) != 0 && (was == null || was[1] != now)) {   // (clear: a letter hidden under a picture)
                t.setTextColor(own(on(v, now.getDefaultColor())));
                inks.put(t, new ColorStateList[] {now, t.getTextColors()});
            }
            if (t instanceof android.widget.EditText) field((android.widget.EditText) t);
        } else if (v instanceof ImageView) {
            ImageView i = (ImageView) v;
            if (i.getDrawable() == null || i.getDrawable() instanceof BitmapDrawable) return;
            ColorFilter[] was = icons.get(i);
            if (was != null && i.getColorFilter() == was[1]) return;
            ColorFilter now = i.getColorFilter();
            i.setColorFilter(on, android.graphics.PorterDuff.Mode.SRC_IN);
            icons.put(i, new ColorFilter[] {now, i.getColorFilter()});
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) ink(g.getChildAt(i));
        }
    }

    /** A colour nobody else holds: a page that writes the very same one is still told apart */
    private static ColorStateList own(int c) { return new ColorStateList(new int[][] {{}}, new int[] {c}); }

    /** What the page's colour becomes on the focus: quiet words stay quieter, the accent's stay the accent's */
    private int on(View v, int plain) {
        if (lit != null && RED.contains(lit)) return on;
        int soft = quietInk != 0 ? quietInk : on & 0x00FFFFFF | 0xB8000000;
        if (quietInk != 0) return plain == dev.peanuts.ingame.Look.QUIET || plain == SkewerMenuLook.c(0xFFB0B3B8) ? soft : plain == dev.peanuts.ingame.Look.YELLOW ? accentInk : on;
        return plain == v.getContext().getColor(R.color.pn_text_2) ? soft : on;
    }

    /** A field: its hint, and the icon that stands beside its words */
    private void field(android.widget.EditText t) {
        ColorStateList now = t.getHintTextColors();
        ColorStateList[] was = hints.get(t);
        if (now != null && (was == null || was[1] != now)) {
            t.setHintTextColor(own(quietInk != 0 ? quietInk : on & 0x00FFFFFF | 0xB8000000));
            hints.put(t, new ColorStateList[] {now, t.getHintTextColors()});
        }
        for (Drawable d : t.getCompoundDrawables()) if (d != null && !(d instanceof BitmapDrawable) && !icons.containsKey(d)) {
            d.mutate();
            icons.put(d, new ColorFilter[] {d.getColorFilter()});
            d.setColorFilter(new android.graphics.PorterDuffColorFilter(quietInk != 0 ? quietInk : on, android.graphics.PorterDuff.Mode.SRC_IN));
        }
    }

    /** Whether a part has a ground of its own its words stand on (a chip), not glass or none */
    private static boolean ground(View v) {
        if (!(v.getBackground() instanceof GradientDrawable)) return false;
        ColorStateList c = ((GradientDrawable) v.getBackground()).getColor();
        return c != null && android.graphics.Color.alpha(c.getDefaultColor()) > 200 && v.getBackground().getAlpha() > 200;
    }

    /** Drawn where the view shows: a one-line button's words scroll far (dev.peanuts.ui.FocusFrame) */
    private static final class Ring extends Drawable {
        private final View view;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float radius, width;

        Ring(View view, int color, float radius, float width) {
            this.view = view; this.radius = radius; this.width = width;
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(width); paint.setColor(color);
        }

        @Override public void draw(Canvas c) {
            float h = width / 2, x = view.getScrollX(), y = view.getScrollY();
            c.drawRoundRect(x + h, y + h, x + view.getWidth() - h, y + view.getHeight() - h, radius - h, radius - h, paint);
        }

        @Override public boolean isStateful() { return true; }
        @Override public boolean hasFocusStateSpecified() { return true; }
        @Override public void setAlpha(int a) { paint.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
