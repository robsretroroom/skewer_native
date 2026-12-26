package app.hearth.skewer;

import android.content.Context;
import android.content.res.Configuration;

/** Hearth's own scale (its ScaleSpec), so a row is as large here as there: one unit is a dp times this. About 1 on a Retroid Pocket G2. */
public final class SkewerScale {
    private SkewerScale() {}

    static final float REF_SHORT_DP = 420f, FACTOR = 0.9f, MIN = 0.9f, MAX = 1.7f;

    public static float of(Context c) { Configuration k = c.getResources().getConfiguration(); return of(k.screenWidthDp, k.screenHeightDp); }

    public static float of(int widthDp, int heightDp) { return of((float) widthDp, (float) heightDp); }

    public static float of(float widthDp, float heightDp) {
        float s = Math.min(widthDp, heightDp);
        return s <= 0 ? 1f : Math.max(MIN, Math.min(MAX, s / REF_SHORT_DP)) * FACTOR;
    }
}
