package dev.peanuts.app;

import android.app.Activity;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import app.hearth.skewer.SkewerLook;
import app.hearth.skewer.ui.MenuTour;

/** Skewer: the quick menu's tour, once, in the first game that runs */
final class InGameTour {
    private InGameTour() {}

    static void start(GameActivity a, FrameLayout root) {
        SkewerPort.playing(a);
        if (SkewerLook.prefs(a).getBoolean("menu_tour_seen", false)) return;
        root.postDelayed(new Runnable() {
            int ready;
            @Override public void run() {
                if (a.isFinishing() || a.isDestroyed()) return;
                boolean plays = a.live() && dev.peanuts.ingame.Session.fps() > 5 && !dev.peanuts.ui.StartCover.takesPad() && !dev.peanuts.ingame.Pop.showing();
                ready = plays ? ready + 1 : 0;
                if (ready < 3) { root.postDelayed(this, 1000); return; }   // the game shows for a few seconds first
                MenuTour.start(a, new MenuTour.Host() {
                    @Override public void open() { InGamePanel.openTour(a, true); }
                    @Override public void close() { InGamePanel.openTour(a, false); }
                    @Override public Rect spot(String name) { return on(root, InGamePanel.tourView(name.equals("menu-tabs"))); }
                });
            }
        }, 4000);
    }

    /** Where a view really is on this window */
    static Rect on(View root, View v) {
        if (v == null || !v.isShown() || v.getWidth() == 0 || v.getRootView() != root.getRootView()) return null;
        int[] p = new int[2];
        v.getLocationOnScreen(p);
        return new Rect(p[0], p[1], p[0] + v.getWidth(), p[1] + v.getHeight());
    }
}
