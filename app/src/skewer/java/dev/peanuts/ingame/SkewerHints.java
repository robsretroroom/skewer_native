package dev.peanuts.ingame;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.function.BooleanSupplier;

/**
 * The hints (Pop.hints) at the lower edge of a window over a game, under its buttons, for every window that brings none of its own: one button has "A" and the word on it, every
 * other window "A Select" and "B Back" ("B Cancel" where something is changed or typed), and only what works there. They show while a controller is in use, go with a finger, and are away while the window waits for a press or
 * the keyboard is open. The window itself, its focus and its buttons stay as they are.
 */
public final class SkewerHints {
    private SkewerHints() {}

    /** Whether a controller drives the window (the tests have none attached) */
    public static volatile java.util.function.Predicate<Activity> used = Pop::padUsed;
    public static volatile BooleanSupplier attached = Pop::padAttached;

    /** The hints under what stands alone over the game (the session card), and how high they are (dp); a finger hides them, and nothing moves */
    static final int LINE = 44;
    static LinearLayout line(Activity a) {
        LinearLayout h = Pop.hints((Context) a);
        h.setGravity(Gravity.END | Gravity.BOTTOM);
        Look.touchListener(h, on -> h.setVisibility(on ? View.INVISIBLE : View.VISIBLE));
        return h;
    }

    /** waits: a press is awaited; closes: whether B closes it */
    public static void under(Activity a, AlertDialog d, BooleanSupplier waits, boolean closes) {
        ViewGroup all = d.findViewById(android.R.id.content);
        if (all == null || all.getChildCount() != 1 || all.getChildAt(0) instanceof Foot || d.getWindow().getDecorView().findViewWithTag(Pop.DOES_A) != null) return;
        View panel = all.getChildAt(0);
        ViewGroup.LayoutParams l = panel.getLayoutParams();
        all.removeView(panel);
        all.addView(new Foot(a, d, panel, waits, closes), l);
    }

    /** The window's panel, and the hints under it. Where they would take the panel's last room, and its content would begin to scroll, they stand in the free part of the buttons' row */
    private static final class Foot extends ViewGroup implements ViewTreeObserver.OnPreDrawListener {
        private final Activity a;
        private final AlertDialog d;
        private final View panel, line;
        private final LinearLayout hints;
        private final BooleanSupplier waits;
        private final boolean closes;
        private final int air;
        private boolean finger, beside;

        Foot(Activity a, AlertDialog d, View panel, BooleanSupplier waits, boolean closes) {
            super(d.getContext());
            this.a = a; this.d = d; this.panel = panel; this.waits = waits; this.closes = closes;
            finger = !used.test(a);
            air = Look.dp(a, dev.peanuts.ui.Sheet.SIDE);
            addView(panel, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            line = new View(a);
            line.setBackgroundColor(Look.HAIRLINE);
            addView(line);
            hints = Pop.hints((Context) a);
            hints.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            hints.setPadding(air, Look.dp(a, 10), air, Look.dp(a, 12));
            addView(hints);
            Look.touchListener(this, on -> { finger = on || !attached.getAsBoolean(); now(); });
            now();
        }

        private Button button(int which) { Button b = d.getButton(which); return b != null && b.getVisibility() == VISIBLE && b.getText().length() > 0 ? b : null; }

        private static boolean pressable(View v) {
            if (v.getVisibility() != VISIBLE) return false;
            if (v.isFocusable() && !(v instanceof ScrollView)) return true;
            if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (pressable(((ViewGroup) v).getChildAt(i))) return true;
            return false;
        }

        /** The window's only button, when there is nothing else to choose */
        private Button alone() {
            Button one = null;
            for (int w : new int[] {AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL, AlertDialog.BUTTON_POSITIVE}) {
                Button b = button(w);
                if (b == null) continue;
                if (one != null) return null;
                one = b;
            }
            if (one == null || d.getListView() != null) return null;
            View bar = (View) one.getParent();
            while (bar.getParent() != panel && bar.getParent() instanceof View) bar = (View) bar.getParent();
            if (panel instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) panel).getChildCount(); i++) { View v = ((ViewGroup) panel).getChildAt(i); if (v != bar && pressable(v)) return null; }
            return one;
        }

        /** Whether there is anything to press at all: a window that only says it is busy has nothing */
        private boolean something() {
            for (int w : new int[] {AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL, AlertDialog.BUTTON_POSITIVE}) { Button b = button(w); if (b != null && b.isEnabled()) return true; }
            return pressable(panel);
        }

        /** A text that is typed, a list where several are chosen, or a value in a window that has a Cancel: B takes back what was done there */
        private static boolean changes(View v, boolean values) {
            if (v.getVisibility() != VISIBLE) return false;
            if (v instanceof android.widget.EditText || values && v instanceof SeekBar || v instanceof android.widget.ListView && ((android.widget.ListView) v).getChoiceMode() == android.widget.ListView.CHOICE_MODE_MULTIPLE) return true;
            if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (changes(((ViewGroup) v).getChildAt(i), values)) return true;
            return false;
        }

