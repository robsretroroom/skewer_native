package dev.peanuts.overlay;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.style.ReplacementSpan;

import app.hearth.skewer.FireHud;

/**
 * the pill's frame rate segment (Hud.pill) in Firelight: a lit ember while the game keeps its pace, then the number and a quieter "fps". A little slow, the ember
 * is an unlit coal and the number orange; clearly slow, both stand dark on a filled ember. It makes its line a little taller, so the whole pill gets room above
 * and below its text. Every size follows the text's, Size's RelativeSizeSpan included.
 */
final class ChipSpan extends ReplacementSpan {
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.BOLD);
    private final int color;
    private final boolean fresh;

    /** color: FireHud.level's; fresh: a frame rate is there (else a coal, as nothing runs) */
    ChipSpan(int color, boolean fresh) { this.color = color; this.fresh = fresh; }

    private static Paint face(Paint p) { Paint t = new Paint(p); t.setTypeface(MEDIUM); t.setFontFeatureSettings("tnum"); return t; }

    private static float padX(Paint p) { return p.getTextSize() * 0.6f; }
    private static float padY(Paint p) { return p.getTextSize() * 0.25f; }
    private static float ring(Paint p) { return p.getTextSize() * 0.2f; }
    /** The ember's radius, and what it takes with the gap after it */
    private static float dot(Paint p) { return p.getTextSize() * 0.26f; }
    private static float lead(Paint p) { return p.getTextSize() * 0.95f; }

    private float width(Paint paint, Paint t, CharSequence text, int start, int end) {
        return padX(paint) * 2 + (color == FireHud.HOT ? 0f : lead(paint)) + t.measureText(text, start, end);
    }

    @Override public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        Paint t = face(paint);
        if (fm != null) {
            Paint.FontMetricsInt f = t.getFontMetricsInt();
            int more = Math.round(padY(paint) + ring(paint));
            fm.top = fm.ascent = f.ascent - more; fm.bottom = fm.descent = f.descent + more;   // even room above and below the text
        }
        return Math.round(ring(paint) * 2 + width(paint, t, text, start, end));
    }

    @Override public void draw(Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
        Paint t = face(paint);
        t.clearShadowLayer();
        float l = x + ring(paint) + padX(paint);
        boolean hot = color == FireHud.HOT;
        if (hot) HotSpan.back(c, l, l + t.measureText(text, start, end), y, t);
        else {
            IconSpan.ember(c, fresh && color == FireHud.TEXT, l + dot(paint), y + (t.ascent() + t.descent()) / 2f, dot(paint));
            l += lead(paint);
        }
        String s = text.subSequence(start, end).toString();
        int cut = s.lastIndexOf(' ') + 1;   // the number, then the unit a little quieter
        t.setColor(hot ? FireHud.ON_ACCENT : color);
        c.drawText(s, 0, cut, l, y, t);
        float at = l + t.measureText(s, 0, cut);
        if (!hot) { t.setColor(FireHud.SUB); t.setTypeface(Typeface.DEFAULT); }
        c.drawText(s, cut, s.length(), at, y, t);
    }
}
