package app.hearth.skewer;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.widget.Switch;

/** Firelight's switch (FireSwitch in the kit) for Peanuts' own rows: 44 x 26 dp, the track in the accent when on, the knob dark on it. */
public final class FireSwitch {
    private FireSwitch() {}

    public static void style(Switch s) {
        Context c = s.getContext();
        float dp = c.getResources().getDisplayMetrics().density;
        int[][] states = {{android.R.attr.state_checked}, {}};
        GradientDrawable track = new GradientDrawable();
        track.setCornerRadius(13 * dp);
        track.setSize(Math.round(44 * dp), Math.round(26 * dp));
        track.setColor(new ColorStateList(states, new int[] {dev.peanuts.app.SkewerPort.accent(c), SkewerMenuLook.c(0xFF5F6368)}));
        s.setTrackDrawable(track);
        s.setThumbDrawable(new Knob(dp));
        s.setTrackTintList(null);
        s.setThumbTintList(null);
        s.setShowText(false);
        s.setThumbTextPadding(0);
        s.setSwitchMinWidth(Math.round(44 * dp));
        s.setBackground(null);
    }

    /** As wide and as high as the track's end, the circle 3 dp inside it */
    private static final class Knob extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        Knob(float dp) { this.dp = dp; p.setColor(SkewerMenuLook.knobOff); }
        @Override public int getIntrinsicWidth() { return Math.round(26 * dp); }
        @Override public int getIntrinsicHeight() { return Math.round(26 * dp); }
        @Override public boolean isStateful() { return true; }
        @Override protected boolean onStateChange(int[] st) {
            boolean on = false;
            for (int x : st) on |= x == android.R.attr.state_checked;
            int c = on ? SkewerMenuLook.onAccent : SkewerMenuLook.knobOff;
            if (c == p.getColor()) return false;
            p.setColor(c);
            invalidateSelf();
            return true;
        }
        @Override public void draw(android.graphics.Canvas c) { c.drawCircle(getBounds().exactCenterX(), getBounds().exactCenterY(), 10 * dp, p); }
        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }
}
