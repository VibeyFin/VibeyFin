package app.vibeyfin.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.design.R
import app.vibeyfin.ui.common.Strings

private val BrandFamily = FontFamily(Font(resId = R.font.archivo_condensed_extra_bold, weight = FontWeight.ExtraBold))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent { Wordmark() }
    }
}

@Composable
private fun Wordmark() {
    val focusRequester: FocusRequester = remember { FocusRequester() }
    var focused: Boolean by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg), contentAlignment = Alignment.Center) {
        Text(
            text = Strings.appName,
            color = VibeyFinTokens.Colors.ink,
            fontFamily = BrandFamily,
            fontSize = 64.sp,
            modifier = Modifier
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused }
                .focusable()
                .border(2.dp, if (focused) VibeyFinTokens.Colors.ink else Color.Transparent, RoundedCornerShape(VibeyFinTokens.Radius.m3Md))
                .padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s3),
        )
    }
}
