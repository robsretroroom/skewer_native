package dev.peanuts.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.hearth.skewer.ui.PageItem;
import app.hearth.skewer.ui.Popup;
import app.hearth.skewer.ui.PopupButton;
import app.hearth.skewer.ui.PopupFacts;
import app.hearth.skewer.ui.Popups;

/**
 * Peanuts' dialogs in Skewer's popup host. Every one is built by Sheet; its create() asks here. Where a screen of Skewer's shows, the dialog's own window stays, out of sight and without
 * touch or focus, so all it does goes on as before (its timers, dismiss, cancel); the host draws what it says, and a press there is a press here.
 */
final class SkewerSheets {
    private SkewerSheets() {}
    private static final int NEVER = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;

    /** Words that make a yes something to think about: the focus starts on Cancel */
    static boolean careful(String yes) { return yes.matches("(?i)(delete|remove|reset|clear|stop|forget|erase|replace|restore|overwrite|build anyway|try anyway|get it anyway|play anyway|turn on|yes|leave|sign out|disconnect|go back|cancel the build|restart online).*"); }

    /** A button that only closes a window whose list closes it as well: such a window has none (B, Back and a tap beside it close it). Where something is confirmed, Cancel stays */
    static boolean idle(AlertDialog d, String label) {
        if (d.getListView() == null || several(d) || !label.matches("(?i)cancel|close")) return false;
        Button yes = d.getButton(DialogInterface.BUTTON_POSITIVE);
        return yes == null || !String.valueOf(yes.getText()).trim().matches("(?i)ok|done|save");
    }

    /** Peanuts' questions with rows of their own, where choosing closes them too: no button either */
    private static boolean asks(TextView title) { return title != null && String.valueOf(title.getText()).matches("Firmware|Add a folder"); }

    /** Peanuts' windows before one of Android's own pages for a permission: the words of every app's ("Not now", "Continue") */
    private static boolean permits(TextView title) { return title != null && String.valueOf(title.getText()).matches("Allow (file access|alarms)"); }

    /** Whether several entries of its list can be chosen */
    static boolean several(AlertDialog d) { return d.getListView() != null && d.getListView().getChoiceMode() == ListView.CHOICE_MODE_MULTIPLE; }

    /** Start is the main button of a window where several can be chosen; true when the key was that */
    static boolean start(AlertDialog d, int key, android.view.KeyEvent e) {
        if (key != android.view.KeyEvent.KEYCODE_BUTTON_START || !several(d)) return false;
        Button b = d.getButton(DialogInterface.BUTTON_POSITIVE);
        if (e.getAction() == android.view.KeyEvent.ACTION_UP && b != null && b.isEnabled()) b.performClick();
        return true;
    }

    static void made(Context c, AlertDialog d, TextView title, TextView message, View content, boolean closes) {
        android.app.Activity a = activity(c);
        Window w = d.getWindow();
        if (a == null || w == null) return;
        if (!Popups.hosts(a)) { SkewerWindow.dress(a, d, title, message, content, closes); return; }
        w.addFlags(NEVER);
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND | WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
        w.setWindowAnimations(0);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.alpha = 0f;
        w.setAttributes(lp);
        List<PageItem>[] rows = new List[1];
        int[] count = {-1};
        KitVersions kits = SkewerKitVersions.in(content);
        Popup p = new Popup(a, () -> read(d, title, content, rows, count, kits), () -> cancel(d));
        p.setRaw(d::dispatchKeyEvent);
        p.setMoves(d::dispatchGenericMotionEvent);
        p.setWaits(() -> waits(title, content));
        w.getDecorView().addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { v.post(() -> { w.addFlags(NEVER); if (d.isShowing()) Popups.open(p); }); }   // after what the caller still sets on it: some ask for the focus back, and an unseen window that has it swallows every button
            @Override public void onViewDetachedFromWindow(View v) { Popups.closed(p); }
        });
    }

    /** A window that waits for a press on the controller: no button means anything else there */
    static boolean waits(TextView title, View content) {
        String t = title == null ? "" : String.valueOf(title.getText());
        return t.equals("Press a button") || t.equals("Button mapping") && waits(content);
    }

    /** The button mapping waits for the button to put there */
    private static boolean waits(View v) {
        if (v == null) return false;
        if (v instanceof TextView) return String.valueOf(((TextView) v).getText()).startsWith("Press the button for ");
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (waits(((ViewGroup) v).getChildAt(i))) return true;
        return false;
    }

    private static void cancel(AlertDialog d) {
        Button no = d.getButton(DialogInterface.BUTTON_NEGATIVE);
        if (d.isShowing()) d.onBackPressed();   // as Back: one that is not cancelable stays
        if (d.isShowing() && no != null && no.isEnabled() && no.getVisibility() == View.VISIBLE && SkewerMirror.words(no.getText()).matches("(?i)cancel|close|not now|later")) no.performClick();
    }

    private static PopupFacts read(AlertDialog d, TextView title, View content, List<PageItem>[] rows, int[] count, KitVersions kits) {
        if (kits != null) return new PopupFacts(app.hearth.skewer.ui.WordsKt.VERSIONS, SkewerKitVersions.items(kits), new ArrayList<>(), -1);
        List<PageItem> items = content instanceof ViewGroup ? SkewerMirror.read((ViewGroup) content, 0) : new ArrayList<>();
        ListView l = d.getListView();
        int chosen = -1;
        boolean choice = false, several = several(d);
        if (l != null && l.getAdapter() != null) {
            ListAdapter ad = l.getAdapter();
            if (rows[0] == null || count[0] != ad.getCount()) {
                count[0] = ad.getCount();
                rows[0] = new ArrayList<>();
                for (int i = 0; i < ad.getCount(); i++) rows[0].add(SkewerMirror.entry(ad.getView(i, null, l), l, i));
            }
            choice = l.getChoiceMode() == ListView.CHOICE_MODE_SINGLE;
            for (int i = 0; i < rows[0].size(); i++) {
                PageItem p = rows[0].get(i).copy();
                if (l.getChoiceMode() != ListView.CHOICE_MODE_NONE) { boolean on = l.isItemChecked(i); if (choice) { p.picked = on; if (on) chosen = items.size(); } else p.picked = on; }   // several can be chosen: a lit ember or a coal on every row
                items.add(p);
            }
        }
        List<PopupButton> buttons = new ArrayList<>();
        for (int which : new int[] {DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL, DialogInterface.BUTTON_POSITIVE}) {
            Button b = d.getButton(which);
            String s = b == null || b.getVisibility() != View.VISIBLE ? "" : SkewerMirror.words(b.getText());
            if (!s.isEmpty() && !idle(d, s) && !(s.equals("Cancel") && asks(title))) buttons.add(new PopupButton(permits(title) ? (which == DialogInterface.BUTTON_POSITIVE ? "Continue" : "Not now") : choice && s.equals("Cancel") ? "Close" : s, which == DialogInterface.BUTTON_POSITIVE, b.isEnabled(), which == DialogInterface.BUTTON_POSITIVE && (careful(s) || title != null && String.valueOf(title.getText()).endsWith(app.hearth.skewer.ui.WordsKt.RUNS)), b::performClick));
        }
        PopupFacts f = new PopupFacts(title == null ? "" : SkewerMirror.words(title.getText()), items, buttons, chosen);
        f.several = several;
        return f;
    }

    static android.app.Activity activity(Context c) {
        while (c instanceof android.content.ContextWrapper) { if (c instanceof android.app.Activity) return (android.app.Activity) c; c = ((android.content.ContextWrapper) c).getBaseContext(); }
        return null;
    }
}
