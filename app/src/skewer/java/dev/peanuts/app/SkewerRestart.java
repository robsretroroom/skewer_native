package dev.peanuts.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

/** Skewer anew after a backup was restored: what Peanuts and Skewer keep in memory would else be written over it. */
public final class SkewerRestart {
    private SkewerRestart() {}

    /** Why nothing can be restored now, null when it can: a game or a build uses the settings and writes them */
    public static String busy(Context c) {
        SkewerSwitch.Now n = SkewerSwitch.now(c);
        return n != null ? "Stop " + n.name + " first" : dev.peanuts.build.BuildPipeline.busy() ? "A game is being built. Restore when it is done" : null;
    }

    public static void now(Activity a) {
        a.startActivity(new Intent(a, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        a.finishAffinity();
        Runtime.getRuntime().exit(0);
    }
}
