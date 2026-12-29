package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireType
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.skewer.firelight.FireEmberDot
import app.hearth.skewer.firelight.fireText

/** A TV beside the handheld, and under them whether one is connected. */
@Composable
internal fun TvPicture(there: Boolean) {
    val pal = LocalFire.current
    val deep = lerp(pal.bg, pal.text, 0.08f); val line = lerp(pal.bg, pal.text, 0.42f); val foot = lerp(pal.bg, pal.text, 0.2f)
    val sky = lerp(pal.bg, pal.accent, 0.3f); val hill = lerp(pal.bg, pal.accent, 0.12f)
    Canvas(Modifier.fillMaxWidth(0.9f).aspectRatio(230f / 128f).semantics { contentDescription = "A TV beside the handheld" }) {
        val k = size.width / 230f
        scale(k, k, Offset.Zero) {
            fun box(x: Float, y: Float, w: Float, h: Float, r: Float, fill: androidx.compose.ui.graphics.Color, edge: androidx.compose.ui.graphics.Color?) {
                drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(r))
                if (edge != null) drawRoundRect(edge, Offset(x, y), Size(w, h), CornerRadius(r), Stroke(2f))
            }
            box(62f, 6f, 162f, 94f, 7f, deep, if (there) pal.accent else line)
            drawPath(Path().apply { moveTo(120f, 100f); lineTo(166f, 100f); lineTo(172f, 112f); lineTo(114f, 112f); close() }, foot)
            box(6f, 74f, 96f, 48f, 13f, deep, pal.accent)
            box(26f, 80f, 56f, 36f, 3f, sky, null)
            drawPath(Path().apply { moveTo(26f, 104f); lineTo(42f, 91f); lineTo(55f, 99f); lineTo(69f, 87f); lineTo(82f, 97f); lineTo(82f, 116f); lineTo(26f, 116f); close() }, hill)
            drawCircle(line, 4f, Offset(16f, 92f)); drawCircle(line, 4f, Offset(92f, 104f))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { FireEmberDot(there, pal); BasicText(if (there) "TV connected" else "No TV connected", style = fireText(FireType.HINT, pal.sub)) }
}
