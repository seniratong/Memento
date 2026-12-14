package cn.wuji.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance

// Keep the hit area stationary. Only the face of each control moves on press.
@Composable
private fun AlbumKey(
    label: String, diameter: Dp, click: () -> Unit, enabled: Boolean = true,
    drawFace: DrawScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val travel = remember { Animatable(0f) }
    LaunchedEffect(source) {
        source.interactions.filterIsInstance<PressInteraction>().collectLatest { event ->
            when (event) {
                is PressInteraction.Press -> travel.animateTo(1f, tween(55))
                is PressInteraction.Release -> {
                    // Scroll containers can emit both press and release in the same frame.
                    travel.snapTo(1f)
                    travel.animateTo(0f, tween(155))
                }
                is PressInteraction.Cancel -> travel.animateTo(0f, tween(80))
            }
        }
    }
    IconButton(click, Modifier.size(maxOf(48.dp, diameter)).semantics { contentDescription = label },
        enabled = enabled, interactionSource = source) {
        Canvas(Modifier.size(diameter).graphicsLayer {
            val depth = travel.value
            alpha = if (enabled) 1f else .36f
            scaleX = 1f - depth * .07f
            scaleY = scaleX
            translationY = 1.5.dp.toPx() * depth
        }) {
            // All faces share a 48-unit drawing grid.
            scale(size.width / 48f, size.height / 48f, Offset.Zero) { drawFace() }
        }
    }
}

private val brass = Brush.linearGradient(
    listOf(Color(0xff9a6739), Color(0xffffe9b4), Color(0xffb17b47), Color(0xfff8d698), Color(0xff795032)),
    Offset(5f, 4f), Offset(43f, 45f)
)

@Composable
internal fun ShutterKey(add: () -> Unit) {
    AlbumKey("添加物品", 53.dp, add) {
        val hub = Offset(24f, 24f)
        drawCircle(Color(0xff100c09), 23.8f, Offset(24f, 24.5f))
        drawCircle(brass, 22.7f, hub)
        drawCircle(Color(0xff53331e), 21.9f, hub)
        repeat(48) { notch ->
            rotate(notch * 7.5f, hub) {
                drawLine(Color(0xffdeb785), Offset(24f, 2.3f), Offset(24f, 4.5f), .85f)
            }
        }
        drawCircle(brass, 19.5f, hub)
        drawCircle(Espresso, 18.3f, hub)
        drawCircle(Color(0xff782908), 16.8f, Offset(24f, 24.6f))
        drawCircle(Brush.radialGradient(listOf(Color(0xffed8037), Color(0xffc44c13), Color(0xff9e340d)),
            Offset(18f, 12f), 29f), 16.1f, Offset(24f, 23.4f))
        drawArc(Color(0xfff7b573), 202f, 123f, false, Offset(8.5f, 8f), Size(31f, 31f),
            style = Stroke(.75f, cap = StrokeCap.Round))
        drawLine(Print, Offset(16.8f, 24f), Offset(31.2f, 24f), 2.35f, StrokeCap.Round)
        drawLine(Print, Offset(24f, 16.8f), Offset(24f, 31.2f), 2.35f, StrokeCap.Round)
    }
}

@Composable
internal fun JournalArrow(forward: Boolean, label: String, enabled: Boolean, click: () -> Unit) {
    val ink = palette.onSurface
    val rim = palette.outline
    val face = Brush.verticalGradient(listOf(paper, palette.surfaceVariant), 3f, 45f)
    AlbumKey(label, 32.dp, click, enabled) {
        val hub = Offset(24f, 24f)
        drawCircle(rim, 21.4f, Offset(24f, 25.5f))
        drawCircle(face, 21f, hub)
        drawCircle(rim, 21f, hub, style = Stroke(1.25f))
        drawArc(rim.copy(alpha = .6f), 20f, 140f, false, Offset(6.5f, 6.5f), Size(35f, 35f),
            style = Stroke(1f))
        scale(if (forward) 1f else -1f, 1f, hub) {
            drawPath(Path().apply {
                moveTo(16.5f, 16.3f)
                lineTo(28.5f, 24f)
                lineTo(16.5f, 31.7f)
                close()
            }, ink)
            drawLine(ink, Offset(31f, 17f), Offset(31f, 31f), 2.4f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun CalendarKey(pick: () -> Unit) {
    val outline = if (darkMode) Color(0xffd7ae7a) else Color(0xff5d3821)
    AlbumKey("选择月份", 33.dp, pick) {
        val corner = CornerRadius(4f)
        drawRoundRect(outline, Offset(4f, 8f), Size(40f, 36f), corner)
        drawRoundRect(Print, Offset(6f, 8f), Size(36f, 32.5f), corner)
        drawRoundRect(Color(0xffae4217), Offset(5f, 7f), Size(38f, 12f), corner)
        drawRect(Color(0xffae4217), Offset(5f, 14f), Size(38f, 5f))
        for (x in listOf(14f, 34f)) {
            drawCircle(Espresso, 3.2f, Offset(x, 13f))
            drawLine(outline, Offset(x, 4f), Offset(x, 13f), 5f, StrokeCap.Round)
            drawLine(brass, Offset(x, 4f), Offset(x, 13f), 2.6f, StrokeCap.Round)
        }
        repeat(6) { index ->
            val dot = Offset(14f + index % 3 * 10f, 25f + index / 3 * 9f)
            if (index == 4) drawCircle(Color(0xffb74314), 3.6f, dot)
            else drawRect(Espresso, dot - Offset(2f, 2f), Size(4f, 4f))
        }
    }
}
