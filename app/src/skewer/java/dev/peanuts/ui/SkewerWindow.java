package dev.peanuts.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.hearth.skewer.SkewerLook;
import app.hearth.skewer.SkewerMenuLook;

/**
 * A dialog that keeps its own window (over a game, and where no screen of Skewer's shows) as the kit's dialogs look: the solid card with its fine edge, the
 * dimming, the serif title, and buttons as pills. The focus is FireFocus' as everywhere.
 */
final class SkewerWindow {
    private SkewerWindow() {}

    static void dress(Activity a, AlertDialog d, TextView title, TextView message) {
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
        if (SkewerSheets.several(d)) embers(a, d.getListView());
        for (int which : new int[] {AlertDialog.BUTTON_NEUTRAL, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE}) {
            Button b = d.getButton(which);
            if (b == null) continue;
            b.setAllCaps(false);
            b.setTextSize(15);
            b.setLetterSpacing(0);
            b.setTypeface(PUi.face(600));
            // the main action beside another one is in the accent, as in the kit's dialogs; one to think about stays quiet
            boolean main = which == AlertDialog.BUTTON_POSITIVE && d.getButton(AlertDialog.BUTTON_NEGATIVE) != null && d.getButton(AlertDialog.BUTTON_NEGATIVE).getText().length() > 0 && !SkewerSheets.careful(String.valueOf(b.getText()));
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
    }

    /** Several can be chosen: a lit ember or a coal at the start of every row, in place of Android's boxes */
    private static void embers(Activity a, android.widget.ListView l) {
        l.setOnHierarchyChangeListener(new android.view.ViewGroup.OnHierarchyChangeListener() {
            @Override public void onChildViewAdded(android.view.View in, android.view.View v) {
                if (!(v instanceof android.widget.CheckedTextView)) return;
                android.graphics.drawable.StateListDrawable s = new android.graphics.drawable.StateListDrawable();
                s.addState(new int[] {android.R.attr.state_checked}, new Ember(a, true));
                s.addState(new int[0], new Ember(a, false));
                ((android.widget.CheckedTextView) v).setCheckMarkDrawable(null);
                ((android.widget.CheckedTextView) v).setCompoundDrawablesRelativeWithIntrinsicBounds(s, null, null, null);
            }
            @Override public void onChildViewRemoved(android.view.View in, android.view.View v) { }
        });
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
