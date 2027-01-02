package dev.peanuts.controllers;

import android.app.Activity;
import android.graphics.Color;
import android.view.View;

import java.util.HashSet;
import java.util.Set;

/** What Skewer's own drawing of a controller and its set-up page need to know of Peanuts' Controllers screen. */
public final class SkewerPads {
    private SkewerPads() {}

    /** What a drawing shows now. own: the device's built-in controls or a controller nobody knows, which Skewer draws as Ember's handheld */
    public static final class Look {
        public boolean own;
        public final Set<String> lit = new HashSet<>();
        /** The part to press ("l", "south", "ls-right"), null for none */
        public String pulse;
        public float lx, ly, rx, ry;
        public boolean shoulders;
    }

    public static boolean is(View v) { return v instanceof PadView; }

    public static Look look(View v) {
        PadView p = (PadView) v;
        Look l = new Look();
        l.own = p.kind.equals("generic") || p.kind.equals("thor");
        for (int i = 0; i < PadArt.PARTS.length && i < p.live.on.length; i++) if (p.live.on[i]) l.lit.add(PadArt.PARTS[i]);
        if (p.live.lt > 0.3f) l.lit.add("zl");
        if (p.live.rt > 0.3f) l.lit.add("zr");
        l.lx = p.live.lx; l.ly = p.live.ly; l.rx = p.live.rx; l.ry = p.live.ry;
        if (p.live.pulsePart >= 0 && p.live.pulsePart < PadArt.PARTS.length)
            l.pulse = PadArt.PARTS[p.live.pulsePart] + (p.live.pulseDir >= 0 ? new String[] {"-up", "-down", "-left", "-right"}[p.live.pulseDir] : "");
        l.shoulders = p.live.shoulder();
        return l;
    }

    /**
     * Where each button sits, for the picture alone (what a button is called stays PadSetup.parts): what the controller's own set-up found; else, on the handheld's own or an unknown
     * controller, the player's answer to "Where is that button?" (SkewerLook.place); else as Peanuts has it. d: null for no controller
     */
    public static java.util.Map<String, String> seated(android.content.Context c, String kind, android.view.InputDevice d, String found) {
        boolean own = kind.equals("generic") || kind.equals("thor"), known = found != null && found.matches("(?s).*BUTTON_[ABXY]=.*");
        String places = own && !known ? app.hearth.skewer.SkewerLook.places(c) : "";
        return PadSetup.parts(kind, d == null ? 0 : d.getVendorId(), d == null ? 0 : d.getProductId(), places.isEmpty() ? found : found == null || found.isEmpty() ? places : places + "," + found);
    }

    // ---- The set-up ----

    public static final int PAGE = 0, BUTTONS = 1, STICKS = 2, WIZARD = 3, DONE = 4, TEST = 5;

    public static int mode(Activity a) { return a instanceof ControllersActivity ? ((ControllersActivity) a).mode : PAGE; }

    /** Every press of the controller is an answer or only lights the drawing: Peanuts' screen takes it, not Skewer's focus */
    public static boolean takes(Activity a) {
        if (!(a instanceof ControllersActivity)) return false;
        ControllersActivity c = (ControllersActivity) a;
        return c.mode == WIZARD || c.mode == DONE || c.mode == TEST || c.mode == BUTTONS && c.capture != null;
    }

    /** A press or a stick of the shown controller lights its drawing, while Skewer's own focus uses the buttons */
    public static void lights(Activity a, android.view.KeyEvent e) { if (a instanceof ControllersActivity) for (PadView v : ((ControllersActivity) a).views) v.key(e); }
    public static void moves(Activity a, android.view.MotionEvent e) { if (a instanceof ControllersActivity) for (PadView v : ((ControllersActivity) a).views) v.motion(e); }

    /** The set-up's groups: the name, and 2 behind it, 1 there now, 0 to come */
    public static java.util.List<kotlin.Pair<String, Integer>> groups(Activity a) {
        java.util.List<kotlin.Pair<String, Integer>> out = new java.util.ArrayList<>();
        SetupSteps w = a instanceof ControllersActivity ? ((ControllersActivity) a).wizard : null;
        if (w == null) return out;
        for (int g = 0; g < SetupSteps.GROUP_START.length; g++) out.add(new kotlin.Pair<>(w.groupName(g), w.done() || g < w.group() ? 2 : g == w.group() ? 1 : 0));
        return out;
    }

    /** The step that waits now, from 1, and how many there are */
    public static int[] step(Activity a) {
        SetupSteps w = a instanceof ControllersActivity ? ((ControllersActivity) a).wizard : null;
        return w == null ? new int[] {0, 1} : new int[] {Math.min(w.at() + 1, w.count()), w.count()};
    }

    // ---- The other controllers' drawings (davdxpx, Peanuts Native), in Firelight's colours ----

    static PadArt warm(PadArt a) {
        for (int[] c : a.colours) if (c != null) for (int i = 0; i < c.length; i++) c[i] = warm(c[i]);
        return a;
    }

    /** A grey as a brown of the same lightness; a colour that is one stays */
    private static int warm(int c) {
        int r = Color.red(c), g = Color.green(c), b = Color.blue(c), max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (max - min > 48) return c;
        float y = (0.3f * r + 0.59f * g + 0.11f * b) / 255f;
        return Color.argb(Color.alpha(c), mix(0x0C, 0xFF, y), mix(0x07, 0xF3, y), mix(0x04, 0xE6, y));
    }
    private static int mix(int a, int b, float t) { return Math.round(a + (b - a) * (float) Math.pow(t, 1.08)); }
}
