package app.vibeyfin.app.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import kotlinx.coroutines.launch

private const val HELD_MS = 90

/**
 * Press feedback for the rows of a menu or a sheet's list (a subtitle picker, the poster menu, a dropdown): the row under the finger
 * lights up and goes back when let go. Unlike the rest of the app a row does not shrink.
 */
object MenuPressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = MenuPressNode(interactionSource)

    override fun equals(other: Any?) = other === this

    override fun hashCode() = -2
}

/** Gives every row inside [content] the held-row press instead of the app's usual shrink. */
@Composable
fun WithMenuPress(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIndication provides MenuPressIndication, content = content)
}

private class MenuPressNode(private val source: InteractionSource) :
    Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private val held = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                val target = when (interaction) {
                    is PressInteraction.Press -> 1f
                    is PressInteraction.Release, is PressInteraction.Cancel -> 0f
                    else -> return@collect
                }

                launch { held.animateTo(target, tween(HELD_MS)) }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        if (held.value > 0f) drawRect(currentValueOf(LocalThemeColors).sparkSoft.copy(alpha = held.value))

        drawContent()
    }
}
