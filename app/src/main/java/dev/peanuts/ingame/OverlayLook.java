package dev.peanuts.ingame;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import dev.peanuts.overlay.HudSettings;
import dev.peanuts.ui.MenuFeel;
import dev.peanuts.ui.Sheet;

/** The overlay's two dialogs: how it looks and where it sits (each change shows on the overlay behind it at once), and the lines Custom shows */
public final class OverlayLook {
    private OverlayLook() {}

    public static void open(Activity a, Runnable closed) {
        Sheet.Body body = new Sheet.Body(a);
        LinearLayout styles = new LinearLayout(a);
        styles.setOrientation(LinearLayout.HORIZONTAL);
        View[] s = new View[HudSettings.STYLE_NAMES.length];
        for (int i = 0; i < s.length; i++) {
            int k = i;
            s[i] = style(a, i, HudSettings.STYLE_NAMES[i]);
            s[i].setOnClickListener(v -> { MenuFeel.select(v); HudSettings.style(a, k); for (int j = 0; j < s.length; j++) chosen(s[j], j == k); });
            chosen(s[i], i == HudSettings.style(a));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, Look.dp(a, 64), 1);
            if (i > 0) l.leftMargin = Look.dp(a, 8);
            styles.addView(s[i], l);
        }
        body.group(styles);
        LinearLayout place = new LinearLayout(a);
        place.setOrientation(LinearLayout.HORIZONTAL);
        place.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words = new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView t = Pop.text(a, "Position", 15, Look.TEXT), now = Pop.text(a, HudSettings.SPOT_NAMES[HudSettings.spot(a)], 13, Look.QUIET);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        words.addView(t);
        words.addView(now);
        place.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Spot spot = new Spot(a, HudSettings.spot(a), i -> { HudSettings.spot(a, i); now.setText(HudSettings.SPOT_NAMES[i]); });
        place.addView(spot, new LinearLayout.LayoutParams(Look.dp(a, 128), Look.dp(a, 72)));
        body.add(place, 12);
        String[] sizes = HudSettings.sizeNames();
        body.row(new Row(a, "resize", "Size", 1, 0).slider(sizes, sizes.length - 1, HudSettings.sizeStep(a), i -> sizes[i], i -> HudSettings.sizeStep(a, i)));
        if (dev.peanuts.companion.Companion.hasSecondDisplay(a))
            body.row(new Row(a, "companion", "Hide while the bottom screen shows stats", 1, 0).toggle(HudSettings.hidesForStats(a), on -> HudSettings.hidesForStats(a, on)));
        AlertDialog d = Pop.show(a, Pop.hints(a, Pop.sheet(a, "corner", "Style and position").closes().setView(body)), 440, s[HudSettings.style(a)], spot::back);
        d.setOnDismissListener(x -> closed.run());
        if (Pop.picture != null) Pop.picture.accept(spot::picture);
    }

    /** Custom's lines, one switch each */
    public static void lines(Activity a, Runnable closed) {
        Sheet.Body body = new Sheet.Body(a);
        Row first = null;
        for (String[] l : HudSettings.lines(a)) {
            Row r = new Row(a, l[2], l[1], 1, 0).toggle(HudSettings.line(a, l[0]), on -> HudSettings.line(a, l[0], on));
            body.row(r);
            if (first == null) first = r;
        }
        Pop.show(a, Pop.hints(a, Pop.sheet(a, "list", "Overlay lines").closes().setView(body)), 460, first).setOnDismissListener(x -> closed.run());
    }

    private static View style(Context c, int kind, String name) {
        LinearLayout o = new LinearLayout(c);
        o.setOrientation(LinearLayout.VERTICAL);
        o.setGravity(Gravity.CENTER);
        o.setFocusable(true);
        o.setClickable(true);
        o.addView(new Art(c, kind), new LinearLayout.LayoutParams(Look.dp(c, 56), Look.dp(c, 28)));
        TextView n = Pop.text(c, name, 13, Look.QUIET);
        n.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        n.setPadding(0, Look.dp(c, 6), 0, 0);
        n.setGravity(Gravity.CENTER);
        o.addView(n);
        return o;
    }

    private static void chosen(View o, boolean on) {
        o.setBackground(Look.round(on ? Look.PEANUT : app.hearth.skewer.SkewerMenuLook.c(0xFF202124), Look.dp(o.getContext(), 12)));
        o.setSelected(on);
        Art art = (Art) ((ViewGroup) o).getChildAt(0);
        art.ink = on ? Look.YELLOW : app.hearth.skewer.SkewerMenuLook.c(0xFFAEB3BA);
        art.invalidate();
        ((TextView) ((ViewGroup) o).getChildAt(1)).setTextColor(on ? app.hearth.skewer.SkewerMenuLook.c(0xFFFFF1D2) : Look.QUIET);
    }

    /** A style small: the pill's one line, the table's rows, Classic's bare text (56 x 28) */
    private static final class Art extends View {
        private static final float[][] INK = {{8, 12, 20, 16, 25, 12, 34, 16, 39, 12, 48, 16}, {12, 5, 22, 8, 32, 5, 44, 8, 12, 12.5f, 20, 15.5f, 34, 12.5f, 44, 15.5f, 12, 20, 24, 23, 36, 20, 44, 23},
                {4, 12, 18, 16, 23, 12, 33, 16, 38, 12, 52, 16}};
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int kind;
        int ink = Look.QUIET;
        Art(Context c, int kind) { super(c); this.kind = kind; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }

        @Override protected void onDraw(Canvas c) {
            float k = getWidth() / 56f;
            c.scale(k, k);
            p.setColor(0xFF0E0F11);
            if (kind == 0) c.drawRoundRect(1, 7, 55, 21, 7, 7, p);
            else if (kind == 1) c.drawRoundRect(6, 0, 50, 28, 4, 4, p);
            p.setColor(ink);
            float[] r = INK[kind];
            for (int i = 0; i < r.length; i += 4) c.drawRoundRect(r[i], r[i + 1], r[i + 2], r[i + 3], 1, 1, p);
        }
    }

    /**
     * The screen small, with the game's picture: a tap puts the overlay's mark into one of its six places. With a controller it is locked at first, one focus stop the
     * D-pad goes past; A unlocks it, the D-pad then moves the mark, A locks it there and B puts it back where it was
     */
    private static final class Spot extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Bars.Glide x = new Bars.Glide(this), y = new Bars.Glide(this);
        private final java.util.function.IntConsumer pick;
        private final Path clip = new Path();
        private Bitmap game;
        private int at, was;
        private boolean open;   // unlocked: the D-pad moves the mark

        Spot(Context c, int at, java.util.function.IntConsumer pick) {
            super(c);
            this.at = at; this.pick = pick;
            x.at = at % 3; y.at = at / 3;
            setFocusable(true);
            setOnClickListener(v -> { MenuFeel.select(this); lock(open); });
            say();
        }

        private void say() { setContentDescription("Position"); setStateDescription(HudSettings.SPOT_NAMES[at] + (open ? ", unlocked" : "")); }

        /** Locked where the mark is, or unlocked for the D-pad */
        private void lock(boolean on) {
            if (open == !on) return;
            open = !on;
            was = at;
            say();
            hint();
            invalidate();
        }

        private void hint() { Pop.does(getRootView(), open ? "Lock" : isFocused() ? "Unlock" : "Select", open ? "Cancel" : "Back"); }

        /** The dialog's keys first: while it is unlocked, back puts the mark where it was and the dialog stays */
        boolean back(android.content.DialogInterface d, int k, KeyEvent e) {
            if (!open || k != Pop.keys.apply(e.getDeviceId())[1] && k != KeyEvent.KEYCODE_BACK && k != KeyEvent.KEYCODE_ESCAPE) return false;
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                if (at != was) move(was);
                MenuFeel.back(this);
                lock(true);
            }
            return true;
        }

        @Override protected void onFocusChanged(boolean on, int dir, Rect from) { super.onFocusChanged(on, dir, from); if (!on) lock(true); hint(); }

        void picture(Bitmap b) { game = b; invalidate(); }

        private void go(int i) {
            if (i == at) return;
            MenuFeel.move(this);
            move(i);
        }

        private void move(int i) {
            at = i;
            x.to(at % 3, 240, true);
            y.to(at / 3, 240, true);
            say();
            pick.accept(at);
        }

        @Override public CharSequence getAccessibilityClassName() { return "android.widget.SeekBar"; }   // a screen reader goes through the six places one by one
        @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo n) {
            super.onInitializeAccessibilityNodeInfo(n);
            if (at < 5) n.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
            if (at > 0) n.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        }
        @Override public boolean performAccessibilityAction(int a, android.os.Bundle b) {
            int to = a == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? at + 1 : a == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ? at - 1 : -1;
            if (to < 0 || to > 5) return super.performAccessibilityAction(a, b);
            go(to);
            return true;
        }

        @Override public boolean onKeyDown(int k, KeyEvent e) {
            if (!open || k != KeyEvent.KEYCODE_DPAD_LEFT && k != KeyEvent.KEYCODE_DPAD_RIGHT && k != KeyEvent.KEYCODE_DPAD_UP && k != KeyEvent.KEYCODE_DPAD_DOWN) return super.onKeyDown(k, e);
            int cx = at % 3, cy = at / 3;
            if (k == KeyEvent.KEYCODE_DPAD_LEFT && cx > 0) go(at - 1);
            else if (k == KeyEvent.KEYCODE_DPAD_RIGHT && cx < 2) go(at + 1);
            else if (k == KeyEvent.KEYCODE_DPAD_UP && cy > 0) go(at - 3);
            else if (k == KeyEvent.KEYCODE_DPAD_DOWN && cy < 1) go(at + 3);
            else if (e.getRepeatCount() == 0) MenuFeel.edge(this);
            return true;   // unlocked, the focus stays here
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP)
                { lock(true); go(Math.max(0, Math.min(2, (int) (e.getX() * 3 / getWidth()))) + 3 * Math.max(0, Math.min(1, (int) (e.getY() * 2 / getHeight())))); }
            return true;
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) { clip.reset(); clip.addRoundRect(new RectF(0, 0, w, h), Look.dp(getContext(), 10), Look.dp(getContext(), 10), Path.Direction.CW); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density, mw = 34 * d, mh = 12 * d, in = 8 * d;
            c.save();
            c.clipPath(clip);
            if (game != null && !game.isRecycled()) {
                int gw = game.getWidth(), gh = Math.min(game.getHeight(), Math.round(gw * h / w)), top = (game.getHeight() - gh) / 2;
                p.setColor(0xFFFFFFFF);
                c.drawBitmap(game, new Rect(0, top, gw, top + gh), new RectF(0, 0, w, h), p);
                c.drawColor(0x73000000);
            } else c.drawColor(app.hearth.skewer.SkewerMenuLook.c(0xFF17181A));
            c.restore();
            p.setColor(0x40FFFFFF);
            for (int i = 0; i < 6; i++) c.drawCircle(in + mw / 2 + (w - 2 * in - mw) * (i % 3) / 2, in + mh / 2 + (h - 2 * in - mh) * (i / 3), 2.5f * d, p);
            p.setColor(open ? Look.YELLOW : Look.QUIET);
            float l = in + (w - 2 * in - mw) * x.at / 2, t = in + (h - 2 * in - mh) * y.at;
            c.drawRoundRect(l, t, l + mw, t + mh, mh / 2, mh / 2, p);
            if (open) {   // where the D-pad can take it
                float my = t + mh / 2, mx = l + mw / 2;
                if (at % 3 > 0) arrow(c, l - 9 * d, my, -4 * d, 0);
                if (at % 3 < 2) arrow(c, l + mw + 9 * d, my, 4 * d, 0);
                if (at > 2) arrow(c, mx, t - 9 * d, 0, -4 * d); else arrow(c, mx, t + mh + 9 * d, 0, 4 * d);
                return;
            }
            float s = 13 * d, lx = w - in - s, ly = h / 2 - s / 2;   // a padlock, clear of the six places
            p.setColor(Look.TEXT);
            c.drawRoundRect(lx + s * .1f, ly + s * .45f, lx + s * .9f, ly + s, 1.5f * d, 1.5f * d, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * d);
            c.drawArc(lx + s * .26f, ly + s * .08f, lx + s * .74f, ly + s * .8f, 180, 180, false, p);
            p.setStyle(Paint.Style.FILL);
        }

        /** A small arrow whose point is (dx, dy) from its middle */
        private void arrow(Canvas c, float x, float y, float dx, float dy) {
            Path a = new Path();
            a.moveTo(x + dx, y + dy); a.lineTo(x - dy, y - dx); a.lineTo(x + dy, y + dx); a.close();
            c.drawPath(a, p);
        }
    }
}
