package app.vibeyfin.app.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vibeyfin.app.theme.ThemeColors
import app.vibeyfin.app.theme.ThemePalettes
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.ui.settings.ChoiceItem
import app.vibeyfin.ui.settings.SettingOption

private const val COLUMNS: Int = 2
private const val PROGRESS_SHARE: Float = 0.62f
private val CardShape: RoundedCornerShape = RoundedCornerShape(20.dp)
private val PreviewShape: RoundedCornerShape = RoundedCornerShape(VibeyFinTokens.Space.s3)
private val PreviewHeight: Dp = 100.dp
private val PosterWidth: Dp = 30.dp
private val PosterHeight: Dp = 44.dp

/** A [ChoiceItem.themePreviews] choice: every theme as a card that previews its own colours, the profile's one selected. */
@Composable
internal fun ThemePickerGrid(item: ChoiceItem, onChoose: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
        item.help?.let { SectionFooter(it) }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
            item.options.chunked(COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
                    row.forEach { option -> ThemeCard(option, option.value == item.value, Modifier.weight(1f)) { onChoose(option.value) } }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(option: SettingOption, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val active: ThemeColors = VibeyFinTokens.Colors
    val previewed: ThemeColors = ThemePalettes.byId(option.code)

    Surface(
        modifier = modifier
            .clip(CardShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = CardShape,
        color = if (selected) active.sparkSoft else active.surface1,
        border = if (selected) BorderStroke(2.dp, active.spark) else null,
    ) {
        Column(Modifier.padding(VibeyFinTokens.Space.s2 + 2.dp), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
            ThemePreview(previewed)
            Row(Modifier.heightIn(min = VibeyFinTokens.Space.s5), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = selected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = active.spark, unselectedColor = active.inkMuted),
                )
                Spacer(Modifier.width(VibeyFinTokens.Space.s2))
                Text(option.label, style = MaterialTheme.typography.titleSmall, color = active.ink)
            }
        }
    }
}

// A Home row in miniature: a title, three posters (one with progress) and a switch that is on, in the theme's own colours
@Composable
private fun ThemePreview(colors: ThemeColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(PreviewHeight)
            .clip(PreviewShape)
            .background(colors.bg)
            .padding(VibeyFinTokens.Space.s2 + 2.dp),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2 - 1.dp),
    ) {
        Bar(colors.ink, width = 52.dp, height = 6.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Poster(colors, progress = true)
            Poster(colors, progress = false)
            Poster(colors, progress = false)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Bar(colors.inkMuted, width = 40.dp, height = 5.dp)
            SwitchOn(colors)
        }
    }
}

@Composable
private fun Bar(color: Color, width: Dp, height: Dp) {
    Box(Modifier.size(width, height).clip(CircleShape).background(color))
}

@Composable
private fun Poster(colors: ThemeColors, progress: Boolean) {
    Box(Modifier.size(PosterWidth, PosterHeight).clip(RoundedCornerShape(4.dp)).background(colors.surface2), contentAlignment = Alignment.BottomStart) {
        if (progress) Box(Modifier.fillMaxWidth(PROGRESS_SHARE).height(3.dp).background(colors.spark))
    }
}

@Composable
private fun SwitchOn(colors: ThemeColors) {
    Box(
        modifier = Modifier.size(28.dp, 16.dp).clip(CircleShape).background(colors.spark).padding(2.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(colors.onSpark))
    }
}
