package dev.peanuts.ingame;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Skewer: the first card of the quick menu's Game tab: the last picture and the player's note, or this session when there is neither. It opens This session. */
public final class LeftCard {
    private LeftCard() {}

    public static View make(Context c, PeanutsTab.LastTime last, String note, Runnable open) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Look.dp(c, 58));
        r.setPadding(Look.dp(c, 12), Look.dp(c, 10), Look.dp(c, 16), Look.dp(c, 10));
        r.setBackground(Look.round(Look.ROW, Look.dp(c, 18)));
        boolean left = last != null || !note.isEmpty();
        if (last != null && last.picture != null) {
            ImageView p = Cards.picture(c, 8);
            p.setImageBitmap(last.picture);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(Look.dp(c, 96), Look.dp(c, 54));
            l.rightMargin = Look.dp(c, 14);
            r.addView(p, l);
        } else {
            ImageView i = new ImageView(c);
            i.setImageDrawable(Look.icon(c, "activity", Look.Ink.MENU));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(Look.dp(c, 20), Look.dp(c, 20));
            l.rightMargin = Look.dp(c, 12);
            l.leftMargin = Look.dp(c, 4);
            r.addView(i, l);
        }
        LinearLayout w = new LinearLayout(c);
        w.setOrientation(LinearLayout.VERTICAL);
        if (left) {
            TextView k = Pop.text(c, "WHERE YOU LEFT OFF", 11, Look.QUIET);
            k.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            k.setLetterSpacing(0.1f);
            w.addView(k);
        }
        java.time.LocalDateTime t = last == null ? null : java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(last.at), java.time.ZoneId.systemDefault());
        String when = t == null ? "" : SaveNames.day(t.toLocalDate(), java.time.LocalDate.now()) + ", " + SaveNames.time(t);
        String played = last != null && last.played >= 60000 ? dev.peanuts.ui.GameStats.duration((int) (last.played / 60000)) : "";
        TextView n = Pop.text(c, !note.isEmpty() ? "\u201C" + note + "\u201D" : left ? when : "This session", 15, Look.TEXT);
        n.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        n.setMaxLines(2);
        n.setEllipsize(TextUtils.TruncateAt.END);
        w.addView(n);
        String under = left ? note.isEmpty() ? played.isEmpty() ? "" : "You played " + played : TextUtils.join(" \u00B7 ", java.util.Arrays.asList(when, played).stream().filter(x -> !x.isEmpty()).toArray()) : "Frame rate, battery and your note";
        if (!under.isEmpty()) w.addView(Pop.text(c, under, 13, Look.QUIET));
        r.addView(w, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView go = Pop.text(c, "\u203A", 18, Look.QUIET);
        go.setPadding(Look.dp(c, 8), 0, 0, 0);
        r.addView(go);
        r.setFocusable(true);
        r.setClickable(true);
        r.setDefaultFocusHighlightEnabled(false);
        r.setContentDescription("This session");
        r.setOnClickListener(v -> open.run());
        return r;
    }
}
