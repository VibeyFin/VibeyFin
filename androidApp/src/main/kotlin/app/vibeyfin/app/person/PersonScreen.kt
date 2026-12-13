package app.vibeyfin.app.person

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vibeyfin.app.components.ArtworkTile
import app.vibeyfin.app.components.BackButtonSpace
import app.vibeyfin.app.components.FloatingBackButton
import app.vibeyfin.app.components.LoadError
import app.vibeyfin.app.components.LocalSkeleton
import app.vibeyfin.app.components.MediaRowSection
import app.vibeyfin.app.components.POSTER_CAPTION_LINES
import app.vibeyfin.app.components.SectionTitle
import app.vibeyfin.app.components.Skeleton
import app.vibeyfin.app.components.Text
import app.vibeyfin.app.components.fullWidth
import app.vibeyfin.app.components.placeholderGridCount
import app.vibeyfin.app.components.placeholderTiles
import app.vibeyfin.app.components.skeleton
import app.vibeyfin.app.navigation.LocalBottomBarPadding
import app.vibeyfin.app.navigation.verticalPageScroll
import app.vibeyfin.app.seerr.SeerrCreditsColumn
import app.vibeyfin.app.seerr.seerrCredits
import app.vibeyfin.app.theme.BrandDisplay
import app.vibeyfin.app.theme.ContentMaxWidth
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.pageInsetsPadding
import app.vibeyfin.app.theme.screenMargin
import app.vibeyfin.domain.model.MediaAspect
import app.vibeyfin.domain.model.MediaItem
import app.vibeyfin.domain.model.SeerrTitle
import app.vibeyfin.ui.common.Placeholders
import app.vibeyfin.ui.common.Strings
import app.vibeyfin.ui.home.HomeExit
import app.vibeyfin.ui.home.MediaRow
import app.vibeyfin.ui.person.PersonUiState
import app.vibeyfin.ui.person.PersonViewModel
import coil3.compose.AsyncImage
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private val WIDE_FROM: Dp = 600.dp
private val POSTER_WIDE: Dp = 168.dp
private val PORTRAIT_SIZE: Dp = 160.dp
private const val BIOGRAPHY_LINES = 4
private const val BIOGRAPHY_FOLDS_FROM = 180
private val LOGO_INSET: Dp = 28.dp

@Composable
fun PersonRoute(
    personId: String,
    onBack: () -> Unit,
    onOpen: (MediaItem) -> Unit,
    onOpenSeerr: (SeerrTitle) -> Unit,
    onExit: (HomeExit) -> Unit,
    viewModel: PersonViewModel = koinViewModel(parameters = { parametersOf(personId) }),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.exit) {
        state.exit?.let(onExit)
    }

    PersonScreen(state, onBack, PersonActions(onOpen, onOpenSeerr, viewModel::onRetry, viewModel::onSeerrRetry))
}

/** What a library person's page does when something on it is tapped. */
class PersonActions(
    val onOpen: (MediaItem) -> Unit,
    val onOpenSeerr: (SeerrTitle) -> Unit,
    val onRetry: () -> Unit,
    val onSeerrRetry: () -> Unit,
)

/** A cast member's page: a round portrait, the name, where and when they were born, the biography, then what they appear in. */
@Composable
fun PersonScreen(state: PersonUiState, onBack: () -> Unit, actions: PersonActions) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth >= WIDE_FROM) PersonGrid(state, actions) else PersonColumn(state, actions)

            FloatingBackButton(onBack)
        }
    }
}

@Composable
private fun PersonColumn(state: PersonUiState, actions: PersonActions) {
    val margin: Dp = screenMargin()
    val onOpen: (MediaItem) -> Unit = actions.onOpen
    val onRetry: () -> Unit = actions.onRetry

    ProfilePageColumn {
        when {
            state.loading -> Skeleton { PersonHeader(PersonPlaceholder, margin) }

            state.message != null -> LoadError(state.message!!, onRetry, modifier = Modifier.padding(horizontal = margin))

            state.person != null -> {
                PersonHeader(state, margin)

                Column(Modifier.padding(horizontal = margin), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s5)) {
                    state.movies.takeIf { it.isVisible }?.let { MediaRowSection(it, margin, onOpen, onSeeAll = null, onRetry = onRetry) }
                    state.shows.takeIf { it.isVisible }?.let { MediaRowSection(it, margin, onOpen, onSeeAll = null, onRetry = onRetry) }
                    state.appearancesMessage?.let { LoadError(it, onRetry) }

                    if (state.noAppearances) ProfileEmptyText(Strings.noAppearances)

                    state.seerrCredits?.let { SeerrCreditsColumn(it, margin, actions.onOpenSeerr, actions.onSeerrRetry) }
                }
            }
        }
    }
}

