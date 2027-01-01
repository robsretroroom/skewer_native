package dev.peanuts.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import app.hearth.skewer.FireFocus;
import app.hearth.skewer.SkewerLook;
import app.hearth.skewer.SkewerMenuLook;

/**
 * A dialog that keeps its own window (over a game, and where no screen of Skewer's shows) as the kit's dialogs look: the solid card with its fine edge, the
 * dimming, the serif title, and buttons as pills. The focus is FireFocus' as everywhere.
 */
final class SkewerWindow {
    private SkewerWindow() {}

    /** closes: B closes it */
    static void dress(Activity a, AlertDialog d, TextView title, TextView message, View content, boolean closes) {
        Window w = d.getWindow();
        if (w == null) return;
        SkewerMenuLook.load(a);
        words(d, title, message);
        int text = SkewerMenuLook.c(0xFFE8EAED), sub = SkewerMenuLook.c(0xFFB0B3B8);
        GradientDrawable card = new GradientDrawable();
        card.setColor(SkewerMenuLook.solid);
        card.setCornerRadius(PUi.dp(a, 20));
        card.setStroke(Math.max(1, PUi.dp(a, 1)), SkewerMenuLook.line);
        w.setBackgroundDrawable(new InsetDrawable(card, PUi.dp(a, 16)));
        w.setDimAmount((SkewerMenuLook.scrim >>> 24) / 255f);
        if (title != null) { title.setTextColor(text); title.setTypeface(SkewerLook.serif(a)); }
        if (message != null) message.setTextColor(sub);
        FireFocus.window(w.getDecorView());
        if (d.getListView() != null) rows(a, d.getListView());
        if (SkewerSheets.several(d)) several(a, d);
        for (int which : new int[] {AlertDialog.BUTTON_NEUTRAL, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE}) {
            Button b = d.getButton(which);
            if (b == null) continue;
            if (SkewerSheets.idle(d, String.valueOf(b.getText()).trim())) b.setVisibility(View.GONE);
            b.setDefaultFocusHighlightEnabled(false);
            b.setAllCaps(false);
            b.setTextSize(15);
            b.setLetterSpacing(0);
            b.setTypeface(PUi.face(600));
            // one rule for every window, here and over a screen of Skewer's: the main action has the accent, every other button is quiet
            boolean main = app.hearth.skewer.ui.WindowButtons.accent(String.valueOf(b.getText()), which == AlertDialog.BUTTON_POSITIVE, lone(d, b));
            b.setTextColor(ColorStateList.valueOf(main ? SkewerMenuLook.onAccent : text));
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(main ? SkewerMenuLook.c(0xFFFFD54F) : text & 0x00FFFFFF | 0x14000000);
            pill.setCornerRadius(PUi.dp(a, 999));
            if (!main) pill.setStroke(Math.max(1, PUi.dp(a, 1)), SkewerMenuLook.line);
            b.setBackground(pill);
            b.setStateListAnimator(null);
            b.setMinHeight(PUi.dp(a, 44));
            b.setMinimumHeight(PUi.dp(a, 44));
            b.setPadding(PUi.dp(a, 22), 0, PUi.dp(a, 22), 0);
            if (b.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams l = (LinearLayout.LayoutParams) b.getLayoutParams();
                l.setMarginStart(which == AlertDialog.BUTTON_NEUTRAL ? 0 : PUi.dp(a, 12));
                b.setLayoutParams(l);
            }
        }
        alone(a, d);
        apart(a, d);
        tall(d);
        dev.peanuts.ingame.SkewerHints.under(a, d, () -> SkewerSheets.waits(title, content), closes);
    }

