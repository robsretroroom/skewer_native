package app.hearth.skewer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/** The tools along the top of the editor of the touch buttons: words in one slim dark bar, a lit ember before what is on, cream under the focus. */
public final class SkewerTools {
    private SkewerTools() {}
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Typeface SEMI = Typeface.create(Typeface.create("sans-serif", Typeface.NORMAL), 600, false);
    private static final float HIGH = 42, PAD = 5, TOP = 10;

    static { p.setTextAlign(Paint.Align.CENTER); }

    /** Firelight's solid panel in the accent of now */
    public static int solid() { return SkewerMenuLook.c(0xFF202124) | 0xF0000000; }

    private static float wide(String word, boolean dot, float d) { p.setTypeface(SEMI); p.setTextSize(14 * d); return Math.max(46 * d, p.measureText(word) + (dot ? 44 : 28) * d); }

    /** Where each tool stands: in one row in the middle, or in as many as a narrow screen needs. Each is as high as the bar, so a finger finds it. */
    public static void place(RectF[] at, String[] words, int first, int width, float d) {
        float room = width - 24 * d, y = TOP * d;
        for (int from = first; from < words.length; ) {
            int to = from;
            float w = 0;
            for (; to < words.length; to++) {
                float one = wide(words[to], words[to].equals("Grid"), d);
                if (to > from && w + one > room) break;
                w += one;
            }
            float x = (width - w) / 2;
            for (int i = from; i < to; i++) {
                if (at[i] == null) at[i] = new RectF();
                float one = wide(words[i], words[i].equals("Grid"), d);
                at[i].set(x, y, x + one, y + HIGH * d);
                x += one;
            }
            y += (HIGH + 6) * d;
            from = to;
        }
    }

    /** focus: the tool with the controller's focus; grid and scope: what is on; off: what cannot be used now; -1 for none */
    public static void draw(Canvas c, Context x, RectF[] at, String[] words, int first, float d, int focus, int grid, int scope, int off) {
        int text = SkewerMenuLook.own(0xFFFFF3E6, SkewerMenuLook.text);
        p.setStyle(Paint.Style.FILL);
        for (int from = first, i = first; i < words.length; i++) if (i + 1 == words.length || at[i + 1].top != at[i].top) {   // one bar for each row
            p.setColor(solid());
            c.drawRoundRect(at[from].left - PAD * d, at[from].top, at[i].right + PAD * d, at[i].bottom, HIGH / 2 * d, HIGH / 2 * d, p);
            from = i + 1;
        }
        for (int i = first; i < words.length; i++) {
            RectF r = at[i];
            boolean on = i == grid || i == scope, dot = words[i].equals("Grid");
            if (i == focus || on) {
                p.setColor(i == focus ? SkewerMenuLook.own(0xFFFFF1E2, SkewerMenuLook.fill) : text & 0x00FFFFFF | 0x24000000);
                c.drawRoundRect(r.left + 2 * d, r.top + 4 * d, r.right - 2 * d, r.bottom - 4 * d, 17 * d, 17 * d, p);
            }
            if (i == focus) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * d); p.setColor(dev.peanuts.ingame.Look.YELLOW); c.drawRoundRect(r.left + 2 * d, r.top + 4 * d, r.right - 2 * d, r.bottom - 4 * d, 17 * d, 17 * d, p); p.setStyle(Paint.Style.FILL); }
            if (dot) {
                int ember = dev.peanuts.ingame.Look.YELLOW;
                float cx = r.left + 17 * d;
                if (on) { p.setColor(ember & 0x00FFFFFF | 0x40000000); c.drawCircle(cx, r.centerY(), 7 * d, p); }
                p.setColor(on ? ember : SkewerMenuLook.own(FireHud.COAL, SkewerMenuLook.coal)); c.drawCircle(cx, r.centerY(), 3.6f * d, p);
            }
            p.setTypeface(SEMI); p.setTextSize(14 * d);
            p.setColor(i == focus ? SkewerMenuLook.own(0xFF2A1208, SkewerMenuLook.onFill) : i == off ? text & 0x00FFFFFF | 0x73000000 : text);
            c.drawText(words[i], r.centerX() + (dot ? 8 * d : 0), r.centerY() - (p.descent() + p.ascent()) / 2, p);
        }
    }
}
