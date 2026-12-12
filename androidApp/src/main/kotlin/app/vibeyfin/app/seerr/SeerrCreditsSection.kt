package app.vibeyfin.app.seerr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.vibeyfin.app.components.LoadError
import app.vibeyfin.app.components.fullWidth
import app.vibeyfin.app.components.placeholderTiles
import app.vibeyfin.app.person.profileSectionTitle
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.seerr.SeerrCreditsUi
import app.vibeyfin.ui.seerr.SeerrRow

/** A person's titles from Seerr on a phone, as either person page shows them: a row of each kind, or one row of both. */
@Composable
fun SeerrCreditsColumn(credits: SeerrCreditsUi, margin: Dp, onOpen: (SeerrTitle) -> Unit, onRetry: () -> Unit) {
    if (credits.empty) return

    Column(verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s5)) {
        credits.rows.filter { it.isVisible }.forEach { SeerrRowSection(it, margin, onOpen, onSeeAll = null) }
        credits.message?.let { LoadError(it, onRetry) }
    }
}

/** The same in a profile page's grid on a wide screen: each row under its own title, in tiles. */
fun LazyGridScope.seerrCredits(credits: SeerrCreditsUi, skeletonTiles: Int, onOpen: (SeerrTitle) -> Unit, onRetry: () -> Unit) {
    if (credits.empty) return

    credits.rows.forEach { seerrCreditRow(it, skeletonTiles, onOpen) }
    credits.message?.let { message -> fullWidth("seerr-error") { LoadError(message, onRetry) } }
}

private fun LazyGridScope.seerrCreditRow(row: SeerrRow, skeletonTiles: Int, onOpen: (SeerrTitle) -> Unit) {
    if (!row.isVisible) return

    profileSectionTitle("seerr-${row.title}-title", row.title)

    if (row.loading) {
        placeholderTiles(skeletonTiles, "seerr-${row.title}-skeleton") { SeerrPosterTile(Placeholders.seerrTitle, Modifier.fillMaxWidth()) }
    } else {
        items(row.titles, key = { "seerr-${it.type}-${it.tmdbId}" }, contentType = { "seerr-poster" }) { title -> SeerrTile(title, onOpen, Modifier.fillMaxWidth()) }
    }
}
