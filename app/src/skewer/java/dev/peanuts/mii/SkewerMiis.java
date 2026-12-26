package dev.peanuts.mii;

import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import app.hearth.skewer.ui.PageItem;

/** Copy and Delete of a Mii on Skewer's page of Miis: the ones Peanuts shows on a second screen. */
public final class SkewerMiis {
    private SkewerMiis() {}

    /** What Y and X do on this card; nothing for New and Import */
    public static List<PageItem> acts(View card) {
        List<PageItem> out = new ArrayList<>();
        if (!(card.getContext() instanceof MiiActivity)) return out;
        MiiActivity a = (MiiActivity) card.getContext();
        for (Map.Entry<String, View> e : a.cards.entrySet()) if (e.getValue() == card) {
            String id = e.getKey();
            PageItem copy = new PageItem(PageItem.BUTTON, "Copy", "", card), del = new PageItem(PageItem.BUTTON, "Delete", "", card);
            copy.act = () -> { MiiStore.Mii m = a.find(id); if (m != null) a.duplicate(m); };
            del.act = () -> { MiiStore.Mii m = a.find(id); if (m != null) a.delete(m); };
            out.add(copy); out.add(del);
        }
        return out;
    }
}
