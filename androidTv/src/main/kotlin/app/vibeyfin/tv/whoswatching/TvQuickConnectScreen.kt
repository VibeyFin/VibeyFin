package app.vibeyfin.tv.whoswatching

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.tv.components.TvButton
import app.vibeyfin.tv.components.TvQrCode
import app.vibeyfin.tv.components.tvSafeArea
import app.vibeyfin.tv.home.requestFocusWhenReady
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.whoswatching.QuickConnectStop
import app.vibeyfin.ui.whoswatching.SignInSheet

private const val EXPIRED_ALPHA = 0.5f
private val ScanCardWidth = 220.dp
private val EnterCardWidth = 470.dp

/** The code to approve in a phone app signed in to the server; Back stops waiting. */
@Composable
internal fun TvQuickConnectScreen(sheet: SignInSheet.QuickConnect, serverName: String?, onNewCode: () -> Unit, onUsePassword: () -> Unit) {
    val firstButton: FocusRequester = remember { FocusRequester() }
    val expired: Boolean = sheet.stop == QuickConnectStop.Expired
    val showsButtons: Boolean = !sheet.approved

    LaunchedEffect(sheet.stop, sheet.approved) { if (showsButtons) firstButton.requestFocusWhenReady() }

    Column(
        modifier = Modifier.fillMaxSize().tvSafeArea(),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        serverName?.let { Text(it, style = TvType.meta, color = VibeyFinTokens.Colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text(Strings.quickConnect, style = TvType.title, color = VibeyFinTokens.Colors.ink)

        when {
            sheet.approved -> Approved()

            sheet.stop == QuickConnectStop.Off -> {
                Text(sheet.message.orEmpty(), style = TvType.body, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center)
                TvButton(Strings.signInWithPassword, onUsePassword, primary = true, modifier = Modifier.focusRequester(firstButton))
            }

            else -> {
                Text(Strings.quickConnectLead, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted, textAlign = TextAlign.Center)
                Cards(sheet, expired)

                if (sheet.stop != null) {
                    Text(sheet.message.orEmpty(), style = TvType.body, color = VibeyFinTokens.Colors.danger, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3)) {
                        TvButton(
                            label = if (expired) Strings.quickConnectNewCode else Strings.tryAgain,
                            onClick = onNewCode,
                            primary = true,
                            modifier = Modifier.focusRequester(firstButton),
                        )
                        TvButton(Strings.signInWithPassword, onUsePassword)
                    }
                } else {
                    Waiting(sheet.status ?: Strings.quickConnectGettingCode)
                    TvButton(Strings.signInWithPassword, onUsePassword, primary = true, modifier = Modifier.focusRequester(firstButton))
                }
            }
        }
    }
}

@Composable
private fun Cards(sheet: SignInSheet.QuickConnect, expired: Boolean) {
    val link: String? = sheet.link

    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4)) {
        if (link != null) ScanCard(link, Modifier.fillMaxHeight())
        EnterCard(sheet, expired, Modifier.fillMaxHeight())
    }
}

@Composable
private fun ScanCard(link: String, modifier: Modifier) {
    Column(
        modifier = modifier.width(ScanCardWidth).card(),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TvQrCode(link)
        Text(Strings.quickConnectScan, style = TvType.body, color = VibeyFinTokens.Colors.ink, textAlign = TextAlign.Center)
    }
}

@Composable
private fun EnterCard(sheet: SignInSheet.QuickConnect, expired: Boolean, modifier: Modifier) {
    Column(
        modifier = modifier.width(EnterCardWidth).card(),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2, Alignment.CenterVertically),
    ) {
        Text(Strings.quickConnectOrEnterCode, style = TvType.meta, color = VibeyFinTokens.Colors.inkMuted)
        Code(sheet, expired)
        Steps()
    }
}

@Composable
private fun Modifier.card(): Modifier = this
    .background(VibeyFinTokens.Colors.surface1, RoundedCornerShape(VibeyFinTokens.Radius.m3Md))
    .padding(horizontal = VibeyFinTokens.Space.s5, vertical = VibeyFinTokens.Space.s4)

@Composable
private fun Steps() {
    Column(verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s1)) {
        Strings.quickConnectSteps.forEachIndexed { index, step ->
            Text("${index + 1}. $step", style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)
        }
    }
}

@Composable
private fun Code(sheet: SignInSheet.QuickConnect, expired: Boolean) {
    val code: String = sheet.shownCode.orEmpty()

    Text(
        text = code.ifEmpty { Strings.quickConnectGettingCode },
        style = if (code.isEmpty()) TvType.body else TvType.code.copy(letterSpacing = 6.sp),
        color = if (expired || code.isEmpty()) VibeyFinTokens.Colors.inkMuted.copy(alpha = EXPIRED_ALPHA) else VibeyFinTokens.Colors.ink,
        textDecoration = if (expired) TextDecoration.LineThrough else null,
        modifier = Modifier.clearAndSetSemantics { contentDescription = sheet.spokenCode.orEmpty() },
    )
}

@Composable
private fun Waiting(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2)) {
        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = VibeyFinTokens.Colors.inkMuted)
        Text(text, style = TvType.body, color = VibeyFinTokens.Colors.inkMuted)
    }
}

@Composable
private fun Approved() {
    Icon(Icons.Filled.Check, contentDescription = null, tint = VibeyFinTokens.Colors.ink, modifier = Modifier.size(48.dp))
    Text(Strings.quickConnectApproved, style = TvType.title, color = VibeyFinTokens.Colors.ink)
    Waiting(Strings.quickConnectSigningIn)
}
