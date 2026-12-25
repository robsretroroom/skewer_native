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
 */
public final class FireFocus {
    /** A view that draws something of its own on the focus */
    public interface Lit { void lit(boolean on); }

    private View lit;
    private Drawable background, foreground, mine;
    private final List<Runnable> back = new ArrayList<>();
    private static final FireFocus MAIN = new FireFocus();
    private int quietInk, accentInk;   // the in-game menus' own colours on the focus, 0: the pages'

    /** The focus went from one view of a window to another (null: none, or a touch) */
    public static void move(View now) {
        if (now == null || now.isInTouchMode() || now.getWidth() == 0) { MAIN.off(); return; }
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

    private void set(View now, float radius, int fill, int on, int ring) {
        off();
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
            ink(now, on);
            title(now);
            if (now instanceof Lit) ((Lit) now).lit(true);
        }
        now.setForeground(new Ring(now, ring, r, 2 * dp));
    }

    public void off() {
        View v = lit;
        if (v == null) return;
        lit = null;
        v.setForeground(foreground);
        if (mine != null && v.getBackground() == mine) {
            int l = v.getPaddingLeft(), t = v.getPaddingTop(), e = v.getPaddingRight(), b = v.getPaddingBottom();
            v.setBackground(background);
            v.setPadding(l, t, e, b);
        }
        for (Runnable x : back) x.run();
        back.clear();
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

    /** Words and line icons take the colour that reads on the focus; each gets its own back unless the page changed it meanwhile */
    private void ink(View v, int on) {
        if (v instanceof Switch) return;
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            ColorStateList was = t.getTextColors();
            if (android.graphics.Color.alpha(was.getDefaultColor()) == 0) return;   // a letter hidden under a picture
            int plain = was.getDefaultColor();
            int quiet = quietInk != 0 ? plain == dev.peanuts.ingame.Look.QUIET ? quietInk : plain == dev.peanuts.ingame.Look.YELLOW ? accentInk : on : was.getDefaultColor() == v.getContext().getColor(R.color.pn_text_2) ? on & 0x00FFFFFF | 0xB8000000 : on;
            t.setTextColor(quiet);
            ColorStateList mine = t.getTextColors();
            back.add(() -> { if (t.getTextColors() == mine) t.setTextColor(was); });
        } else if (v instanceof ImageView) {
            ImageView i = (ImageView) v;
            if (i.getDrawable() == null || i.getDrawable() instanceof BitmapDrawable) return;
            ColorFilter was = i.getColorFilter();
            i.setColorFilter(on, android.graphics.PorterDuff.Mode.SRC_IN);
            back.add(() -> i.setColorFilter(was));
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) ink(g.getChildAt(i), on);
        }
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
