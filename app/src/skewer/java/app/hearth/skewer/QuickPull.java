package app.hearth.skewer;

import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import dev.peanuts.ingame.Look;

/**
 * A finger pulls the quick menu shut by its outer edge, held upright also by its row of tabs: the kit's fireQuickPull and FireQuickGrip (FireQuick.kt) for the
 * menu over a game, which is made of Android's views. Past a third of the way, or with a quick flick, it closes, else it slides back. Never by the inside:
 * sliders go sideways and lists up and down there. Taps go through. SidePanel hands its touches over.
 */
public final class QuickPull {
    /** The kit's numbers: let go past this share of the way, a flick per second, how far the area to grab reaches past the edge and into it */
    private static final float LET_GO = 1 / 3f;
    private static final int FLICK = 600, GRAB = 24, TABS = 79;

    private final ViewGroup panel;
    private final View sheet;
    private final boolean upright;
    private final Runnable close;
    private final int slop;
    private VelocityTracker speed;
    private float x0, y0, way;
    private boolean started, held;

    /** panel: the whole menu, its first child the dark behind; sheet: what moves */
    public QuickPull(ViewGroup panel, View sheet, boolean upright, Runnable close) {
        this.panel = panel; this.sheet = sheet; this.upright = upright; this.close = close;
        slop = ViewConfiguration.get(panel.getContext()).getScaledTouchSlop();
    }

    private int dp(int n) { return Look.dp(panel.getContext(), n); }
    private float reach() { return Math.max(1, upright ? sheet.getHeight() : sheet.getWidth()); }
    private float at() { return upright ? sheet.getTranslationY() : sheet.getTranslationX(); }

    private boolean grabs(float x, float y) {
        float l = sheet.getLeft() + sheet.getTranslationX(), t = sheet.getTop() + sheet.getTranslationY();
        return upright ? y >= t - dp(GRAB) && y <= t + dp(TABS) : x >= l - dp(GRAB) && x <= l + dp(GRAB);
    }

    /** onInterceptTouchEvent: true once the finger pulls; until then the touch stays with what is under it */
    public boolean intercept(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: begin(e); return false;
            case MotionEvent.ACTION_MOVE: return started && pulls(e);
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: end(); return false;
            default: return false;
        }
    }

    /** onTouchEvent: what nothing under the finger took, and everything once it pulls */
    public boolean touch(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: if (!started) begin(e); return started;
            case MotionEvent.ACTION_MOVE: if (started && pulls(e)) move(e); return started;
            case MotionEvent.ACTION_UP: if (held) let(e); end(); return true;
            case MotionEvent.ACTION_CANCEL: if (held) { held(false); back(); } end(); return true;
            default: return started;
        }
    }

    private void begin(MotionEvent e) {
        end();
        if (!grabs(e.getX(), e.getY())) return;
        started = true;
        x0 = e.getX(); y0 = e.getY();
        speed = VelocityTracker.obtain();
        speed.addMovement(e);
    }

    private boolean pulls(MotionEvent e) {
        if (held) return true;
        float dx = Math.abs(e.getX() - x0), dy = Math.abs(e.getY() - y0);
        if ((upright ? dy : dx) <= slop || (upright ? dx : dy) > (upright ? dy : dx)) return false;
        sheet.animate().cancel();
        scrim().animate().cancel();
        way = at();
        x0 = e.getX(); y0 = e.getY();
        held(true);
        return true;
    }

    private void move(MotionEvent e) {
        speed.addMovement(e);
        float to = Math.max(0, Math.min(reach(), way + (upright ? e.getY() - y0 : e.getX() - x0)));
        if (upright) sheet.setTranslationY(to); else sheet.setTranslationX(to);
        scrim().setAlpha(1 - to / reach());
    }

    private void let(MotionEvent e) {
        speed.addMovement(e);
        speed.computeCurrentVelocity(1000);
        float v = upright ? speed.getYVelocity() : speed.getXVelocity(), flick = dp(FLICK);
        held(false);
        if (v > flick || v >= -flick && at() > reach() * LET_GO) close.run(); else back();
    }

    private void back() {
        sheet.animate().translationX(0).translationY(0).setDuration(Look.OPEN_MS).setInterpolator(Look.OUT).start();
        scrim().animate().alpha(1f).setDuration(Look.OPEN_MS).setInterpolator(Look.OUT).start();
    }

    private void held(boolean on) {
        held = on;
        if (sheet.getBackground() instanceof MenuSheet) ((MenuSheet) sheet.getBackground()).held(on);
    }

    private void end() {
        started = held = false;
        if (speed != null) { speed.recycle(); speed = null; }
    }

    private View scrim() { return panel.getChildAt(0); }
}
