package app.hearth.skewer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import dev.peanuts.ingame.Look;

/**
 * The quick menu's ground, as Hearth's (quickPanel in Qam.kt): solid, or see-through with a still of the game behind it ({@link QuickGlass}), with round outer corners, the thin edge line round every side but the one at the
 * screen's edge, and the handle's faint line. upright: the menu comes from below.
 */
public final class MenuSheet extends Drawable {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), grip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float r, w, at, thin, lng;
    private final boolean upright;
    private boolean glass;

    public MenuSheet(Context c, boolean upright) {
        this.upright = upright;
        fill.setColor(Look.SHEET);
        w = Math.max(1, Look.dp(c, 1));
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(w);
        line.setColor(SkewerMenuLook.line);
        grip.setColor(Look.TEXT & 0x00FFFFFF | 0x33000000);
        r = Look.dp(c, 22); at = Look.dp(c, upright ? 12 : 11); thin = Look.dp(c, 3); lng = Look.dp(c, 36);
    }

    /** The handle while a finger holds it: 45 % in place of 20 */
    public void held(boolean on) { grip.setColor(Look.TEXT & 0x00FFFFFF | (on ? 0x73000000 : 0x33000000)); invalidateSelf(); }

    /** What lies behind it is its ground now */
    void glass(boolean on) { if (glass != on) { glass = on; invalidateSelf(); } }

    @Override public void draw(Canvas c) {
        float l = getBounds().left, t = getBounds().top, e = getBounds().right, b = getBounds().bottom, h = w / 2, d = 2 * (r - h);
        Path p = new Path(), k = new Path();
        if (upright) {
            p.addRoundRect(new RectF(l, t, e, b + r), r, r, Path.Direction.CW);
            k.moveTo(l + h, b);
            k.arcTo(new RectF(l + h, t + h, l + h + d, t + h + d), 180, 90);
            k.arcTo(new RectF(e - h - d, t + h, e - h, t + h + d), 270, 90);
            k.lineTo(e - h, b);
        } else {
            p.addRoundRect(new RectF(l, t, e + r, b), r, r, Path.Direction.CW);
            k.moveTo(e, t + h);
            k.arcTo(new RectF(l + h, t + h, l + h + d, t + h + d), 270, -90);
            k.arcTo(new RectF(l + h, b - h - d, l + h + d, b - h), 180, -90);
            k.lineTo(e, b - h);
        }
        c.save();
        c.clipRect(getBounds());
        if (!glass) c.drawPath(p, fill);
        c.drawPath(k, line);
        float x = (l + e) / 2, y = (t + b) / 2;
        if (upright) c.drawRoundRect(x - lng / 2, t + at, x + lng / 2, t + at + thin, thin, thin, grip);
        else c.drawRoundRect(l + at, y - lng / 2, l + at + thin, y + lng / 2, thin, thin, grip);
        c.restore();
    }
    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
