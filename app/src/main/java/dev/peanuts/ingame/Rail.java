package dev.peanuts.ingame;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * The quick menu's frame: upstream's side panel keeps building its tabs, and this turns its
 * sheet around. The tab bar becomes a dark rail of solid icons at the left (the menu's own settings at its bottom), the selected tab a peanut-brown block
 * across the rail that slides to the next one; the tab's rows get a header with a back button and the tab's name. With a controller, up and down on the
 * rail switch the tab at once, right goes into the rows, left from a row comes back to the selected tab.
 * <p>
 * In the one menu (at the right or on the bottom screen) the rail starts with Game, above the tabs and apart from them: the game menu's rows (GameRows) in place of
 * the panel's own.
 */
public final class Rail {
    private final Context c;
    private final LinearLayout tabs;   // upstream's tab bar, now the rail's items in tab order (SidePanel.tabs: getChildAt(tab) still finds a tab's item)
    private final FrameLayout box;     // the rail: the moving block under the items
    private final View block;
    private final TextView title;
    private final LinearLayout head, foot;
    private final TextView help;   // the foot's line: what the row with the focus does
    private View hints;            // the foot's buttons, while a controller is attached
    private final View content;   // the tab's rows beside the rail (the panel's scroll)
    private View action;   // the shown tab's own action at the right of the header (the Cheats tab's All off)
    private final List<View> items = new ArrayList<>();
    private final View gameItem;       // the bottom screen's Game (null on the top screen)
    private final ScrollView gameRows;
    private final View gameFoot;   // Game's Stop under its rows (GameRows.footer)
    private String[] names = new String[0];
    private int selected = -1;
    private boolean onGame;
    private IntConsumer show;
    private boolean placed;

    private final boolean up;      // Skewer: held upright, the menu comes from below and its tabs stand in a row at the top
    private final Runnable leave;  // the header's back, now the B hint's tap
    private final GameRows rowsOfGame;
    private TextView sub;          // under the tab's name: what holds for the tab, or what the row with the focus does

    public static boolean upright(Context c) { android.util.DisplayMetrics m = c.getResources().getDisplayMetrics(); return m.heightPixels > m.widthPixels; }
    /** The room for the rows in a menu this wide */
    public static int rowsRoom(Context c, int menuPx) { return menuPx - (upright(c) ? Look.dp(c, 32) : Look.dp(c, 32 + 18 + 42 + 11)); }

    private final java.util.function.BooleanSupplier touch;   // whether a finger drives the menu (SidePanel.isInTouchMode)

    /**
     * Takes the panel's sheet (upstream: the tab bar over the rows) apart and puts it together as rail | (header over rows). back: the header's button. game: the one
     * menu's Game, first on the rail (its rows), null for the top screen's quick menu
     */
    public Rail(Context c, LinearLayout sheet, LinearLayout tabs, View rows, Runnable back, java.util.function.BooleanSupplier touch, GameRows game) {
        live.add(this);
        up = upright(c);
        leave = back;
        sheetOf = sheet;
        rowsOfGame = game;
        this.touch = touch;
        this.c = c;
        this.tabs = tabs;
        this.content = rows;
        sheet.removeAllViews();
        sheet.setOrientation(up ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        sheet.setBackground(new app.hearth.skewer.MenuSheet(c, up));
        sheet.setClickable(true);   // a tap beside a row stays in the menu
        if (up) sheet.setPadding(Look.dp(c, 16), Look.dp(c, 31), Look.dp(c, 16), 0); else sheet.setPadding(Look.dp(c, 32), Look.dp(c, 16), Look.dp(c, 11), 0);

        box = new FrameLayout(c) {
            // Right from the rail goes into the rows beside it (the first one in sight), not to the header's Back (the nearer one by the default search)
            @Override public View focusSearch(View focused, int direction) {
                if (direction == (up ? View.FOCUS_DOWN : View.FOCUS_LEFT)) { View r = firstRow();   // Skewer: the tabs stand at the right
                    if (r != null) return r; }
                return super.focusSearch(focused, direction);
            }
        };
        box.setBackgroundColor(Look.RAIL);
        block = new View(c);
        block.setBackgroundColor(0);   // Skewer: the chosen tab is a lit round button (Round)
        block.setVisibility(View.INVISIBLE);
        box.addView(block, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, itemHeight()));
        LinearLayout column = new LinearLayout(c);
        buttonsBox = column;
        column.setOrientation(up ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        column.setClipChildren(false);
        box.setClipChildren(false);
        tabs.setClipChildren(false);
        if (game != null) {
            gameItem = item("game", "Game");
            gameItem.setOnClickListener(v -> { if (!onGame) dev.peanuts.ui.MenuFeel.tab(v); game(); });   // Skewer: a tab changes with its sound, also to and from Game
            column.addView(gameItem, place());

        } else gameItem = null;
        tabs.setOrientation(up ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        tabs.setBackground(null);
        tabs.setPadding(0, 0, 0, 0);
        column.addView(tabs, up ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1) : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(column, up ? new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) : new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout col = new LinearLayout(c) {
            // Left from the rows comes back to the selected tab on the rail (on the bottom screen's Game: to Game), not to the header's Back above them
            // (the nearer one by the default search)
            @Override public View focusSearch(View focused, int direction) {
                View way = onGame && rowsOfGame != null ? rowsOfGame.next(focused, direction) : null;   // Skewer: between Game's rows and the two ways out below them
                if (way != null) return way;
                if (direction == View.FOCUS_RIGHT && !up && focused != null && !inside(focused, head)) {
                    View sibling = android.view.FocusFinder.getInstance().findNextFocus(this, focused, View.FOCUS_RIGHT);
                    if (sibling != null && sibling != focused && !inside(sibling, head)) return sibling;
                    if (onGame && gameItem != null) return gameItem;
                    if (selected >= 0 && selected < items.size()) return items.get(selected);
                }
                return super.focusSearch(focused, direction);
            }
        };
        col.setOrientation(LinearLayout.VERTICAL);
        head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, up ? Look.dp(c, 12) : 0, Look.dp(c, 3), Look.dp(c, 7));
        head.setGravity(Gravity.TOP);
        ImageView b = new ImageView(c);
        Drawable bd = Look.icon(c, "back", Look.Ink.MENU);
        if (bd != null) b.setImageDrawable(bd);
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int p = Look.dp(c, 7);
        b.setPadding(p, p, p, p);
        b.setBackground(Look.round(Look.ROW, Look.dp(c, 8)));
        b.setFocusable(true);
        b.setClickable(true);
        b.setDefaultFocusHighlightEnabled(false);   // the panel's yellow frame alone shows the focus (no grey veil over the button)
        b.setContentDescription("Back");
        b.setOnClickListener(v -> back.run());
        if (game == null) head.addView(b, new LinearLayout.LayoutParams(Look.dp(c, 36), Look.dp(c, 32)));   // the one menu closes by B, Back or a tap beside it
        title = new TextView(c);
        title.setTextColor(Look.TEXT);
        Look.title(title, 24 * app.hearth.skewer.SkewerScale.of(c));
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);   // a long name of a game
        title.setPadding(Look.dp(c, game == null ? 12 : 3), 0, 0, 0);
        title.setIncludeFontPadding(false);
        sub = new TextView(c);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13 * app.hearth.skewer.SkewerScale.of(c));
        sub.setTextColor(Look.QUIET);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        sub.setPadding(Look.dp(c, game == null ? 12 : 3), Look.dp(c, 2), Look.dp(c, 8), 0);
        LinearLayout names = new LinearLayout(c);
        names.setOrientation(LinearLayout.VERTICAL);
        names.addView(title);
        names.addView(sub);
        head.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        clock = status(c);
        head.addView(clock);
        col.addView(head);
        col.addView(rows, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        if (game != null) {
            gameRows = new ScrollView(c);
            Look.soft(gameRows);   // also a row cut by Stop below
            gameRows.setPadding(0, 0, 0, 0);   // no bottom padding: the fade lies on the edge where the rows are cut
            gameRows.setClipToPadding(false);
            gameRows.addView(game);
            gameRows.setVisibility(View.GONE);
            col.addView(gameRows, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
            gameFoot = game.footer();
            gameFoot.setVisibility(View.GONE);
            col.addView(gameFoot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else { gameRows = null; gameFoot = null; }
        // The foot: what the focused row does, and at its right the controller's buttons (dev.peanuts.ingame.Pop.hints)
        foot = new LinearLayout(c) {
            // The buttons stand beside the line where it keeps the room for its words, else under it (a handheld's narrow menu)
            @Override protected void onMeasure(int w, int h) {
                int least = 0;
                least = Look.dp(c, hints != null ? 56 : 12);
                if (least != getMinimumHeight()) setMinimumHeight(least);
                super.onMeasure(w, h);
            }
        };
        foot.setOrientation(LinearLayout.HORIZONTAL);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(0, Look.dp(c, 8), Look.dp(c, 3), Look.dp(c, 8));
        foot.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        help = new TextView(c);
        help.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        help.setTextColor(app.hearth.skewer.SkewerMenuLook.c(0xFFD0D3D8));
        help.setLineSpacing(0, 1.1f);
        help.setLines(2);   // one height, whatever the line's length
        help.setGravity(Gravity.CENTER_VERTICAL);
        help.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(foot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (up) {
            sheet.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Look.dp(c, 44)));
            sheet.addView(col, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        } else {
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            cl.rightMargin = Look.dp(c, 18);
            sheet.addView(col, cl);
            sheet.addView(box, new LinearLayout.LayoutParams(Look.dp(c, 42), ViewGroup.LayoutParams.MATCH_PARENT));
        }

        Look.touchListener(sheet, on -> buttons());

        // Up and down on the rail switch the tab; left from the rows comes back to the selected tab only (the others take no focus then)
        Look.focusListener(sheet, (old, now) -> {
            if (now != null && now == gameItem) { focusable(true); if (!onGame) game(); return; }
            int i = items.indexOf(now);
            if (i >= 0) {
                focusable(true);
                if (i != selected || onGame) pick(i);
            } else if (now != null && inside(now, sheet)) focusable(false);
        });
    }

    private View clock;
    private View buttonsBox;

    /** The time and the battery at the end of a header, as on Skewer's own screens */
    static View status(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        android.widget.TextClock t = new android.widget.TextClock(c);
        TextView b = new TextView(c);
        for (TextView x : new TextView[] {t, b}) { x.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * app.hearth.skewer.SkewerScale.of(c)); x.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); x.setSingleLine(true); }
        t.setTextColor(Look.TEXT);
        b.setTextColor(Look.QUIET);
        b.setPadding(Look.dp(c, 12), 0, 0, 0);
        l.addView(t);
        l.addView(b);
        Runnable read = () -> {
            android.os.BatteryManager m = (android.os.BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
            int p = m == null ? -1 : m.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
            String now = p > 0 && p <= 100 ? p + "%" : "";
            if (!now.contentEquals(b.getText())) b.setText(now);   // the same text again would lay out, and read, for ever
        };
        l.addOnLayoutChangeListener((v, a1, a2, a3, a4, a5, a6, a7, a8) -> v.post(read));
        read.run();
        return l;
    }

    /** A tab's round button: glass, lit in the accent when it is the chosen one, with a ring while something waits there */
    private static final class Round extends Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private boolean on;
        private Drawable glow;
        Round(Context c) { dp = c.getResources().getDisplayMetrics().density; }
        void set(boolean on, Drawable glow) { this.on = on; this.glow = glow; invalidateSelf(); }
        @Override public void draw(android.graphics.Canvas c) {
            float x = getBounds().exactCenterX(), y = getBounds().exactCenterY(), r = Math.min(getBounds().width(), getBounds().height()) / 2f;
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(on ? app.hearth.skewer.SkewerMenuLook.chosen : Look.ROW);
            c.drawCircle(x, y, r - dp / 2, p);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(dp);
            p.setColor(on ? app.hearth.skewer.SkewerMenuLook.chosenLine : app.hearth.skewer.SkewerMenuLook.line);
            c.drawCircle(x, y, r - dp / 2, p);
            if (glow != null) { glow.setBounds(getBounds()); glow.draw(c); }
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(android.graphics.ColorFilter f) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private int side() { return Look.dp(c, 42); }
    /** 42 round and 10 apart, as Hearth's; all tabs in sight on a low screen */
    private LinearLayout.LayoutParams place() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(side(), side());
        l.gravity = up ? Gravity.CENTER_VERTICAL : Gravity.CENTER_HORIZONTAL;
        int gap = Math.max(Look.dp(c, 2), Math.min(Look.dp(c, 10), itemHeight() - side()));
        if (up) l.rightMargin = gap; else l.bottomMargin = gap;
        return l;
    }

    private void stack(boolean under) {
        foot.setOrientation(under ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        help.setLayoutParams(new LinearLayout.LayoutParams(under ? ViewGroup.LayoutParams.MATCH_PARENT : 0, ViewGroup.LayoutParams.WRAP_CONTENT, under ? 0 : 1));
        if (hints == null) return;
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (under) { l.gravity = Gravity.END; l.topMargin = Look.dp(c, 4); } else l.leftMargin = Look.dp(c, 12);
        hints.setLayoutParams(l);
    }

    /** The foot's line */
    public void help(String line) {
        said = line == null ? "" : line;
        say();
        buttons();
    }

    private String said = "", hinted = "";
    private View sheetOf;
    /** The line under the tab's name */
    private void say() {
        if (sub == null) return;
        String tab = onGame ? "Game" : selected >= 0 && selected < names.length ? names[selected] : "";
        String s = !said.isEmpty() ? said : onGame && rowsOfGame != null ? rowsOfGame.line()
                : tab.equals("Performance") ? "Changes at once, kept for this game" : tab.equals("Display") || tab.equals("Controls") ? "Kept for this game" : tab.equals("General") ? "For every game" : "";
        if (!s.contentEquals(sub.getText())) sub.setText(s);
        sub.setVisibility(View.VISIBLE);
    }

    /** The foot's buttons show while a controller is in use, not under a finger. The foot itself keeps its place and height; only Game, whose rows have no line, has none without them */
    public void buttons() {
        boolean pad = Pop.padAttached();
        // Skewer: what A and B do on the row with the focus: Change on a setting, Confirm and Cancel while it is unlocked, Back from a row to the tabs
        View on = foot.getRootView().findFocus();
        Row row = on instanceof Row ? (Row) on : null;
        boolean free = row != null && row.free(), rows = on != null && !on.isInTouchMode() && inside(on, sheetOf) && !focused();
        String a = row != null && row.changes() ? "Change" : "Select", b = onSession() || rows ? "Back" : "Close", now = a + b + free;
        if (hints != null && !now.equals(hinted)) { foot.removeView(hints); hints = null; }
        hinted = now;
        if (pad != (hints != null)) {
            if (hints != null) { foot.removeView(hints); hints = null; }
            else {
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                l.leftMargin = Look.dp(c, 12);
                foot.addView(hints = Pop.menuHints(c, a, b, free, free ? row::cancel : leave, this::step), l);
            }
        }
        boolean used = pad && !touch.getAsBoolean();
        if (hints != null) hints.setVisibility(used ? View.VISIBLE : View.GONE);
        foot.setVisibility(View.VISIBLE);
    }

    /** The menu opens: the buttons are read again (another controller, another mapping) */
    public void opened() { if (hints != null) { foot.removeView(hints); hints = null; } help(""); }

    /** The first row in sight beside the rail (Game's on Game): where Right from the rail goes */
    public View firstRow() { return onGame && gameRows != null ? firstGameRow() : firstIn(content); }

    /** The first focusable in (top to bottom) that is mostly in sight, else the first at all (a track's chosen choice); null when there is none */
    static View firstIn(View in) {
        if (in == null || in.getVisibility() != View.VISIBLE) return null;
        ArrayList<View> all = new ArrayList<>();
        in.addFocusables(all, View.FOCUS_DOWN);
        android.graphics.Rect r = new android.graphics.Rect();
        for (View v : all) if (v.isShown() && v.getGlobalVisibleRect(r) && r.height() * 2 > v.getHeight()) return dev.peanuts.ui.PanelPolish.landing(v);
        for (View v : all) if (v.isShown()) return dev.peanuts.ui.PanelPolish.landing(v);
        return null;
    }

    private int itemHeight() {   // all tabs in sight on a low screen
        int n = names.length + (gameItem != null ? 1 : 0), high = c.getResources().getDisplayMetrics().heightPixels - Look.dp(c, 28);
        return Math.max(Look.dp(c, 40), Math.min(Look.dp(c, 50), n == 0 ? Look.dp(c, 50) : high / n));
    }

    private View item(String icon, String name) {
        FrameLayout item = new FrameLayout(c);
        ImageView ic = new ImageView(c);
        ic.setScaleType(ImageView.ScaleType.CENTER);
        Drawable d = Look.icon(c, icon, Look.Ink.REST);
        if (d != null) ic.setImageDrawable(d);
        item.addView(ic, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        item.setBackground(new Round(c));
        item.setFocusable(true);
        item.setClickable(true);
        item.setDefaultFocusHighlightEnabled(false);   // the yellow frame alone, over the peanut block
        item.setContentDescription(name);
        item.setId(View.generateViewId());
        return item;
    }

    private static boolean inside(View v, View in) {
        for (Object p = v; p instanceof View; p = ((View) p).getParent()) if (p == in) return true;
        return false;
    }

    private void focusable(boolean all) {
        for (int k = 0; k < items.size(); k++) items.get(k).setFocusable(all || (!onGame && k == selected));
        if (gameItem != null) gameItem.setFocusable(all || onGame);
    }

    /**
     * The shown tab's own action at the right of its header, as a console's menus show one: the controller's button for it and its name ("X All off"),
     * a tap does it too. Not a focus stop: the button is the controller's way. Null label: none (each tab's build starts without one)
     */
    public void action(String key, String label, Runnable run) {
        if (action != null) { head.removeView(action); action = null; }
        if (clock != null) clock.setVisibility(label == null ? View.VISIBLE : View.GONE);
        if (label == null) return;
        LinearLayout a = new LinearLayout(c);
        a.setOrientation(LinearLayout.HORIZONTAL);
        a.setGravity(Gravity.CENTER_VERTICAL);
        a.setPadding(Look.dp(c, 5), Look.dp(c, 4), Look.dp(c, 14), Look.dp(c, 4));
        a.setBackground(Look.round(Look.ROW, Look.dp(c, 999)));
        TextView k = new TextView(c);
        k.setText(app.hearth.skewer.SkewerLook.printed(c, key));
        k.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        k.setTypeface(Typeface.DEFAULT_BOLD);
        k.setTextColor(app.hearth.skewer.SkewerMenuLook.onKey);
        k.setGravity(Gravity.CENTER);
        k.setIncludeFontPadding(false);
        android.graphics.drawable.GradientDrawable dot = new android.graphics.drawable.GradientDrawable();
        dot.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dot.setColor(app.hearth.skewer.SkewerMenuLook.key);
        k.setBackground(dot);
        a.addView(k, new LinearLayout.LayoutParams(Look.dp(c, 24), Look.dp(c, 24)));
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        t.setTextColor(Look.TEXT);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setSingleLine(true);
        t.setPadding(Look.dp(c, 8), 0, 0, 0);
        a.addView(t);
        a.setFocusable(false);
        a.setClickable(true);
        a.setContentDescription(label);
        a.setOnClickListener(v -> run.run());
        head.addView(a, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        action = a;
    }

    /** Whether the controller's focus is on the rail (a tab switched from there keeps it there) */
    public boolean focused() {
        if (gameItem != null && gameItem.isFocused()) return true;
        for (View v : items) if (v.isFocused()) return true;
        return false;
    }

    /** The focus goes to the tab that is open */
    public boolean toTab() {
        View to = onGame && gameItem != null ? gameItem : selected >= 0 && selected < items.size() ? items.get(selected) : null;
        if (to == null) return false;
        focusable(true);
        return to.requestFocus();
    }

    /** Whether the bottom screen's Game shows */
    public boolean onGame() { return onGame; }

    /** A tab picked on the rail: from Game back to the panel's rows, and the panel to that tab unless it shows it already */
    private void pick(int i) {
        boolean was = onGame;
        if (onGame) leaveGame();
        if (i != selected && show != null) show.accept(i);
        else if (was) select(selected);
        opened();
    }

    /** The bottom screen's Game: its rows in place of the panel's; the panel keeps its tab for the way back */
    public void game() {
        if (gameRows == null) return;
        onGame = true;
        content.setVisibility(View.GONE);
        if (content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0)   // the panel's own rows take no focus while hidden (SidePanel.focusFirst)
            ((ViewGroup) ((ViewGroup) content).getChildAt(0)).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        gameRows.setVisibility(View.VISIBLE);
        gameFoot.setVisibility(View.VISIBLE);
        buttons();
        gameRows.scrollTo(0, 0);
        said = "";
        title.setText(rowsOfGame != null ? rowsOfGame.name() : "Game");
        say();
        action(null, null, null);
        opened();
        paintIcons();
        if (!focused()) focusable(false);
        moveBlock(gameItem, placed);
        gameRows.setAlpha(0f);
        gameRows.setTranslationY(Look.dp(c, 8));
        gameRows.animate().alpha(1f).translationY(0f).setStartDelay(Look.TAB_OUT_MS).setDuration(Look.TAB_IN_MS).setInterpolator(Look.OUT).withLayer().start();
    }

    private void leaveGame() {
        onGame = false;
        gameRows.setVisibility(View.GONE);
        gameFoot.setVisibility(View.GONE);
        buttons();
        head.setVisibility(View.VISIBLE);
        if (content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0)
            ((ViewGroup) ((ViewGroup) content).getChildAt(0)).setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        content.setVisibility(View.VISIBLE);
    }

    /** The first of Game's rows (a controller's first focus there), null on the top screen */
    public View firstGameRow() {
        if (gameRows == null || gameRows.getChildCount() == 0) return null;
        java.util.ArrayList<View> f = gameRows.getChildAt(0).getFocusables(View.FOCUS_FORWARD);
        return f.isEmpty() ? null : f.get(0);
    }

    /** Where the menu opens on Game with a controller: on Resume */
    public View openRow() { View r = rowsOfGame == null ? null : rowsOfGame.resume(); return r != null ? r : firstGameRow(); }

    /** The tab after (+1) or before (-1) on the rail, with Game first on the bottom screen: for L and R there (dev.peanuts.app.InGamePanel) */
    public void step(int dir) {
        int n = names.length;
        if (n > 0 && SESSION.equals(names[n - 1])) n--;   // Skewer: This session is no tab of its own
        if (n == 0) return;
        dev.peanuts.ui.MenuFeel.tab(tabs);
        if (onSession()) { game(); return; }
        if (gameRows == null) { if (show != null) show.accept(Math.floorMod(selected + dir, n)); return; }
        int at = onGame ? -1 : selected, to = at + dir;   // -1 is Game
        if (to < -1) to = n - 1;
        if (to >= n) to = -1;
        View f = tabs.getRootView().findFocus();
        boolean inRows = f != null && f != gameItem && !inside(f, tabs) && !inside(f, head);   // the controller was in the rows: it stays in the rows of the next tab
        if (to == -1) game(); else pick(to);
        if (inRows) tabs.post(() -> { View r = firstRow(); if (r != null) r.requestFocus(); });
    }

    /**
     * The rail for these tabs (upstream's names; icons and titles by name), tab selected; show switches the panel to a tab. Built once for a set of tabs, then
     * only the selection moves (a rebuild would take the focus away from the item the controller is on)
     */
    public void tabs(String[] tabNames, int tab, IntConsumer show) {
        this.show = show;
        if (!java.util.Arrays.equals(tabNames, names)) {
            names = tabNames.clone();
            items.clear();
            tabs.removeAllViews();
            selected = -1;
            placed = false;
            int h = itemHeight();
            for (int i = 0; i < names.length; i++) {
                int k = i;
                View item = item(iconOf(names[i]), titleOf(names[i]) + " tab, " + (i + 1) + " of " + names.length);
                item.setOnClickListener(v -> { if (this.show != null && (k != selected || onGame)) { dev.peanuts.ui.MenuFeel.tab(v); pick(k); } });
                items.add(item);
                if (SESSION.equals(names[i])) { item.setVisibility(View.GONE); tabs.addView(item, place()); }
                else if (false) {
                    FrameLayout rest = new FrameLayout(c);
                    FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(side(), side(), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                    fl.bottomMargin = (h - side()) / 2;
                    rest.addView(item, fl);
                    tabs.addView(rest, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
                } else {
                    tabs.addView(item, place());
                }
            }
            // Up and down stay on the rail (the next item by id): the nearest focusable below the last tab would be a row of the content, since the
            // settings sit at the rail's bottom
            List<View> all = new ArrayList<>();
            if (gameItem != null) all.add(gameItem);
            all.addAll(items);
            if (SESSION.equals(names[names.length - 1])) all.remove(all.size() - 1);
            for (int i = 0; i < all.size(); i++) if (up) {
                all.get(i).setNextFocusLeftId(all.get(Math.max(0, i - 1)).getId());
                all.get(i).setNextFocusRightId(all.get(Math.min(all.size() - 1, i + 1)).getId());
            } else {
                all.get(i).setNextFocusUpId(all.get(Math.max(0, i - 1)).getId());
                all.get(i).setNextFocusDownId(all.get(Math.min(all.size() - 1, i + 1)).getId());
            }
        }
        select(tab);
    }

    private void select(int tab) {
        selected = tab;
        if (onGame) { paintIcons(); return; }   // the panel rebuilt a tab while Game shows: the rail stays on Game
        paintIcons();
        for (int i = 0; i < items.size(); i++) items.get(i).setSelected(i == tab);
        if (!focused()) focusable(false);
        title.setText(titleOf(tab >= 0 && tab < names.length ? names[tab] : ""));
        said = "";
        say();
        if (hints != null) { foot.removeView(hints); hints = null; buttons(); }
        if (tab >= 0 && tab < items.size()) moveBlock(items.get(tab), placed);
    }

    private final java.util.Map<View, Round> rounds = new java.util.WeakHashMap<>();
    private Round round(View item) {   // its own even while the focus fills it
        Round r = rounds.get(item);
        if (r == null) rounds.put(item, r = (Round) item.getBackground());
        return r;
    }

    private void paintIcons() {
        boolean any = false;
        boolean session = onSession();
        for (int i = 0; i < items.size(); i++) {
            ImageView ic = (ImageView) ((FrameLayout) items.get(i)).getChildAt(0);
            boolean glow = names[i].equals(litTab);
            any |= glow;
            Drawable d = Look.icon(c, iconOf(names[i]), glow || !onGame && i == selected ? Look.Ink.SELECTED : Look.Ink.REST);
            if (d != null) ic.setImageDrawable(d);
            round(items.get(i)).set(!onGame && i == selected, glow ? ring() : null);
        }
        breathe(any);
        if (gameItem != null) {
            Drawable d = Look.icon(c, "game", onGame || session ? Look.Ink.SELECTED : Look.Ink.REST);
            if (d != null) ((ImageView) ((FrameLayout) gameItem).getChildAt(0)).setImageDrawable(d);
            round(gameItem).set(onGame || session, null);
        }
    }

    /** The column (or the row) of the round tabs: as large as its buttons */
    public View tabsView() { return buttonsBox; }
    /** A row of Game by its name */
    public View gameRow(String name) {
        if (gameRows == null) return null;
        ArrayList<View> found = new ArrayList<>();
        gameRows.findViewsWithText(found, name, View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        return found.isEmpty() ? null : found.get(0);
    }

    static final String SESSION = "Peanuts";
    /** Skewer: This session shows, a page of the Game tab */
    public boolean onSession() { return !onGame && selected >= 0 && selected < names.length && SESSION.equals(names[selected]); }
    /** Opens it from Game's first card */
    /** The tab of this name */
    public void at(String name) { for (int i = 0; i < names.length; i++) if (names[i].equals(name)) pick(i); }
    public void session() { for (int i = 0; i < names.length; i++) if (SESSION.equals(names[i])) { pick(i); View r = firstRow(); tabs.post(() -> { View f = firstRow(); if (f != null) f.requestFocus(); }); return; } }

    private View blockAt;   // the item the block goes to: a later choice wins over an earlier one still waiting for the rail's first layout

    /** The block to an item: sliding (BLOCK_MS) from where it was, or placed at once (the first time, or before the rail is laid out) */
    private void moveBlock(View it, boolean slide) {
        blockAt = it;
        Runnable go = () -> {
            View to = blockAt;
            if (to == null || to.getHeight() == 0) return;
            int y = 0;
            for (View v = to; v != null && v != box; v = v.getParent() instanceof View ? (View) v.getParent() : null) y += v.getTop();
            block.setVisibility(View.VISIBLE);
            block.animate().cancel();
            if (block.getLayoutParams().height != to.getHeight()) { block.getLayoutParams().height = to.getHeight(); block.requestLayout(); }
            if (slide && placed) block.animate().translationY(y).setDuration(Look.BLOCK_MS).setInterpolator(Look.OUT).start();
            else block.setTranslationY(y);
            placed = true;
        };
        if (it.getHeight() > 0) go.run(); else box.post(go);
    }

    // ---- A tab lit while something waits there for the player: the amiibo tab while the game looks for one (dev.peanuts.amiibo.AmiiboWatch) ----

    private static final java.util.Set<Rail> live = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static String litTab;
    private Drawable ring;
    private android.animation.ValueAnimator breath;

    /** Lights a tab by its name (null: none): its icon in the selected colours with a banana ring that breathes slowly, on every rail there is */
    public static void lit(String tab) {
        if (java.util.Objects.equals(tab, litTab)) return;
        litTab = tab;
        for (Rail r : live) if (r.names != null) r.paintIcons();
    }

    private Drawable ring() {
        if (ring == null) {
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setStroke(Look.dp(c, 2), Look.YELLOW);
            g.setColor(app.hearth.skewer.SkewerMenuLook.c(0x14FFD54F));
            g.setCornerRadius(Look.dp(c, 30));
            ring = g;
        }
        return ring;
    }

    private void breathe(boolean on) {
        if (!on) { if (breath != null) { breath.cancel(); breath = null; } return; }
        if (breath != null || !android.animation.ValueAnimator.areAnimatorsEnabled()) return;
        breath = android.animation.ValueAnimator.ofInt(110, 255);   // calm: 1.6 s each way, no pulse
        breath.setDuration(1600);
        breath.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        breath.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        breath.addUpdateListener(v -> { if (ring != null) { ring.setAlpha((int) v.getAnimatedValue()); for (View it : items) it.invalidate(); } });
        breath.start();
    }

    /** The solid icon of a tab, by upstream's name (dev.peanuts.app.ModsPanel's names) */
    public static String iconOf(String tab) {
        switch (tab) {
            case "Peanuts": return "peanut";
            case "Performance": return "bolt";
            case "Display": return "display";
            case "Cheats": return "cheats";
            case "Mods and cheats": return "mods";
            case "Controls": return "controller";
            case "amiibo": return "amiibo";
            case "Players": return "players";
            default: return "settings";
        }
    }

    /** A tab's title in the header ("General", the menu's own settings, reads Menu settings) */
    public static String titleOf(String tab) { return "General".equals(tab) ? "Menu settings" : "Peanuts".equals(tab) ? "This session" : tab; }
}
