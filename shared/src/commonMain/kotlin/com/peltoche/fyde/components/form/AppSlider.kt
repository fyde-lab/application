package com.peltoche.fyde.components.form

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.peltoche.fyde.theme.AppColors

private val TrackHeight = 4.dp
private val ThumbSize = 20.dp
private val ThumbRing = 4.dp
private val ThumbHalo = 12.dp

/**
 * A discrete slider (design-system.md § Form): a 4dp track, `primary` up to
 * the thumb and `surfaceContainerHighest` past it, a 20dp `primary` thumb
 * ringed with `surface`, with a halo while dragged or pressed. [steps] as in
 * Material's Slider (the values between the ends); arrow keys move a step.
 * [onValueChangeFinished] follows a release or a key step, so a caller can
 * act once the value has settled. [label] and [valueText] are what screen
 * readers say.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val dragged by interactionSource.collectIsDraggedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val active = AppColors.primary
    val inactive = MaterialTheme.colorScheme.surfaceContainerHighest
    val ring = AppColors.surface
    // material3 1.13 only takes a thumb and a track with a SliderState: kept
    // across values and set to [value] on each composition, as its own
    // value-based Slider does, so the caller's value stays the source of truth.
    val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
    state.value = value
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier.semantics {
            contentDescription = label
            stateDescription = valueText
        },
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        thumb = {
            // The halo draws past the thumb's bounds, so the track runs
            // between the ringed thumb's centres at either end.
            val halo = active.copy(alpha = 0.16f)
            Box(
                modifier = Modifier
                    .size(ThumbSize + ThumbRing * 2)
                    .drawBehind { if (dragged || pressed) drawCircle(halo, radius = (ThumbSize / 2 + ThumbHalo).toPx()) }
                    .background(ring, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(ThumbSize).background(active, CircleShape))
            }
        },
        track = { sliderState ->
            val fraction = sliderState.coercedValueAsFraction
            Canvas(modifier = Modifier.fillMaxWidth().height(TrackHeight)) {
                val y = size.height / 2
                val stroke = size.height
                drawLine(inactive, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(active, Offset(0f, y), Offset(size.width * fraction, y), strokeWidth = stroke, cap = StrokeCap.Round)
            }
        },
    )
}
