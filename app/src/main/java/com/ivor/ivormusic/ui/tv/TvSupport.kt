package com.ivor.ivormusic.ui.tv

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Android TV / set-top box detection. Koda is a phone app first; on a TV it
 * keeps the same screens (the 960dp-wide window gets the tablet layout with a
 * navigation rail) but drives them with a remote: landscape only, and a focus
 * ring on whatever the D-pad has selected.
 */
object TvMode {
    @Volatile
    private var cached: Boolean? = null

    fun isTelevision(context: Context): Boolean {
        cached?.let { return it }
        val app = context.applicationContext ?: context
        val uiMode = app.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val pm = app.packageManager
        val tv = uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        cached = tv
        return tv
    }
}

/**
 * Indication used on TV instead of the ripple: a clearly visible two-tone
 * ring around the focused element (readable on light and dark surfaces from
 * across a room) and a light wash while the OK button is held.
 */
object TvFocusIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        TvFocusNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === TvFocusIndication
    override fun hashCode(): Int = -7_301_233
}

private class TvFocusNode(
    private val interactionSource: InteractionSource,
) : Modifier.Node(), DrawModifierNode {

    private var focused = false
    private var pressed = false

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focused = true
                    is FocusInteraction.Unfocus -> focused = false
                    is PressInteraction.Press -> pressed = true
                    is PressInteraction.Release -> pressed = false
                    is PressInteraction.Cancel -> pressed = false
                }
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val radius = CornerRadius(12.dp.toPx())
        if (pressed) {
            drawRoundRect(color = Color.White.copy(alpha = 0.14f), cornerRadius = radius)
        }
        if (focused) {
            val outer = 5.dp.toPx()
            val inner = 3.dp.toPx()
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.55f),
                topLeft = Offset(outer / 2, outer / 2),
                size = Size(size.width - outer, size.height - outer),
                cornerRadius = radius,
                style = Stroke(width = outer),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(inner / 2, inner / 2),
                size = Size(size.width - inner, size.height - inner),
                cornerRadius = radius,
                style = Stroke(width = inner),
            )
        }
    }
}
