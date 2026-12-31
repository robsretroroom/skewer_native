package app.hearth.skewer.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A list that grows by itself keeps the row with the focus in sight, and stays where it is while a button of the bar below it has the focus ("Check again", as the check's results come in). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w830dp-h467dp-land-hdpi")
class ListFollowsTest : Shots() {
    private fun list(bar: Boolean) {
        val state = ScrollState(0); val spot = FocusRequester(); var before by mutableStateOf(0)
        shot("list-follows", keep = false, look = { v ->
            assertTrue("the focus is there", RowsState.held); assertNull(RowsState.fade())
            before = 30; repeat(4) { settle(400); v.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(1245, 700, android.graphics.Bitmap.Config.ARGB_8888))) }; settle(400)
            assertTrue("the list has grown: ${state.maxValue}", state.maxValue > 1000)
            assertNull("the row with the focus is clear of the fade, a button below is no row", RowsState.fade())
            if (bar) assertEquals("the list stays where it is", 0, state.value)
            else {
                assertTrue("the row came back into sight: ${state.value}", state.value > 1000)
                state.dispatchRawDelta(-60f); settle(200)   // half out of sight: the check that every walk makes must see it
                assertNotNull("a row in the fade is seen", RowsState.fade())
            }
        }) {
            androidx.compose.runtime.LaunchedEffect(Unit) { spot.take() }
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxWidth().watched(state).verticalScroll(state)) {
                    repeat(before) { Box(Modifier.fillMaxWidth().height(60.dp)) }
                    Press({}, Modifier.fillMaxWidth(), onFocus = { RowsState.held = true }, focus = if (bar) null else spot) { Box(Modifier.fillMaxWidth().height(60.dp)) }
                }
                Press({}, onFocus = { RowsState.held = true }, focus = if (bar) spot else null) { Box(Modifier.fillMaxWidth().height(60.dp)) }
            }
        }
    }
    @Test fun row() = list(false)
    @Test fun button() = list(true)
}
