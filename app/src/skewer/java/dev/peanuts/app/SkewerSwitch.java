package dev.peanuts.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * A game still runs and another one is started: the question Cauldron asks too, "... is still running", from Hearth over the game itself and from the library over the library. The same game
 * simply carries on, as Peanuts does it. Peanuts itself only says to stop it by hand (GameActivity.onNewIntent). A game of a Switch saves only inside itself, so nothing here promises to save.
 */
public final class SkewerSwitch {
    private SkewerSwitch() {}
    private static final String CLOSE = "app.hearth.skewer.CLOSE_GAME", ASK = "skewer_ask", AFTER = "skewer_after";
    private static final Handler UI = new Handler(Looper.getMainLooper());

    // ---- Which game runs: the game's process writes it down as its screen opens

    /** The game that runs now, null for none */
    static final class Now {
        final int pid; final String id, name;
        Now(int pid, String id, String name) { this.pid = pid; this.id = id; this.name = name; }
    }

    private static File note(Context c) { return new File(c.getFilesDir(), "skewer-running.txt"); }

    static String write(int pid, String id, String name) { return pid + "\n" + id + "\n" + (name == null ? "" : name.replace('\n', ' ')); }
    static Now read(String s) {
        String[] l = s.split("\n", 3);
        if (l.length < 2 || !l[0].matches("[0-9]{1,9}") || l[1].isEmpty()) return null;
        return new Now(Integer.parseInt(l[0]), l[1], l.length > 2 && !l[2].trim().isEmpty() ? l[2].trim() : "Your game");
    }

