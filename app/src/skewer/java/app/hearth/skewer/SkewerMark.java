package app.hearth.skewer;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import androidx.core.graphics.PathParser;

/** Skewer's logo for Peanuts' plain views (dev.peanuts.ui.PeanutArt draws it in place of the peanut), on their 108 units. */
public final class SkewerMark {
    private SkewerMark() {}
    private static final Path FLAME = PathParser.createPathFromPathData("M24,37c-4.4,0 -7,-2.8 -7,-6.4c0,-3 2,-5 3.7,-7c0.6,1.6 1.5,2.4 2.5,3c0,-3.2 1.6,-6.4 4,-8.6c0.4,4 4.8,6.2 4.8,12.2c0,3.8 -3,6.8 -8,6.8z");
    private static final Path CUT = PathParser.createPathFromPathData("M24,37c-2.2,0 -3.6,-1.4 -3.6,-3.2c0,-1.9 1.4,-3 2.2,-4.2c0.5,0.9 1.2,1.3 1.7,1.7c0.4,-1.4 1.3,-2.4 2,-3.3c0.9,2 1.3,3.2 1.3,4.8c0,2.4 -1.8,4.2 -3.6,4.2z");
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** ink, dim and cut: the palette's mark, markDim and markCut */
    public static void draw(Canvas c, int ink, int dim, int cut, int alpha) {
        int layer = alpha < 255 ? c.saveLayerAlpha(0, 0, 108, 108, Math.max(0, alpha)) : -1;
        c.save();
        c.translate(19, 19);
        c.scale(1.46f, 1.46f);
        c.save();
        c.translate(-3.6f, 4.45f);
        c.scale(1.15f, 1.15f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(ink); c.drawPath(FLAME, p);
        p.setColor(cut); c.drawPath(CUT, p);
        c.restore();
        c.rotate(-14, 24, 12.5f);
        p.setColor(dim);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.8f); c.drawLine(6.5f, 12.5f, 46.5f, 12.5f, p);
        p.setStrokeWidth(2.2f); c.drawCircle(3.6f, 12.5f, 2.7f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(ink);
        c.drawRoundRect(9.6f, 5.7f, 19.6f, 19.3f, 3, 3, p);
        c.drawCircle(26, 12.5f, 5.9f, p);
        c.drawRoundRect(32.4f, 5.7f, 42.4f, 19.3f, 3, 3, p);
        c.restore();
        if (layer >= 0) c.restoreToCount(layer);
    }
}
