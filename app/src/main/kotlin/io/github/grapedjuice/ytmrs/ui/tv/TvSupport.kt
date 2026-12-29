package io.github.grapedjuice.ytmrs.ui.tv

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** True when the app is running on Android TV (or a device without a touchscreen). */
val LocalIsTv = compositionLocalOf { false }

/** Width of the left navigation rail shown on Android TV. */
val TV_RAIL_WIDTH: Dp = 96.dp

/** Detects Android TV mode via UiModeManager or missing touchscreen hardware feature. */
fun isAndroidTv(context: Context): Boolean {
    val uiMode = context.getSystemService(UiModeManager::class.java)
    if (uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) return true
    val pm = context.packageManager
    if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) return true
    return !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
}

/**
 * Global Compose indication for Android TV D-pad remote control.
 * Provided as [androidx.compose.foundation.LocalIndication] on TV so every standard clickable card,
 * row, button and menu item automatically renders a bright focus outline when selected with a remote.
 */
class TvFocusIndication(
    private val focusColor: Color = Color.White,
    private val fillColor: Color = Color.White.copy(alpha = 0.14f),
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        TvFocusNode(interactionSource, focusColor, fillColor)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TvFocusIndication) return false
        return focusColor == other.focusColor && fillColor == other.fillColor
    }

    override fun hashCode(): Int = 31 * focusColor.hashCode() + fillColor.hashCode()
}

private class TvFocusNode(
    private val interactionSource: InteractionSource,
    private val focusColor: Color,
    private val fillColor: Color,
) : Modifier.Node(), DrawModifierNode {
    private var focused = false
    private var pressed = false

    override fun onAttach() {
        coroutineScope.launch {
            var focusCount = 0
            var pressCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focusCount++
                    is FocusInteraction.Unfocus -> focusCount = (focusCount - 1).coerceAtLeast(0)
                    is PressInteraction.Press -> pressCount++
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressCount = (pressCount - 1).coerceAtLeast(0)
                }
                val newFocused = focusCount > 0
                val newPressed = pressCount > 0
                if (newFocused != focused || newPressed != pressed) {
                    focused = newFocused
                    pressed = newPressed
                    invalidateDraw()
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val radius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        if (pressed) {
            drawRoundRect(color = fillColor.copy(alpha = 0.28f), cornerRadius = radius)
        } else if (focused) {
            drawRoundRect(color = fillColor, cornerRadius = radius)
            drawRoundRect(
                color = focusColor,
                cornerRadius = radius,
                style = Stroke(width = 2.5.dp.toPx()),
            )
        }
    }
}

/** Adds a crisp TV remote focus border and subtle zoom animation around any composable. */
fun Modifier.tvFocusRing(
    shape: Shape = RoundedCornerShape(14.dp),
    color: Color = Color.White,
    borderWidth: Dp = 2.5.dp,
    scaleOnFocus: Float = 1.05f,
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) scaleOnFocus else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tvScale",
    )
    this
        .onFocusChanged { focused = it.isFocused }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(if (focused) Modifier.border(borderWidth, color, shape) else Modifier)
}

/**
 * Makes a non-clickable component (such as the MiniPlayer driven by pointerInput gestures)
 * navigable and activatable with an Android TV D-pad remote control.
 */
fun Modifier.tvFocusClick(
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = Color.White,
    onClick: () -> Unit,
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.02f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tvClickScale",
    )
    this
        .onFocusChanged { focused = it.isFocused }
        .onKeyEvent { event ->
            if (event.type == KeyEventType.KeyUp && isConfirmKey(event.key)) {
                onClick()
                true
            } else {
                false
            }
        }
        .focusable()
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(if (focused) Modifier.border(2.5.dp, color, shape) else Modifier)
}

/** True for OK / Enter keys emitted by Android TV remotes and keyboards. */
fun isConfirmKey(key: Key): Boolean =
    key == Key.DirectionCenter || key == Key.Enter || key == Key.NumPadEnter
