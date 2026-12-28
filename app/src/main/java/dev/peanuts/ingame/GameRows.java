package dev.peanuts.ingame;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * The one menu's Game: the game menu's rows inside the one menu (at the right or on the bottom screen), under its
 * header (cover, name, version, this session's time), Stop set apart and asked once inline. Unlike GameMenu's own selection these rows take Android's focus,
 * so the quick menu's panel (upstream's SidePanel, which the bottom screen's menu is) moves over them as over its other rows, and a touch presses them.
 */
public final class GameRows extends LinearLayout {
    private final ImageView cover;
    private final TextView name, version, time;
    private final FrameLayout bottom;
    private final LinearLayout footer;   // the hairline and Stop, kept at the sheet's bottom under the rows (Rail), as the game menu's
    private final int rowPx;
    private GameMenu.Item stop;
    private View stopRow;
    private long startedAt;

    public GameRows(Context c, int rowPx) {
        super(c);
        this.rowPx = Math.max(rowPx, Look.dp(c, 44));
        setOrientation(VERTICAL);
        int edge = Look.dp(c, 3);
        setPadding(edge, edge, edge, edge);
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Look.dp(c, 4), 0, Look.dp(c, 4), Look.dp(c, 8));
        cover = new ImageView(c);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackground(Look.round(Look.CHIP, Look.dp(c, 11)));
        cover.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Look.dp(c, 11)); }
        });
        cover.setClipToOutline(true);
        int cs = Look.dp(c, 48);
        head.addView(cover, new LayoutParams(cs, cs));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(VERTICAL);
        col.setPadding(Look.dp(c, 12), 0, 0, 0);
        name = text(c, 19, Look.TEXT, true);
        Look.title(name, 19);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(name);
        LinearLayout line = new LinearLayout(c);
        line.setOrientation(HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, Look.dp(c, 4), 0, 0);
        version = text(c, 12, Look.TEXT, false);
        version.setBackground(Look.round(Look.CHIP, Look.dp(c, 999)));
        version.setPadding(Look.dp(c, 9), Look.dp(c, 3), Look.dp(c, 9), Look.dp(c, 3));
        version.setVisibility(GONE);
        line.addView(version);
        time = text(c, 13, Look.QUIET, false);
        LayoutParams tl = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tl.leftMargin = Look.dp(c, 8);
        line.addView(time, tl);
        col.addView(line);
        head.addView(col, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        // Skewer: the menu's own header names the game (Rail), so the rows start at the top
        bottom = new FrameLayout(c);
        footer = new LinearLayout(c);
        footer.setOrientation(VERTICAL);
        footer.setPadding(0, 0, 0, 0);   // under the rows' own sides (their scroll's 10 dp and these rows' 4 dp)
    }

    /** What the menu's header says under Game */
    public String line() { return time.getText().toString(); }
    /** ... and its title: the game's name */
    public String name() { return name.getText().length() == 0 ? "Game" : name.getText().toString(); }

    /** Skewer: a card over the rows (LeftCard) */
    public void first(View v) {
        LayoutParams l = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        l.bottomMargin = Look.dp(getContext(), 10);
        addView(v, 0, l);
    }

    /** The hairline and Stop: the rail puts them under the rows, so Stop stays in sight on a short screen while the rows scroll */
    public View footer() { return footer; }

    private static TextView text(Context c, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setIncludeFontPadding(false);
        return t;
    }

    public void game(String gameName, String ver, long started) { name.setText(gameName == null ? "" : gameName); version(ver); startedAt = started; time.setText(played()); }
    public void version(String ver) { version.setText(ver == null ? "" : ver); version.setVisibility(ver == null || ver.isEmpty() ? GONE : VISIBLE); }
    public void cover(Bitmap b) { if (b != null) cover.setImageBitmap(b); }
    public void refresh() { time.setText(played()); if (stopRow != null && stopRow.getParent() == null) { bottom.removeAllViews(); bottom.addView(stopRow); } }

    /** The rows, top to bottom, and Stop */
    public void items(List<GameMenu.Item> rows, GameMenu.Item stopItem) {
        for (GameMenu.Item it : rows) {
            LayoutParams rl = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rl.bottomMargin = Look.dp(getContext(), 10);
            addView(row(it, () -> it.run()), rl);
        }
        stop = stopItem;
        stopRow = row(stopItem, this::askStop);
        app.hearth.skewer.FireFocus.red(stopRow, Look.dp(getContext(), 16));   // Skewer: as Hearth's Power off
        bottom.addView(stopRow);
        addView(bottom, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));   // Skewer: the last row; the question is a dialog
    }

    private View row(GameMenu.Item it, Runnable press) {
        Context c = getContext();
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(rowPx);
        r.setPadding(Look.dp(c, 12), 0, Look.dp(c, 16), 0);
        r.setBackground(Look.round(Look.ROW, Look.dp(c, 16)));
        View ic;
        if (it.icon().equals("hearth")) ic = new app.hearth.skewer.ui.MarkIcon(c);   // Skewer: Hearth's own logo
        else {
            ImageView i = new ImageView(c);
            Drawable d = Look.icon(c, it.icon(), Look.Ink.MENU);
            if (d != null) i.setImageDrawable(d);
            i.setScaleType(ImageView.ScaleType.CENTER);
            ic = i;
        }
        int is = Look.dp(c, 30);
        r.addView(ic, new LayoutParams(is, is));
        TextView t = text(c, 16, Look.TEXT, false);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setText(it.title());
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(Look.dp(c, 10), 0, Look.dp(c, 8), 0);
        r.addView(t, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView value = text(c, 14, Look.QUIET, false);
        value.setSingleLine(true);
        r.addView(value);
        it.bind(value);
        if (it.chevron()) {
            ImageView ch = new ImageView(c);
            Drawable cd = c.getDrawable(dev.peanuts.app.R.drawable.ic_chevron);   // the launcher's own (PUi.Setting.chevron)
            if (cd != null) { cd = cd.mutate(); cd.setTint(Look.QUIET); ch.setImageDrawable(cd); }
            int chs = Look.dp(c, 18);
            LayoutParams cl = new LayoutParams(chs, chs);
            cl.leftMargin = Look.dp(c, 4);
            r.addView(ch, cl);
        }
        r.setFocusable(true);
        r.setClickable(true);
        r.setContentDescription(it.title());
        r.setOnClickListener(v -> press.run());
        return r;
    }

    /** Stop asks once, inline: Keep playing (the focus) or Stop */
    private void askStop() {
        Context c = getContext();
        if (c instanceof android.app.Activity) {   // Skewer: a question of its own in the middle, on Keep playing first
            android.app.Activity a = (android.app.Activity) c;
            dev.peanuts.ui.Sheet s = new dev.peanuts.ui.Sheet(a, dev.peanuts.app.R.style.Theme_Peanuts_Dialog_Game);
            s.setTitle("Stop the game?").setMessage("What you did since the last save in the game is lost.");
            s.setPositiveButton("Stop", (d, w) -> stop.run()).setNegativeButton("Keep playing", null);
            android.app.AlertDialog d = Pop.show(a, s, 520, null);
            if (d.getButton(android.app.AlertDialog.BUTTON_POSITIVE) != null) app.hearth.skewer.FireFocus.red(d.getButton(android.app.AlertDialog.BUTTON_POSITIVE), Look.dp(c, 999));
            View keep = d.getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
            if (keep != null) keep.post(() -> { if (Pop.padUsed(a)) keep.requestFocusFromTouch(); else keep.requestFocus(); });
            return;
        }
        LinearLayout ask = new LinearLayout(c);
        ask.setOrientation(VERTICAL);
        ask.setPadding(Look.dp(c, 8), Look.dp(c, 2), Look.dp(c, 8), 0);
        TextView q = text(c, 15, Look.TEXT, true);
        Look.title(q, 18);
        q.setText("Stop the game?");
        ask.addView(q);
        TextView w = text(c, 13, Look.QUIET, false);
        w.setText("Unsaved progress is lost. The log stays for Share log.");
        w.setPadding(0, Look.dp(c, 4), 0, Look.dp(c, 8));
        ask.addView(w);
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(HORIZONTAL);
        TextView keep = button(c, "Keep playing", v -> { bottom.removeAllViews(); bottom.addView(stopRow); stopRow.requestFocus(); });
        TextView now = button(c, "Stop", v -> stop.run());
        now.setTextColor(0xFFFFFFFF);
        now.setBackground(Look.round(app.hearth.skewer.SkewerMenuLook.danger, Look.dp(c, 999)));
        LayoutParams sl = new LayoutParams(0, rowPx, 1);
        sl.leftMargin = Look.dp(c, 8);
        b.addView(keep, new LayoutParams(0, rowPx, 1));
        b.addView(now, sl);
        ask.addView(b);
        bottom.removeAllViews();
        bottom.addView(ask);
        if (!isInTouchMode()) keep.requestFocus();
    }

    private TextView button(Context c, String s, View.OnClickListener l) {
        TextView t = text(c, 14, Look.TEXT, false);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setText(s);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Look.round(Look.ROW, Look.dp(c, 999)));
        t.setFocusable(true);
        t.setClickable(true);
        t.setOnClickListener(l);
        return t;
    }

    private String played() {
        if (startedAt <= 0) return "";
        long min = (android.os.SystemClock.elapsedRealtime() - startedAt) / 60000;
        if (min < 1) return "Just started";
        if (min < 60) return "Playing for " + min + " min";
        return "Playing for " + (min / 60) + " h" + (min % 60 > 0 ? " " + (min % 60) + " min" : "");
    }
}
