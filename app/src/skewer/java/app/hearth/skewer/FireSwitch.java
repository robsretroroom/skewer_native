package app.hearth.skewer;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.widget.Switch;

/** Firelight's switch (FireSwitch in the kit) for Peanuts' own rows: 44 x 26 dp, the track in the accent when on, the knob dark on it. */
public final class FireSwitch {
    private FireSwitch() {}

    public static void style(Switch s) {
        Context c = s.getContext();
        float dp = c.getResources().getDisplayMetrics().density;
        int[][] states = {{android.R.attr.state_checked}, {}};
        GradientDrawable track = new GradientDrawable(), knob = new GradientDrawable();
        track.setCornerRadius(13 * dp);
        track.setSize(Math.round(44 * dp), Math.round(26 * dp));
        track.setColor(new ColorStateList(states, new int[] {dev.peanuts.app.SkewerPort.accent(c), SkewerMenuLook.c(0xFF5F6368)}));
        knob.setShape(GradientDrawable.OVAL);
        knob.setSize(Math.round(20 * dp), Math.round(20 * dp));
        knob.setColor(new ColorStateList(states, new int[] {SkewerMenuLook.onAccent, SkewerMenuLook.knobOff}));
        s.setTrackDrawable(track);
        s.setThumbDrawable(new InsetDrawable(knob, Math.round(3 * dp)));
        s.setTrackTintList(null);
        s.setThumbTintList(null);
        s.setShowText(false);
        s.setThumbTextPadding(0);
        s.setSwitchMinWidth(Math.round(44 * dp));
        s.setBackground(null);
    }
}
