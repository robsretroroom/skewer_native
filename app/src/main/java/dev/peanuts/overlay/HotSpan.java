package dev.peanuts.overlay;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.style.ReplacementSpan;

import app.hearth.skewer.FireHud;

/** Skewer: a value of the overlay that is clearly off (too hot, far too slow), with its icon, dark on a filled ember, so it stands out without a red. */
final class HotSpan extends ReplacementSpan {
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.BOLD);
    private static final float PAD = 0.45f, GAP = 0.3f;
    private final int kind;

    /** kind: IconSpan's icon before the value, -1 for none */
    HotSpan(int kind) { this.kind = kind; }

    private static Paint face(Paint p) { Paint t = new Paint(p); t.setTypeface(MEDIUM); t.setFontFeatureSettings("tnum"); return t; }

    /** The filled ember behind a text from l to r on the baseline y, a little wider than it */
    static void back(Canvas c, float l, float r, float y, Paint p) {
        Paint.FontMetrics f = p.getFontMetrics();
        float size = p.getTextSize(), pad = PAD * size;
        RectF b = new RectF(l - pad, y + f.ascent - size * 0.04f, r + pad, y + f.descent + size * 0.04f);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(FireHud.EMBER);
        c.drawRoundRect(b, b.height() / 2f, b.height() / 2f, bg);
    }

    private float icon(Paint p) { return kind < 0 ? 0f : (IconSpan.SIDE + GAP) * p.getTextSize(); }

    @Override public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        if (fm != null) { Paint.FontMetricsInt f = paint.getFontMetricsInt(); fm.ascent = f.ascent; fm.descent = f.descent; fm.top = f.top; fm.bottom = f.bottom; }
        return Math.round(2 * PAD * paint.getTextSize() + icon(paint) + face(paint).measureText(text, start, end));
    }

    @Override public void draw(Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
        Paint t = face(paint);
        t.clearShadowLayer();
        float l = x + PAD * paint.getTextSize(), w = icon(paint) + t.measureText(text, start, end);
        back(c, l, l + w, y, t);
        if (kind >= 0) IconSpan.draw(c, kind, FireHud.ON_ACCENT, l, y + (t.descent() + t.ascent()) / 2f, IconSpan.SIDE * paint.getTextSize());
        t.setColor(FireHud.ON_ACCENT);
        c.drawText(text, start, end, l + icon(paint), y, t);
    }
}
