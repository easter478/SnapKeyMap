package com.heykay.snapkeymap.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * A slim slider: a thin track, a round bead with a soft halo while dragged, and a value bubble above
 * the bead. Replaces Material's thick-bar slider. TalkBack can still set the value.
 */
@Composable
fun BeadSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    bubble: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val change by rememberUpdatedState(onValueChange)
    // A press and a drag are tracked apart: a drag cancels the press, but the bead is still held.
    var pressed by remember { mutableStateOf(false) }
    var dragged by remember { mutableStateOf(false) }
    val dragging = pressed || dragged
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    fun snap(v: Float): Float {
        var x = v.coerceIn(valueRange.start, valueRange.endInclusive)
        if (steps > 0) {
            val step = span / (steps + 1)
            x = valueRange.start + ((x - valueRange.start) / step).roundToInt() * step
        }
        return x
    }
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val halo by animateDpAsState(if (dragging) 9.dp else 4.dp, tween(120), label = "halo")
    val pop by animateFloatAsState(if (dragging) 1f else 0f, tween(120), label = "bubble")
    BoxWithConstraints(
        modifier.fillMaxWidth().height(48.dp).semantics(mergeDescendants = true) {
            progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
            setProgress { v -> change(snap(v)); true }
        },
    ) {
        val width = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val bead = 24.dp
        fun at(x: Float) = snap(valueRange.start + (x / width).coerceIn(0f, 1f) * span)
        Box(
            Modifier.matchParentSize()
                .pointerInput(valueRange, steps) {
                    detectTapGestures(onPress = { o ->
                        pressed = true
                        change(at(o.x))
                        tryAwaitRelease()
                        pressed = false
                    })
                }
                .pointerInput(valueRange, steps) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> dragged = true; change(at(o.x)) },
                        onDragEnd = { dragged = false },
                        onDragCancel = { dragged = false },
                    ) { c, _ -> c.consume(); change(at(c.position.x)) }
                },
        )
        Box(
            Modifier.align(Alignment.CenterStart).fillMaxWidth().height(6.dp)
                .clip(RoundedCornerShape(3.dp)).background(colors.surfaceVariant),
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(RoundedCornerShape(3.dp)).background(colors.primary))
        }
        val x = maxWidth * fraction - bead / 2
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = x - halo).size(bead + halo * 2)
                .clip(CircleShape).background(colors.primary.copy(alpha = 0.28f)),
        )
        // The bead: a light centre inside a ring of the theme colour, a little larger while dragged.
        val grow by animateDpAsState(if (dragging) 3.dp else 0.dp, tween(120), label = "grow")
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = x - grow).size(bead + grow * 2)
                .shadow(4.dp, CircleShape).clip(CircleShape).background(colors.primary).padding(4.dp)
                .clip(CircleShape).background(colors.surfaceContainerLowest),
        )
        if (bubble != null && pop > 0f) {
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = x + bead / 2, y = (-28).dp)
                    .graphicsLayer {
                        alpha = pop
                        scaleX = 0.7f + 0.3f * pop
                        scaleY = 0.7f + 0.3f * pop
                        translationX = -size.width / 2
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(MaterialTheme.shapes.small).background(colors.primary)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(bubble, style = MaterialTheme.typography.labelMedium, color = colors.onPrimary, maxLines = 1)
            }
        }
    }
}
