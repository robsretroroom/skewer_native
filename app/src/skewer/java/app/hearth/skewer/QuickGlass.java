package app.hearth.skewer;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.util.function.Consumer;

import app.hearth.skewer.firelight.FireStillKt;
import app.hearth.skewer.firelight.FireStillSpec;
import dev.peanuts.ingame.Look;

/**
 * "See-through menus" on the quick menu over a game (the kit's fireFloat, for Android's own views): one still of the game as the menu opens, blurred away from the main thread, under 90 % of the
 * menu's solid colour. Until it is there, where none can be had, and on AMOLED, the menu is solid. The game is copied only this once and never waits for it. It lies between the dark behind the menu
 * and the sheet: so it stands still while the sheet slides, and the sheet's own picture need not be drawn anew. Gone with the menu; never kept and never logged.
 */
public final class QuickGlass extends View implements ViewTreeObserver.OnPreDrawListener {
    /** A picture of the running game, side pixels at its longest side; null when it can't be had */
    public interface Ask { void look(int side, Consumer<Bitmap> to); }
    /** Only for the tests: what would be copied */
    public static volatile Bitmap test;

    private final View sheet;
    private final boolean upright;
    private final float round;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final Rect all = new Rect();
    private final RectF out = new RectF();
    private Bitmap still;
    private float cover = 1, x = Float.NaN, y = Float.NaN;
    private int wide, high;

    private QuickGlass(ViewGroup panel, View sheet, boolean upright) {
        super(panel.getContext());
        this.sheet = sheet; this.upright = upright;
        round = Look.dp(panel.getContext(), 22);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setFocusable(false);
    }

    /** The menu opens. place: where the game's picture lies in it, in pixels; null: nothing to ask, the menu stays solid */
    public static void open(ViewGroup panel, View sheet, boolean upright, Ask ask, Rect place) {
        gone(panel);
        if (test == null && (ask == null || place == null || place.isEmpty()) || !SkewerLook.quickGlass(panel.getContext())) return;
        View room = panel.getWidth() > 0 || !(panel.getParent() instanceof View) ? panel : (View) panel.getParent();
        int w = room.getWidth(), h = room.getHeight();
        if (w <= 0 || h <= 0) return;
        QuickGlass g = new QuickGlass(panel, sheet, upright);
        g.wide = w; g.high = h;
        panel.addView(g, 1, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Rect at = place == null || place.isEmpty() ? new Rect(0, 0, w, h) : new Rect(place);
        float dp = panel.getResources().getDisplayMetrics().density;
        Consumer<Bitmap> got = b -> {
            if (b == null || g.getParent() != panel) return;
            Runnable work = () -> {
                Bitmap done = null;
                try { done = still(b, at, w, h, dp); } catch (RuntimeException | OutOfMemoryError e) { /* it stays solid */ }
                Bitmap s = done;
                Runnable show = () -> { if (s != null && g.getParent() == panel) g.show(s); };
                if (test != null) show.run(); else g.post(show);
            };
            if (test != null) work.run(); else new Thread(work, "quick-still").start();
        };
        if (test != null) got.accept(test); else ask.look(Math.max(at.width(), at.height()) / FireStillSpec.SHRINK, got);
    }

    /** The menu is gone, and the still with it */
    public static void gone(ViewGroup panel) {
        for (int i = panel.getChildCount() - 1; i >= 0; i--) if (panel.getChildAt(i) instanceof QuickGlass) { ((QuickGlass) panel.getChildAt(i)).still = null; ((QuickGlass) panel.getChildAt(i)).ground(false); panel.removeViewAt(i); }
    }

    /** The game's picture where it lies on the screen, black around it, as the kit's glass has it */
    private static Bitmap still(Bitmap game, Rect at, int w, int h, float dp) {
        float k = 1f / FireStillSpec.SHRINK;
        Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Color.BLACK);
        c.drawBitmap(game, null, new RectF(at.left * k, at.top * k, at.right * k, at.bottom * k), new Paint(Paint.FILTER_BITMAP_FLAG));
        return FireStillKt.fireStillOf(b, w / dp);
    }

    private void show(Bitmap b) {
        still = b;
        ground(true);
        if (test != null || !SkewerLook.animations(getContext())) { cover = FireStillSpec.GLASS_OVER; invalidate(); return; }
        ValueAnimator a = ValueAnimator.ofFloat(1, FireStillSpec.GLASS_OVER);
        a.setDuration(FireStillSpec.FADE_MS);
        a.addUpdateListener(v -> { cover = (float) v.getAnimatedValue(); invalidate(); });
        a.start();
    }

    private void ground(boolean glass) { if (sheet.getBackground() instanceof MenuSheet) ((MenuSheet) sheet.getBackground()).glass(glass); }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); getViewTreeObserver().addOnPreDrawListener(this); }
    @Override protected void onDetachedFromWindow() { getViewTreeObserver().removeOnPreDrawListener(this); super.onDetachedFromWindow(); }

    /** The sheet moved: the same still, seen through it at its new place */
    @Override public boolean onPreDraw() {
        if (still != null && (sheet.getX() != x || sheet.getY() != y)) { x = sheet.getX(); y = sheet.getY(); invalidate(); }
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        if (still == null) return;
        float l = sheet.getX(), t = sheet.getY(), e = l + sheet.getWidth(), b = t + sheet.getHeight();
        out.set(l, t, upright ? e : e + round, upright ? b + round : b);
        shape.rewind();
        shape.addRoundRect(out, round, round, Path.Direction.CW);
        c.save();
        c.clipRect(l, t, e, b);
        c.clipPath(shape);
        // a turned screen: the still no longer fits
        if (getWidth() == wide && getHeight() == high) { all.set(0, 0, wide, high); c.drawBitmap(still, null, all, paint); }
        int solid = SkewerMenuLook.solid;
        c.drawColor(Color.argb(getWidth() == wide && getHeight() == high ? Math.round(cover * 255) : 255, Color.red(solid), Color.green(solid), Color.blue(solid)));
        c.restore();
    }
}
