package app.hearth.skewer;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AbsListView;
import android.widget.CompoundButton;
import android.widget.SeekBar;

import app.hearth.skewer.firelight.FireSound;
import app.hearth.skewer.firelight.FireSounds;

/**
 * The sounds of the quick menu and the small windows over a game. The game runs in a process of its own, so its sounds are loaded there too. Every press of a button or a finger
 * makes one sound: what Peanuts' views say on the way (MenuFeel) is collected until the press is through, and the word that fits it is heard. Main thread only, but for the loading.
 */
public final class MenuSounds {
    private MenuSounds() {}

    private static final int NONE = 0, STEP = 1, GO = 2, BACK = 3, SIDE = 4, OTHER = 5;
    private static final int S_TAB = 1, S_SELECT = 2, S_BACK = 4, S_MOVE = 8, S_EDGE = 16;
    /** So long after a press what it led to (a window that opens, the menu that goes) has no sound of its own, as in the app (Popups). */
    private static final long SAME = 300;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Whether this is the game's process. */
    public static boolean here() { String p = Application.getProcessName(); return p != null && p.endsWith(":game"); }

    /** As the game's screen is made: away from the main thread and behind everything else, so the start doesn't stutter; the menu's first opening has its sound. */
    public static void load(Context c) {
        if (!here()) return;
        Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
        Thread t = new Thread(() -> FireSounds.INSTANCE.init(app, FireSound.Select), "menu-sounds");
        t.setPriority(Thread.MIN_PRIORITY);   // the kit's own thread, which makes and loads them, has it from this one
        t.start();
    }

    // ---- One press

    private static int kind, got;
    private static boolean moved, held, free, slides, on;
    private static long last = -SAME;
    private static final Runnable END = MenuSounds::end;

    private static void begin(int what, boolean repeat) {
        end();
        if (!here() || what == NONE) return;
        kind = what; held = repeat; got = 0; moved = free = slides = false; on = FireSounds.INSTANCE.getEnabled();
    }

    /** A button of a controller that a menu or a window takes; from: what has the focus; ab: its confirm and back keys. Ends by itself once the button is through. */
    public static void key(KeyEvent e, View from, int[] ab) {
        if (e.getAction() != KeyEvent.ACTION_DOWN) return;
        int k = e.getKeyCode(), way = way(k);
        boolean repeat = e.getRepeatCount() > 0;
        if (way != 0) step(from, way, repeat);
        else if (repeat) return;
        else begin(k == ab[0] || k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER ? GO : k == ab[1] || k == KeyEvent.KEYCODE_ESCAPE ? BACK
                : k == KeyEvent.KEYCODE_BUTTON_L1 || k == KeyEvent.KEYCODE_BUTTON_R1 ? SIDE : OTHER, false);
        after();
    }

    /** A step of the focus: a key, the stick or a direction that is held; way: View.FOCUS_UP and the others. */
    public static void step(View from, int way, boolean repeat) {
        begin(STEP, repeat);
        if (kind == NONE) return;
        slides = from instanceof SeekBar && (way == View.FOCUS_LEFT || way == View.FOCUS_RIGHT);
        int by = way == View.FOCUS_UP || way == View.FOCUS_LEFT ? -1 : 1;
        for (Object v = from; v instanceof View && !free; v = ((View) v).getParent()) free = way == View.FOCUS_UP || way == View.FOCUS_DOWN ? ((View) v).canScrollVertically(by) : ((View) v).canScrollHorizontally(by);
        after();
    }

    private static int way(int k) {
        return k == KeyEvent.KEYCODE_DPAD_UP ? View.FOCUS_UP : k == KeyEvent.KEYCODE_DPAD_DOWN ? View.FOCUS_DOWN : k == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT : k == KeyEvent.KEYCODE_DPAD_RIGHT ? View.FOCUS_RIGHT : 0;
    }

    /** Android moves the focus after the window's own views had the key, still in the same turn: so the press ends with the next one. */
    private static void after() { MAIN.removeCallbacks(END); if (kind != NONE) MAIN.postAtFrontOfQueue(END); }

    private static void end() {
        MAIN.removeCallbacks(END);
        int k = kind;
        kind = NONE;
        if (k == NONE) return;
        FireSound s = null;
        boolean tab = (got & S_TAB) != 0, select = (got & S_SELECT) != 0, back = (got & S_BACK) != 0;
        if (tab && k != BACK) s = FireSound.Tab;
        else if (k == GO) s = back && !select ? FireSound.Back : FireSound.Select;
        else if (k == BACK) s = select && !back ? FireSound.Select : FireSound.Back;   // the button that was asked for, in "Button mapping"
        else if (k == SIDE) s = select ? FireSound.Select : FireSound.Edge;
        else if (k == STEP) {
            if (select) s = FireSound.Select;
            else if ((got & S_MOVE) != 0 || slides || moved && !held) s = FireSound.Move;
            else if ((got & S_EDGE) != 0 || !moved && !free && !held) s = FireSound.Edge;
        } else s = select ? FireSound.Select : back ? FireSound.Back : null;
        if (s == null) return;
        heard();
        boolean off = on && !FireSounds.INSTANCE.getEnabled();   // the press that switches the sounds off is the last that is heard, as in the app
        if (off) FireSounds.INSTANCE.setEnabled(true);
        SkewerLook.sound(s);
        if (off) FireSounds.INSTANCE.setEnabled(false);
    }

