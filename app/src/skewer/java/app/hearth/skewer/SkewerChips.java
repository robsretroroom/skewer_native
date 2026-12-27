package app.hearth.skewer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/** The controller's hints for the two editors Peanuts draws by hand (touch buttons, arranging screens): the kit's keys and words on one dark strip. */
public final class SkewerChips {
    private SkewerChips() {}
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD), MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    /** hints: {key, key, ..., word}; cx: the strip's middle; y: its top. The strip shrinks to the width there is. Its height */
    public static float draw(Canvas c, Context x, float cx, float y, float dp, float room, boolean strip, String[]... hints) {
        if (SkewerLook.confirmB(x)) for (String[] g : hints) for (int i = 0; i < g.length - 1; i++) if (g[i].equals("A")) g[i] = "B"; else if (g[i].equals("B")) g[i] = "A";   // Button layout
        float k = Math.min(1f, room / width(hints, dp));
        float d = dp * k, h = 46 * d, at = cx - width(hints, d) / 2 + 8 * d;
        if (strip) { p.setStyle(Paint.Style.FILL); p.setColor(SkewerMenuLook.c(0xFF202124) | 0xF0000000); c.drawRoundRect(cx - width(hints, d) / 2, y, cx + width(hints, d) / 2, y + h, h / 2, h / 2, p); }
        int key = SkewerMenuLook.own(0xFFFFE8D2, SkewerMenuLook.key), ink = SkewerMenuLook.own(0xFF2A130A, SkewerMenuLook.onKey);
        p.setTextAlign(Paint.Align.CENTER);
        for (String[] g : hints) {
            for (int i = 0; i < g.length - 1; i++) {
                float w = chip(g[i], d);
                p.setColor(key); c.drawRoundRect(at, y + 4 * d, at + w, y + 42 * d, 19 * d, 19 * d, p);
                p.setColor(ink); p.setTypeface(BOLD); p.setTextSize(14 * d);
                c.drawText(g[i], at + w / 2, y + 23 * d - (p.descent() + p.ascent()) / 2, p);
                at += w + 5 * d;
            }
            p.setColor(SkewerMenuLook.own(0xFFFFF3E6, SkewerMenuLook.text)); p.setTypeface(MEDIUM); p.setTextSize(14 * d);
            float w = p.measureText(g[g.length - 1]);
            c.drawText(g[g.length - 1], at + 4 * d + w / 2, y + 23 * d - (p.descent() + p.ascent()) / 2, p);
            at += w + 20 * d;
        }
        return h;
    }

    private static float chip(String s, float d) { p.setTypeface(BOLD); p.setTextSize(14 * d); return Math.max(38 * d, p.measureText(s) + 20 * d); }
    private static float width(String[][] hints, float d) {
        float w = 4 * d;
        for (String[] g : hints) { for (int i = 0; i < g.length - 1; i++) w += chip(g[i], d) + 5 * d; p.setTypeface(MEDIUM); p.setTextSize(14 * d); w += p.measureText(g[g.length - 1]) + 20 * d; }
        return w;
    }
}
