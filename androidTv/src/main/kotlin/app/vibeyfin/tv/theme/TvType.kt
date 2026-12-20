package app.vibeyfin.tv.theme

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import app.vibeyfin.design.R

private val BrandFamily: FontFamily = FontFamily(Font(resId = R.font.archivo_condensed_extra_bold, weight = FontWeight.ExtraBold))

private val CentredLine: LineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both)

private fun style(size: Int, line: Int, weight: FontWeight, family: FontFamily? = null): TextStyle = TextStyle(
    fontFamily = family,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    lineHeightStyle = CentredLine,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/** The `androidtv-*` styles of design/tokens.json. */
internal object TvType {
    val hero: TextStyle = style(44, 48, FontWeight.ExtraBold, BrandFamily)
    val title: TextStyle = style(28, 36, FontWeight.Bold)
    val heading: TextStyle = style(16, 24, FontWeight.SemiBold)
    val body: TextStyle = style(14, 20, FontWeight.Normal)
    val meta: TextStyle = style(12, 16, FontWeight.Normal)
    val button: TextStyle = style(14, 20, FontWeight.SemiBold)
    val code: TextStyle = style(64, 70, FontWeight.ExtraBold, BrandFamily)
}
