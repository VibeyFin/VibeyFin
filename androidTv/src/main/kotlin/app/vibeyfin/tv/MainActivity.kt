package app.vibeyfin.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import app.vibeyfin.app.components.VibeyFinLogo
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.design.R
import app.vibeyfin.ui.common.Strings

private val BrandFamily = FontFamily(Font(resId = R.font.archivo_condensed_extra_bold, weight = FontWeight.ExtraBold))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent { StartScreen() }
    }
}

@Composable
private fun StartScreen() {
    Row(
        modifier = Modifier.fillMaxSize().background(VibeyFinTokens.Colors.bg),
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s6, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VibeyFinLogo(size = 144.dp)
        Text(Strings.appName, color = VibeyFinTokens.Colors.ink, fontFamily = BrandFamily, fontSize = 72.sp)
    }
}