    static Now now(Context c) {
        try {
            File f = note(c);
            Now n = f.isFile() ? read(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8)) : null;
            return n != null && ExitWatch.alive(c, n.pid) && dev.peanuts.GameReturn.processAlive(c, ":game", n.pid) ? n : null;
        } catch (java.io.IOException e) { return null; }
    }

    private static boolean heard;
    private static java.lang.ref.WeakReference<GameActivity> screen = new java.lang.ref.WeakReference<>(null);

    /** GameActivity.onCreate */
    @SuppressWarnings("deprecation")
    static void runs(GameActivity a) {
        Intent asked = a.getIntent().getParcelableExtra(ASK);
        if (asked != null) {   // the game ended in the very moment it was to be asked: the new one simply starts
            a.startActivity(new Intent(asked).setClass(a, FrontendLaunch.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra(AFTER, Process.myPid()));
            Process.killProcess(Process.myPid());
            return;
        }
        screen = new java.lang.ref.WeakReference<>(a);
        try { Files.write(note(a).toPath(), write(Process.myPid(), String.valueOf(a.getIntent().getStringExtra("title_id")), a.getIntent().getStringExtra("name")).getBytes(StandardCharsets.UTF_8)); }
        catch (java.io.IOException e) { android.util.Log.w("skewer", "which game runs was not written down", e); }
        if (heard) return;
        heard = true;
        a.getApplicationContext().registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { close(screen.get()); }
        }, new IntentFilter(CLOSE), Context.RECEIVER_NOT_EXPORTED);
    }

    /** Ends the game as Stop the game does (InGamePanel) */
    private static void close(GameActivity a) {
        if (a != null) {
            Native.note("closed for another game");
            ExitWatch.stopped();
            dev.peanuts.online.OnlineBeat.end(a);
            dev.peanuts.launch.PlayTime.stopped(a);
            dev.peanuts.ingame.Session.save();
            a.backToFrontend();
        }
        Process.killProcess(Process.myPid());
    }

    // ---- From the library

    static String title(String old) { return old + app.hearth.skewer.ui.WordsKt.RUNS; }
    static String words(String next) { return "Close it and start " + (next == null || next.isEmpty() ? "the new game" : next) + "? What you did since your last save in the game is lost."; }

    /** MainActivity.startWithDriver, before anything is written down: true, another game runs, and go comes once the player chose Start and that game is gone */
    static boolean asks(Activity a, Game next, Runnable go) {
        Now n = now(a);
        if (n == null || n.id.equalsIgnoreCase(next.titleId)) return false;
        new dev.peanuts.ui.Sheet(a).setTitle(title(n.name)).setMessage(words(next.name)).setNegativeButton("Cancel", null)
                .setPositiveButton("Start", (d, w) -> {
                    a.sendBroadcast(new Intent(CLOSE).setPackage(a.getPackageName()).addFlags(Intent.FLAG_RECEIVER_FOREGROUND));
                    gone(a, n.pid, () -> { if (!a.isFinishing() && !a.isDestroyed()) go.run(); });
                }).show();
        return true;
    }

    /** Once this process is gone; one that does not go by itself within two seconds is ended */
    private static void gone(Context c, int pid, Runnable then) {
        Context app = c.getApplicationContext();
        long t0 = SystemClock.uptimeMillis();
        UI.post(new Runnable() {
            boolean ended;
            @Override public void run() {
                long ms = SystemClock.uptimeMillis() - t0;
                if (!ExitWatch.alive(app, pid) || ms > 5000) { then.run(); return; }
                if (!ended && ms > 2000) { ended = true; Process.killProcess(pid); }
                UI.postDelayed(this, 40);
            }
        });
    }

    // ---- From Hearth

    /** FrontendLaunch.play: true, another game runs. It comes to the front and asks (asked); or this start is the one after its answer, and waits until that game is gone */
    static boolean asks(FrontendLaunch a, Game next, Runnable go) {
        int before = a.getIntent().getIntExtra(AFTER, 0);
        if (before > 0) {
            a.getIntent().removeExtra(AFTER);
            gone(a, before, () -> { if (!a.isFinishing() && !a.isDestroyed()) go.run(); });
            return true;
        }
        Now n = now(a);
        if (n == null || n.id.equalsIgnoreCase(next.titleId)) return false;
        String shown = a.getIntent().getStringExtra("title");
        a.startActivity(new Intent(a, GameActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra("title_id", next.titleId).putExtra("name", shown == null || shown.trim().isEmpty() ? next.name : shown.trim()).putExtra(ASK, new Intent(a.getIntent())));
        a.finish();
        a.overridePendingTransition(0, 0);
        return true;
    }

    private static AlertDialog shows;

    /** GameActivity.onNewIntent: the question over the paused game. False: not from Hearth, Peanuts' own words */
    @SuppressWarnings("deprecation")
    static boolean asked(GameActivity a, Intent i, Runnable hold, Runnable goOn) {
        Intent again = i.getParcelableExtra(ASK);
        if (again == null) return false;
        if (shows != null && shows.isShowing()) shows.dismiss();
        hold.run();
        app.hearth.skewer.ui.Handover.shows(a, again);   // the question is seen at once, not Roost's card
        dev.peanuts.ui.Sheet s = new dev.peanuts.ui.Sheet(a, R.style.Theme_Peanuts_Dialog_Game);
        s.setTitle(title(a.getIntent().getStringExtra("name"))).setMessage(words(i.getStringExtra("name")));
        Runnable back = () -> { a.moveTaskToBack(true); goOn.run(); };
        s.setPositiveButton("Start", (d, w) -> {
            a.startActivity(new Intent(again).setClass(a, FrontendLaunch.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra(AFTER, Process.myPid()));
            UI.postDelayed(() -> close(a), 120);   // the new start is in front by then
        }).setNegativeButton("Cancel", (d, w) -> back.run()).setOnCancelListener(d -> back.run());
        AlertDialog d = shows = dev.peanuts.ingame.Pop.show(a, s, 520, null);
        d.setCanceledOnTouchOutside(false);
        android.view.View no = d.getButton(AlertDialog.BUTTON_NEGATIVE);
        if (no != null) no.post(() -> { if (!a.getWindow().getDecorView().isInTouchMode()) no.requestFocusFromTouch(); else no.requestFocus(); });
        return true;
    }
}