    private static void heard() { last = SystemClock.uptimeMillis(); app.hearth.skewer.ui.Focused.INSTANCE.setPressed(last); }   // Skewer's own windows over the game ask for it too

    /** The focus moved, also where that has no sound because a direction is held. */
    public static void moved() { moved = true; }

    /** Whether a press of a menu or a window is on its way. */
    public static boolean pressing() { return kind != NONE; }

    /** What one of Peanuts' views says (UiTones). True in the game's process: it is dealt with here. */
    static boolean say(String word) {
        if (!here()) return false;
        int w = word.equals("TAB") ? S_TAB : word.equals("BACK") || word.equals("CLOSE") ? S_BACK : word.equals("MOVE") ? S_MOVE : word.equals("EDGE") ? S_EDGE : word.equals("DONE") || word.equals("REJECT") ? 0 : S_SELECT;
        if (w == 0) return true;   // the chime: never over a game
        if (kind != NONE) { got |= w; return true; }
        // by itself: a window that opens after a press has the press's sound already
        long since = SystemClock.uptimeMillis() - last;
        if (since >= 0 && since < (w == S_MOVE ? SAME / 2 : SAME)) return true;
        if (w != S_MOVE) heard();
        SkewerLook.sound(w == S_TAB ? FireSound.Tab : w == S_BACK ? FireSound.Back : w == S_MOVE ? FireSound.Move : w == S_EDGE ? FireSound.Edge : FireSound.Select);
        return true;
    }

    /** A press that one of Skewer's own screens over the game took (Paused). */
    public static void now(FireSound s) { end(); if (!here()) return; heard(); SkewerLook.sound(s); }

    // ---- A finger

    private static float x, y;

    /** Around what root does with a touch: a tap on something that answers is a press. */
    public static void touch(View root, MotionEvent e) {
        if (!here()) return;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x = e.getRawX(); y = e.getRawY(); return; }
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return;
        int slop = ViewConfiguration.get(root.getContext()).getScaledTouchSlop();
        if (Math.abs(e.getRawX() - x) > slop || Math.abs(e.getRawY() - y) > slop || e.getEventTime() - e.getDownTime() >= ViewConfiguration.getLongPressTimeout()) return;
        View hit = hit(root, Math.round(x), Math.round(y));
        if (hit == null || hit instanceof androidx.compose.ui.platform.AbstractComposeView) return;   // Skewer's own make their sounds themselves
        begin(GO, false);
        MAIN.removeCallbacks(END);
        root.post(() -> MAIN.post(END));   // Android presses it only after the touch is through
    }

    private static View hit(View v, int x, int y) {
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        if (v.getVisibility() != View.VISIBLE || x < at[0] || y < at[1] || x >= at[0] + v.getWidth() || y >= at[1] + v.getHeight()) return null;
        if (v instanceof androidx.compose.ui.platform.AbstractComposeView) return v;
        if (v instanceof ViewGroup) for (int i = ((ViewGroup) v).getChildCount() - 1; i >= 0; i--) {
            View c = hit(((ViewGroup) v).getChildAt(i), x, y);
            if (c != null) return c;
        }
        if (v.isEnabled() && (v.hasOnClickListeners() || v instanceof CompoundButton || v instanceof AbsListView || v instanceof SeekBar)) return v;
        return null;
    }

    // ---- A window

    /** A window over the game: its buttons and touches, before it deals with them. ab: the confirm and back keys of the controller a key came from. */
    public static void window(Window w, java.util.function.IntFunction<int[]> ab) {
        Window.Callback own = w.getCallback();
        if (own == null || !here()) return;
        w.setCallback((Window.Callback) java.lang.reflect.Proxy.newProxyInstance(Window.Callback.class.getClassLoader(), new Class<?>[] {Window.Callback.class}, (p, m, a) -> {
            if (m.getName().equals("dispatchKeyEvent")) windowKey((KeyEvent) a[0], w.getCurrentFocus(), ab);
            else if (m.getName().equals("dispatchTouchEvent")) touch(w.getDecorView(), (MotionEvent) a[0]);
            try { return m.invoke(own, a); } catch (java.lang.reflect.InvocationTargetException x) { throw x.getCause(); }
        }));
    }

    /** Android presses what has the focus as A is let go, so that is when it counts there. */
    static void windowKey(KeyEvent e, View focus, java.util.function.IntFunction<int[]> ab) {
        int[] keys = ab.apply(e.getDeviceId());
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_BACK) { if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled()) { begin(BACK, false); after(); } return; }
        if (k != keys[0] && k != KeyEvent.KEYCODE_DPAD_CENTER && k != KeyEvent.KEYCODE_ENTER) { key(e, focus, keys); return; }
        if (e.getAction() == KeyEvent.ACTION_UP) { if (focus != null && focus.isPressed()) { begin(GO, false); after(); } }
        else if (e.getRepeatCount() == 0) { begin(OTHER, false); after(); }   // a window that waits for a button takes it here
    }
}
