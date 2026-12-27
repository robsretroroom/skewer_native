package dev.peanuts.ingame;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;

/**
 * The question before something is lost (Paul's decision): the focus starts on the button to stay, and the one that does it has the words of the button that asked. Over a game it is a window
 * of its own, as "Stop the game?"; in the library Skewer's popup host draws it (SkewerSheets).
 */
public final class SkewerAsk {
    private SkewerAsk() {}

    public static void ask(Activity a, String title, String words, String stay, String yes, Runnable go) {
        if (a.isFinishing() || a.isDestroyed()) return;
        dev.peanuts.ui.Sheet s = new dev.peanuts.ui.Sheet(a, dev.peanuts.app.R.style.Theme_Peanuts_Dialog_Game);
        s.setTitle(title).setMessage(words);
        s.setPositiveButton(yes, (d, w) -> go.run()).setNegativeButton(stay, null);
        stays(a, Pop.show(a, s, 520, null));
    }

    /** The focus on the button that changes nothing */
    public static void stays(Activity a, AlertDialog d) {
        View no = d.getButton(AlertDialog.BUTTON_NEGATIVE);
        if (no != null) no.post(() -> { if (Pop.padUsed(a)) no.requestFocusFromTouch(); else no.requestFocus(); });
    }

    public static void goBack(Activity a, Runnable go) { ask(a, "Go back to this save?", "What you did since your last save in the game is lost. Your save of now stays in the list.", "Cancel", "Go back", go); }
    public static void resetButtons(Activity a, boolean oneGame, Runnable go) {
        ask(a, "Reset to default?", oneGame ? "The buttons you changed for this game are lost. It follows the mapping for every game again."
                : "The buttons you changed are lost. Every game without its own mapping uses the default again.", "Cancel", "Reset to default", go);
    }
    public static void cancelBuild(Activity a, String name, Runnable go) {
        ask(a, "Cancel the build?", (name.isEmpty() ? "The game" : name) + " can\u2019t be played until its build is finished. What is done so far stays for later.", "Keep building", "Cancel the build", go);
    }
    public static void restartOnline(Activity a, Runnable go) { ask(a, "Restart online?", "The game starts again. What you did since your last save in the game is lost.", "Cancel", "Restart online", go); }
}