/** A profile's page on a phone, a person's from the library or from Seerr: room for the back button, then [content] in one scrolling column. */
@Composable
fun ProfilePageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().pageInsetsPadding().verticalPageScroll(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(BackButtonSpace))

        Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4)) {
            content()
            Spacer(Modifier.height(VibeyFinTokens.Space.s5))
        }
    }
}

@Composable
private fun PersonGrid(state: PersonUiState, actions: PersonActions) {
    val margin: Dp = screenMargin()
    val onOpen: (MediaItem) -> Unit = actions.onOpen
    val onRetry: () -> Unit = actions.onRetry
    val skeletonTileCount: Int = placeholderGridCount(POSTER_WIDE, MediaAspect.POSTER, margin)

    ProfilePageGrid(POSTER_WIDE) {
        when {
            state.loading -> fullWidth("skeleton") { Skeleton { PersonHeader(PersonPlaceholder, margin, wide = true) } }

            state.message != null -> fullWidth("error") { LoadError(state.message!!, onRetry) }

            state.person != null -> {
                fullWidth("header") { PersonHeader(state, margin, wide = true) }
                filmography(state.movies, skeletonTileCount, onOpen, onRetry)
                filmography(state.shows, skeletonTileCount, onOpen, onRetry)
                state.appearancesMessage?.let { message -> fullWidth("appearances-error") { LoadError(message, onRetry) } }

                if (state.noAppearances) fullWidth("no-appearances") { ProfileEmptyText(Strings.noAppearances) }

                state.seerrCredits?.let { seerrCredits(it, skeletonTileCount, actions.onOpenSeerr, actions.onSeerrRetry) }
            }
        }
    }
}

/** A profile's page as a grid, a person's or a studio's: room for the back button, then [content] in tiles of at least [tileMinWidth]. */
@Composable
fun ProfilePageGrid(
    tileMinWidth: Dp,
    gridState: LazyGridState = rememberLazyGridState(),
    userScrollEnabled: Boolean = true,
    content: LazyGridScope.() -> Unit,
) {
    val margin = screenMargin()

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(tileMinWidth),
        userScrollEnabled = userScrollEnabled,
        modifier = Modifier.fillMaxSize().pageInsetsPadding(),
        contentPadding = PaddingValues(start = margin, end = margin, bottom = LocalBottomBarPadding.current + VibeyFinTokens.Space.s5),
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s4),
        horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s3),
    ) {
        fullWidth("back-space") { Spacer(Modifier.height(BackButtonSpace)) }
        content()
    }
}

/** A section's heading in a profile page's grid, over its tiles. */
fun LazyGridScope.profileSectionTitle(key: String, title: String) {
    fullWidth(key) { SectionTitle(title, maxLines = 1, modifier = Modifier.padding(top = VibeyFinTokens.Space.s3).semantics { heading() }) }
}

private fun LazyGridScope.filmography(row: MediaRow, skeletonTileCount: Int, onOpen: (MediaItem) -> Unit, onRetry: () -> Unit) {
    if (!row.isVisible) return

    profileSectionTitle("${row.id}-title", row.title)

    when {
        row.loading -> placeholderTiles(skeletonTileCount, "${row.id}-skeleton") { index ->
            ArtworkTile(Placeholders.posterTile.copy(id = "placeholder-$index"), onClick = {}, captionLines = POSTER_CAPTION_LINES)
        }

        row.message != null -> fullWidth("${row.id}-error") { LoadError(row.message.orEmpty(), onRetry) }

        else -> items(row.items.distinctBy { it.id }, key = { "${row.id}-${it.id}" }, contentType = { "poster" }) { item ->
            ArtworkTile(item, onClick = { onOpen(item) }, modifier = Modifier.animateItem(), captionLines = POSTER_CAPTION_LINES)
        }
    }
}

