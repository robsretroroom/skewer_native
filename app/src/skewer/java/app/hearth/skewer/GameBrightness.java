package app.hearth.skewer;

import android.app.Activity;
import android.provider.Settings;
import android.view.WindowManager;
import java.lang.ref.WeakReference;

/**
 * The slider "Brightness" of the quick menu (Display, This device). It is the brightness of the running game's window and nothing else: Android's own stays as
 * it is, no permission is asked for, and nothing is saved. The value lives in the window alone, so with the game it is gone, and the next one starts with Android's.
 */
public final class GameBrightness {
    private GameBrightness() { }

    /** The slider's places: 5% to 100%, never dark */
    public static final int STEPS = 19;
    private static WeakReference<Activity> game = new WeakReference<>(null);
    /** A second screen that matches this one's brightness (CompanionPage), told while the slider is used */
    private static WeakReference<Runnable> second = new WeakReference<>(null);

    public static String words(int step) { return (step + 1) * 5 + "%"; }

    /** Where the slider stands: the window's own brightness, or Android's while it has none */
    public static int step(Activity a) {
        float now = a.getWindow().getAttributes().screenBrightness;
        if (now < 0) { int most = max(); now = Settings.System.getInt(a.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, most / 2) / (float) most; }
        return Math.max(0, Math.min(STEPS, Math.round(now * 20) - 1));
    }

    /** The panel's full scale, not 255 everywhere (as in CompanionPage) */
    private static int max() {
        android.content.res.Resources s = android.content.res.Resources.getSystem();
        int id = s.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android");
        return id != 0 ? Math.max(1, s.getInteger(id)) : 255;
    }

    public static void set(Activity a, int step) { put(a, (step + 1) / 20f); }

    /** What the window has now, to put back when the slider is left without a choice */
    public static Runnable was(Activity a) { float v = a.getWindow().getAttributes().screenBrightness; return () -> put(a, v); }

    private static void put(Activity a, float value) {
        WindowManager.LayoutParams p = a.getWindow().getAttributes();
        p.screenBrightness = value;
        a.getWindow().setAttributes(p);
        game = new WeakReference<>(a);
        Runnable r = second.get();
        if (r != null) r.run();
    }

    /** The running game's own brightness; less than 0: none, Android's counts */
    public static float own() {
        Activity a = game.get();
        return a == null || a.isFinishing() || a.isDestroyed() ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE : a.getWindow().getAttributes().screenBrightness;
    }

    public static void follow(Runnable r) { second = new WeakReference<>(r); }
}