        /** What works now */
        private void now() {
            WindowInsets in = getRootWindowInsets();
            boolean typing = in != null && in.isVisible(WindowInsets.Type.ime());
            View on = d.getCurrentFocus();
            Button one = alone();
            boolean slides = on instanceof SeekBar, presses = something() && !slides && !(on instanceof ScrollView) && !(on != null && !on.isEnabled());
            boolean b = closes && (one == null || !presses);
            boolean show = !finger && !typing && !waits.getAsBoolean() && (presses || slides || b);
            String word = one != null ? String.valueOf(one.getText()) : "Select";
            TextView says = (TextView) hints.getChildAt(2);
            if (!word.contentEquals(says.getText())) says.setText(word);   // only what changed: this runs before every frame, and a text that is set asks for the next one
            TextView leads = (TextView) hints.getChildAt(4);
            Button no = button(AlertDialog.BUTTON_NEGATIVE);
            String back = changes(panel, no != null && "Cancel".contentEquals(no.getText())) ? "Cancel" : "Back";
            if (!back.contentEquals(leads.getText())) leads.setText(back);
            shows(0, slides); shows(1, presses); shows(2, presses); shows(3, b); shows(4, b);
            shows(hints, show); shows(line, show);
        }
        private void shows(int i, boolean on) { shows(hints.getChildAt(i), on); }
        private static void shows(View v, boolean on) { int to = on ? VISIBLE : GONE; if (v.getVisibility() != to) v.setVisibility(to); }

        @Override public boolean onPreDraw() { now(); return true; }
        @Override public WindowInsets onApplyWindowInsets(WindowInsets in) { post(this::now); return super.onApplyWindowInsets(in); }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); getViewTreeObserver().addOnPreDrawListener(this); }
        @Override protected void onDetachedFromWindow() { getViewTreeObserver().removeOnPreDrawListener(this); super.onDetachedFromWindow(); }

        private View row() {
            for (int w : new int[] {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) { Button b = button(w); if (b != null) return (View) b.getParent(); }
            return null;
        }
        /** How much of the buttons' row is free, 0 where they stand over each other or there are none */
        private int free(int wide) {
            View r = row();
            if (r == null || r instanceof LinearLayout && ((LinearLayout) r).getOrientation() == LinearLayout.VERTICAL) return 0;
            int taken = r.getPaddingLeft() + r.getPaddingRight();
            for (int w : new int[] {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
                Button b = button(w);
                if (b == null) continue;
                taken += b.getMeasuredWidth();
                if (b.getLayoutParams() instanceof MarginLayoutParams) { MarginLayoutParams m = (MarginLayoutParams) b.getLayoutParams(); taken += m.getMarginStart() + m.getMarginEnd(); }
            }
            return wide - taken;
        }

        @Override protected void onMeasure(int ws, int hs) {
            beside = false;
            panel.measure(ws, hs);
            int w = panel.getMeasuredWidth(), h = panel.getMeasuredHeight();
            if (hints.getVisibility() != GONE) {
                int any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), hair = Math.max(1, Look.dp(a, 1));
                hints.setPadding(air, Look.dp(a, 10), air, Look.dp(a, 12));
                hints.measure(any, any);
                int wants = hints.getMeasuredWidth(), high = hints.getMeasuredHeight() + hair, most = MeasureSpec.getMode(hs) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(hs);
                if (h + high > most) {
                    beside = free(w) >= wants;
                    if (!beside) {   // closer, before anything has to scroll
                        hints.setPadding(air, Look.dp(a, 1), air, Look.dp(a, 2));
                        hints.measure(any, any);
                        high = hints.getMeasuredHeight() + hair;
                    }
                    if (!beside && h + high > most) { panel.measure(ws, MeasureSpec.makeMeasureSpec(Math.max(0, most - high), MeasureSpec.AT_MOST)); h = panel.getMeasuredHeight(); }
                }
                if (!beside) { hints.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), any); line.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(hair, MeasureSpec.EXACTLY)); h += high; }
            }
            setMeasuredDimension(w, h);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int w = r - l, h = panel.getMeasuredHeight();
            panel.layout(0, 0, w, h);
            if (hints.getVisibility() == GONE) return;
            if (!beside) { line.layout(0, h, w, h + line.getMeasuredHeight()); hints.layout(0, h + line.getMeasuredHeight(), w, h + line.getMeasuredHeight() + hints.getMeasuredHeight()); return; }
            line.layout(0, 0, 0, 0);
            int end = w;   // where the buttons at the right begin
            Rect at = new Rect();
            for (int i : new int[] {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE}) {
                Button x = button(i);
                if (x == null) continue;
                at.set(0, 0, x.getWidth(), x.getHeight());
                offsetDescendantRectToMyCoords(x, at);
                end = Math.min(end, at.left);
            }
            int top = at.centerY() - hints.getMeasuredHeight() / 2;
            hints.layout(end - hints.getMeasuredWidth(), top, end, top + hints.getMeasuredHeight());
        }
    }
}
