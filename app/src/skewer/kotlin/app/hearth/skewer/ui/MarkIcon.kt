package app.hearth.skewer.ui

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.hearth.skewer.FireFocus
import app.hearth.skewer.firelight.FireApp
import app.hearth.skewer.firelight.FireMark
import app.hearth.skewer.firelight.markAsIcon

/** Hearth's own logo in place of an icon in one of Peanuts' menus over a game, in the colour the icon would have there. */
class MarkIcon(c: Context) : FrameLayout(c), FireFocus.Inked {
    private var ink by mutableIntStateOf(0)
    override fun ink(color: Int) { ink = color }

    // the drawing ends with its window and is made anew when the menu takes the row back
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (childCount == 0) addView(skewerView(context) {
            val pal = LocalFire.current
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { FireMark(FireApp.Hearth, pal.markAsIcon(if (ink == 0) pal.text else Color(ink)), 26.dp, label = null) }
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); removeAllViews() }
}