/** Said in place of a profile's titles when there are none. */
@Composable
fun ProfileEmptyText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** What the top of a person's or a studio's page shows. A [logo] is drawn whole inside the circle; a portrait fills it. */
@Immutable
data class ProfileHeaderContent(
    val name: String,
    val imageUrl: String?,
    val facts: List<String>,
    val about: String?,
    /** Said in place of [about] when there is none; null to leave the space out. */
    val aboutMissing: String?,
    val logo: Boolean = false,
)

/** The top of a person's page, and of a studio's: the round picture, the name, the facts and the text about them. Centred on a phone, beside the picture on a tablet. */
@Composable
fun ProfileHeader(content: ProfileHeaderContent, wide: Boolean, margin: Dp) {
    if (wide) {
        Row(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s5)) {
            Portrait(content)
            Box(Modifier.weight(1f).padding(top = VibeyFinTokens.Space.s2)) { ProfileDetails(content, centered = false) }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = margin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
    ) {
        Portrait(content)
        Spacer(Modifier.height(VibeyFinTokens.Space.s2))
        ProfileDetails(content, centered = true)
    }
}

@Composable
private fun PersonHeader(state: PersonUiState, margin: Dp, wide: Boolean = false) {
    val person = state.person ?: return

    ProfileHeader(ProfileHeaderContent(person.name, person.imageUrl, state.facts, person.overview, Strings.noBiography), wide, margin)
}

@Composable
private fun Portrait(content: ProfileHeaderContent) {
    Box(Modifier.size(PORTRAIT_SIZE).skeleton(CircleShape).clip(CircleShape).background(VibeyFinTokens.Colors.surface2), contentAlignment = Alignment.Center) {
        if (!content.logo || content.imageUrl == null) {
            Text(
                Strings.initials(content.name),
                style = BrandDisplay.copy(fontSize = 44.sp),
                color = VibeyFinTokens.Colors.inkMuted,
                // The portrait is named by the picture and the heading; the initials would be read as a stray word
                modifier = Modifier.clearAndSetSemantics { },
            )
        }

        if (content.imageUrl != null) {
            AsyncImage(
                model = content.imageUrl,
                contentDescription = content.name,
                contentScale = if (content.logo) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(if (content.logo) Modifier.padding(LOGO_INSET) else Modifier),
            )
        }
    }
}

@Composable
private fun ProfileDetails(content: ProfileHeaderContent, centered: Boolean) {
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    val about = content.about
    // Saveable: on a tablet the header is a grid item, which forgets plain state when it scrolls out of view
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(VibeyFinTokens.Space.s2),
    ) {
        Text(
            content.name,
            style = BrandDisplay.copy(fontSize = 32.sp, lineHeight = 36.sp),
            color = VibeyFinTokens.Colors.ink,
            textAlign = textAlign,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )

        if (content.facts.isNotEmpty()) {
            Text(Strings.factsLine(content.facts), style = MaterialTheme.typography.titleSmall, color = VibeyFinTokens.Colors.inkMuted, textAlign = textAlign)
        }

        if (about != null || content.aboutMissing != null) {
            Text(
                text = about ?: content.aboutMissing.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (about != null) VibeyFinTokens.Colors.ink else VibeyFinTokens.Colors.inkMuted,
                textAlign = textAlign,
                maxLines = if (expanded) Int.MAX_VALUE else BIOGRAPHY_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(top = VibeyFinTokens.Space.s2)
                    .clickable(enabled = about != null && !LocalSkeleton.current, role = Role.Button, onClickLabel = if (expanded) Strings.less else Strings.more) { expanded = !expanded }
                    .animateContentSize(),
            )
        }

        if (about != null && about.length > BIOGRAPHY_FOLDS_FROM) {
            Text(
                text = if (expanded) Strings.less else Strings.more,
                style = MaterialTheme.typography.labelLarge,
                color = VibeyFinTokens.Colors.inkMuted,
                modifier = Modifier.clickable(enabled = !LocalSkeleton.current) { expanded = !expanded }.padding(vertical = VibeyFinTokens.Space.s1),
            )
        }
    }
}

private val PersonPlaceholder: PersonUiState = PersonUiState(person = Placeholders.person, loading = false)
