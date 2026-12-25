package dev.peanuts.ingame;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Skewer: how the game runs now, on top of the quick menu's Performance tab: four numbers and the frame rate so far. Read once a second while it shows. */
public final class NowCard extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private String[] values = {"\u2014", "\u2014", "\u2014", "\u2014"};
    private float[] line = {};
    private static final String[] NAMES = {"Now", "1% low", "Power", "Chip"};

    public NowCard(Context c) {
        super(c);
        dp = Look.dp(c, 100) / 100f;
        setBackground(Look.round(Look.ROW, Look.dp(c, 18)));
    }

    private final Runnable tick = new Runnable() { @Override public void run() { read(); postDelayed(this, 1000); } };
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); tick.run(); }
    @Override protected void onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow(); }

    private void read() {
        float w = Session.watts();
        set(number(Session.fps(), " fps"), number(Session.low1(), " fps"), Float.isNaN(w) || w <= 0 ? "\u2014" : String.format(java.util.Locale.ROOT, "%.1f W", w), Session.soc() <= 0 || Session.soc() > 200 ? "\u2014" : Session.soc() + " \u00B0C", Session.fpsHistory(120));
    }
    private static String number(float v, String unit) { return Float.isNaN(v) || v <= 0 ? "\u2014" : Math.round(v) + unit; }
    void set(String now, String low, String power, String chip, float[] history) {
        values = new String[] {now, low, power, chip}; line = history;
        setContentDescription("Now " + now + ", 1% low " + low + ", power " + power + ", chip " + chip);
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), Math.round(92 * dp)); }

    @Override protected void onDraw(Canvas c) {
        float x = 16 * dp, each = (getWidth() - 2 * x) / 4;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 4; i++) {
            p.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)); p.setTextSize(12 * dp); p.setColor(Look.QUIET);
            c.drawText(NAMES[i], x + each * i, 23 * dp, p);
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); p.setTextSize(17 * dp); p.setColor(Look.TEXT);
            c.drawText(values[i], x + each * i, 43 * dp, p);
        }
        float top = 1;
        for (float v : line) if (!Float.isNaN(v)) top = Math.max(top, v);
        Path l = new Path();
        boolean on = false;
        for (int i = 0; i < line.length; i++) {
            if (Float.isNaN(line[i])) { on = false; continue; }
            float px = x + (getWidth() - 2 * x) * i / Math.max(1, line.length - 1), py = 80 * dp - 24 * dp * line[i] / top;
            if (on) l.lineTo(px, py); else l.moveTo(px, py);
            on = true;
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f * dp); p.setColor(Look.YELLOW);
        c.drawPath(l, p);
    }
}