    /** Long words: Android then puts the buttons below each other, without any room. 10 between them; beside each other they keep their own */
    private static void apart(Activity a, AlertDialog d) {
        for (int which : new int[] {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
            Button b = d.getButton(which);
            if (b == null || !(b.getParent() instanceof LinearLayout)) continue;
            GradientDrawable gap = new GradientDrawable();
            gap.setColor(0);
            gap.setSize(0, PUi.dp(a, 10));   // a divider counts with its height in a column and with its width, none, in a row
            LinearLayout bar = (LinearLayout) b.getParent();
            bar.setDividerDrawable(gap);
            bar.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
            return;
        }
    }

    /** Whether b is the only button that shows */
    private static boolean lone(AlertDialog d, Button b) {
        for (int w : new int[] {AlertDialog.BUTTON_NEUTRAL, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE}) {
            Button o = d.getButton(w);
            if (o != null && o != b && o.getVisibility() == View.VISIBLE && o.getText().length() > 0) return false;
        }
        return true;
    }

    /** A window without a button has no room for them either; its list then ends as far from the edge as a text would */
    private static void alone(Activity a, AlertDialog d) {
        ListView l = d.getListView();
        if (l == null) return;
        View bar = null;
        for (int which : new int[] {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
            Button b = d.getButton(which);
            if (b == null) continue;
            if (b.getVisibility() == View.VISIBLE && b.getText().length() > 0) return;
            if (b.getParent() instanceof View) bar = (View) b.getParent();
        }
        if (bar == null) return;
        bar.setVisibility(View.GONE);
        if (bar.getParent() instanceof ViewGroup && ((ViewGroup) bar.getParent()).getChildCount() == 1) ((View) bar.getParent()).setVisibility(View.GONE);
        l.setPadding(l.getPaddingLeft(), l.getPaddingTop(), l.getPaddingRight(), PUi.dp(a, 16));
    }

    /** A list in such a window looks like the kit's rows: clear of the window's edges, the chosen one with a lit ember, the others with a coal, and the row with the focus filled */
    private static void rows(Activity a, ListView l) {
        boolean chooses = l.getChoiceMode() != ListView.CHOICE_MODE_NONE;
        l.setSelector(new ColorDrawable(0));   // the row itself is drawn, not a frame round it
        l.setDivider(new ColorDrawable(0));
        l.setDividerHeight(PUi.dp(a, 2));
        l.setPadding(PUi.dp(a, Sheet.SIDE), l.getPaddingTop(), PUi.dp(a, Sheet.SIDE), l.getPaddingBottom());
        l.setClipToPadding(true);
        l.setVerticalScrollBarEnabled(false);   // its ends fade, as the kit's lists
        l.setScrollIndicators(0);
        l.setVerticalFadingEdgeEnabled(true);
        l.setFadingEdgeLength(PUi.dp(a, 24));
        l.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override public void onChildViewAdded(View in, View v) {
                if (!(v instanceof TextView)) return;   // a row with a look of its own keeps it
                TextView t = (TextView) v;
                t.setTextColor(SkewerMenuLook.c(0xFFE8EAED));
                t.setTextSize(16);
                t.setTypeface(PUi.face(600));
                t.setMinHeight(PUi.dp(a, 52));
                t.setMinimumHeight(PUi.dp(a, 52));
                t.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
                t.setPadding(PUi.dp(a, 18), PUi.dp(a, 9), PUi.dp(a, 18), PUi.dp(a, 9));
                if (!chooses || !(v instanceof CheckedTextView)) return;
                StateListDrawable s = new StateListDrawable();
                s.addState(new int[] {android.R.attr.state_checked}, new Ember(a, true));
                s.addState(new int[0], new Ember(a, false));
                ((CheckedTextView) v).setCheckMarkDrawable(null);
                t.setCompoundDrawablesRelativeWithIntrinsicBounds(s, null, null, null);
                t.setCompoundDrawablePadding(PUi.dp(a, 12));
            }
            @Override public void onChildViewRemoved(View in, View v) { }
        });
        // Android counts a list's height with rows that have not got their look yet, and a short list then ends in the middle of its last row
        int n = l.getAdapter() == null ? 0 : l.getAdapter().getCount();
        int all = n * PUi.dp(a, 52) + Math.max(0, n - 1) * l.getDividerHeight() + l.getPaddingTop() + PUi.dp(a, 16);
        if (n > 0 && l.getLayoutParams() != null && all < a.getResources().getDisplayMetrics().heightPixels / 2) l.getLayoutParams().height = all;
        int at = l.getChoiceMode() == ListView.CHOICE_MODE_SINGLE ? l.getCheckedItemPosition() : -1;
        if (at >= 0) starts(l, at, PUi.dp(a, 60));
        FireFocus focus = new FireFocus();
        ViewTreeObserver.OnPreDrawListener follow = () -> { focus.window(l.isFocused() && !l.isInTouchMode() ? l.getSelectedView() : null, PUi.dp(a, 16)); return true; };
        l.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { l.getViewTreeObserver().addOnPreDrawListener(follow); }
            @Override public void onViewDetachedFromWindow(View v) { l.getViewTreeObserver().removeOnPreDrawListener(follow); focus.off(); }
        });
    }

    /** One choice: the focus starts on the chosen row, with the one before it in sight; Android starts on the first. Only the first time the list gets the focus */
    private static void starts(ListView l, int at, int air) {
        boolean[] done = new boolean[1];
        Runnable go = () -> { if (done[0]) return; done[0] = true; l.post(() -> l.setSelectionFromTop(at, at == 0 ? 0 : air)); };
        View.OnFocusChangeListener was = l.getOnFocusChangeListener();
        l.setOnFocusChangeListener((v, has) -> { if (was != null) was.onFocusChange(v, has); if (has) go.run(); });
        if (l.isFocused()) go.run();
    }

    /** The buttons keep their full height, and what stands above them gives way: Android squeezes them under a long list */
    private static void tall(AlertDialog d) {
        for (int which : new int[] {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL}) {
            Button b = d.getButton(which);
            if (b == null || b.getVisibility() != View.VISIBLE || !(b.getParent() instanceof ViewGroup)) continue;
            ViewGroup bar = (ViewGroup) b.getParent();
            bar.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int high = bar.getMeasuredHeight();
            bar.setMinimumHeight(high);
            if (bar.getParent() instanceof ViewGroup) ((ViewGroup) bar.getParent()).setMinimumHeight(high);
            return;
        }
    }

    /** Several can be chosen: "Done", and how many at the left of the buttons, as in Skewer's own window */
    private static void several(Activity a, AlertDialog d) {
        ListView l = d.getListView();
        Button done = d.getButton(AlertDialog.BUTTON_POSITIVE);
        if (done == null || !(done.getParent() instanceof LinearLayout)) return;
        if ("OK".contentEquals(done.getText())) done.setText("Done");
        for (int i = 0; i < l.getAdapter().getCount(); i++) l.getAdapter().getView(i, null, l);   // Android marks a row as chosen only once it is made: all of them count
        LinearLayout bar = (LinearLayout) done.getParent();
        for (int i = 0; i < bar.getChildCount(); i++) if (!(bar.getChildAt(i) instanceof Button) && bar.getChildAt(i).getLayoutParams() instanceof LinearLayout.LayoutParams) ((LinearLayout.LayoutParams) bar.getChildAt(i).getLayoutParams()).weight = 0;   // the number takes the room Android leaves between the buttons
        TextView n = new TextView(a);
        n.setTextColor(SkewerMenuLook.c(0xFFB0B3B8));
        n.setTextSize(14);
        n.setTypeface(PUi.face(500));
        n.setSingleLine(true);
        n.setText(l.getCheckedItemCount() + " selected");
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        p.setMarginStart(PUi.dp(a, 8));
        p.gravity = android.view.Gravity.CENTER_VERTICAL;
        bar.addView(n, 0, p);
        bar.getViewTreeObserver().addOnPreDrawListener(() -> { String now = l.getCheckedItemCount() + " selected"; if (!now.contentEquals(n.getText())) n.setText(now); return true; });
    }

    /** The kit's ember dot as Peanuts' windows can hold it: lit with its glow, or a coal */
    private static final class Ember extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private final boolean lit;
        Ember(Activity a, boolean lit) { dp = a.getResources().getDisplayMetrics().density; this.lit = lit; }
        @Override public void draw(android.graphics.Canvas c) {
            float x = getBounds().exactCenterX(), y = getBounds().exactCenterY();
            int ember = SkewerMenuLook.c(0xFFFFD54F);
            if (lit) { p.setColor(ember & 0x00FFFFFF | 0x40000000); c.drawCircle(x, y, 8 * dp, p); }
            p.setColor(lit ? ember : SkewerMenuLook.own(app.hearth.skewer.FireHud.COAL, SkewerMenuLook.coal));
            c.drawCircle(x, y, 4.5f * dp, p);
        }
        @Override public int getIntrinsicWidth() { return Math.round(20 * dp); }
        @Override public int getIntrinsicHeight() { return Math.round(20 * dp); }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private static final java.util.regex.Pattern GONE = java.util.regex.Pattern.compile("(/\\S.*?) is not there(?: \\(the frontend sent .*\\))?\\.?");

    /** A game that could not start, in Skewer's words: Peanuts names the path a frontend sent, once as it was and once as it was read */
    private static void words(AlertDialog d, TextView title, TextView message) {
        if (title == null || !title.getText().toString().startsWith("Cannot start ")) return;
        String game = title.getText().toString().substring("Cannot start ".length());
        title.setText((game.equals("the game") ? "The game" : game) + " can\u2019t start");
        if (message != null) {
            java.util.regex.Matcher m = GONE.matcher(message.getText());
            if (m.matches()) message.setText("Its file isn\u2019t there any more: " + m.group(1).replaceFirst("^/storage/emulated/0/", "") + ". If it is on a card, put the card in, then start it again.");
        }
        Button ok = d.getButton(AlertDialog.BUTTON_POSITIVE);
        if (ok != null && "OK".contentEquals(ok.getText())) ok.setText("Close");
    }
}
