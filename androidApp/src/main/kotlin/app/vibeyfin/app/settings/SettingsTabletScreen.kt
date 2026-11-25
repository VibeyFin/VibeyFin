package app.vibeyfin.app.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.vibeyfin.app.components.BackButton
import app.vibeyfin.app.components.BackButtonSpace
import app.vibeyfin.app.components.FloatingBackButton
import app.vibeyfin.app.navigation.PageTransitions
import app.vibeyfin.app.navigation.verticalPageScroll
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.pageInsetsPadding
import app.vibeyfin.app.theme.screenMargin
import app.vibeyfin.ui.settings.CustomKind
import app.vibeyfin.ui.settings.LinkItem
import app.vibeyfin.ui.settings.SettingKey
import app.vibeyfin.ui.settings.SettingsPageId
import app.vibeyfin.ui.settings.SettingsUiState
import app.vibeyfin.ui.settings.ToggleItem
import org.koin.androidx.compose.koinViewModel

private val ListPaneWidth = 380.dp

private val DetailMaxWidth = 640.dp

/**
 * Settings at tablet width: the grouped root on the left, the chosen page on the right, drawn by the same
 * rows as the phone. Tapping a link on the root selects that row (and shows its page) instead of navigating.
 * The selected row is saved across rotation and falls back to the first link to a page with something to set.
 */
@Composable
fun SettingsTabletScreen(
    state: SettingsUiState,
    onToggle: (ToggleItem, Boolean) -> Unit,
    onChoose: (SettingKey, Int) -> Unit,
    onAction: (SettingKey) -> Unit,
    onBack: () -> Unit,
    onPageOpened: (SettingsPageId) -> Unit = {},
    onOpen: (SettingsPageId) -> Unit = {},
    onSearch: (SettingsPageId, String) -> Unit = { _, _ -> },
    editors: Map<CustomKind, HomeRowsEditing> = emptyMap(),
) {
    // The open row is kept, not its page: two root rows can lead to the same page
    var saved by rememberSaveable { mutableStateOf<SettingKey?>(null) }
    // The pages opened inside the right pane from the selected row's page, deepest last, by id; joined so rotation keeps them
    var trail by rememberSaveable { mutableStateOf("") }
    val opened: List<SettingsPageId> = trail.split(TRAIL_SEPARATOR).filter { it.isNotEmpty() }.map { pageIdOrRoot(it) }
    val selected = selectedLink(saved, state.pages)
    val root = state.pages[SettingsPageId.Root]
    val detail = (opened.lastOrNull() ?: selected?.target)?.let { state.pages[it] }
    val openInPane: (LinkItem) -> Unit = { link ->
        if (state.pages[link.target]?.sheet == true) onOpen(link.target) else trail = (opened + link.target).joinToString(TRAIL_SEPARATOR) { it.name }
    }
    val back: () -> Unit = { trail = opened.dropLast(1).joinToString(TRAIL_SEPARATOR) { it.name } }

    BackHandler(enabled = opened.isNotEmpty(), onBack = back)
    val hasPage: (SettingsPageId) -> Boolean = { it in state.pages }
    val margin = screenMargin()

    LaunchedEffect(detail?.id) { detail?.id?.let(onPageOpened) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize().pageInsetsPadding()) {
                Column(Modifier.width(ListPaneWidth).fillMaxHeight().verticalPageScroll()) {
                    Spacer(Modifier.height(BackButtonSpace))

                    if (root != null) {
                        SettingsPageBody(
                            root,
                            hasPage,
                            Modifier.fillMaxWidth().padding(horizontal = margin),
                            selectedLink = selected?.key,
                            onToggle,
                            onChoose,
                            onAction,
                            onOpen = {
                                saved = it.key
                                trail = ""
                            },
                            onSearch = { onSearch(SettingsPageId.Root, it) },
                        )
                    }
                }

                VerticalDivider(Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant)
                AnimatedContent(
                    targetState = PanePage(selected?.key, opened),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    transitionSpec = {
                        when {
                            targetState.opened.size > initialState.opened.size -> PageTransitions.open() togetherWith PageTransitions.under()

                            targetState.opened.size < initialState.opened.size ->
                                (PageTransitions.back() togetherWith PageTransitions.backOut()).apply { targetContentZIndex = -1f }

                            else -> PageTransitions.switchIn() togetherWith PageTransitions.switchOut()
                        }
                    },
                    label = "settings pane",
                ) { pane ->
                    val page = (pane.opened.lastOrNull() ?: selected?.target)?.let { state.pages[it] }

                    Column(
                        Modifier.fillMaxSize().verticalPageScroll(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (pane.opened.isEmpty()) {
                            Spacer(Modifier.height(BackButtonSpace))
                        } else {
                            // A page opened from the one beside the list: its own way back, in the pane
                            Box(Modifier.widthIn(max = DetailMaxWidth).fillMaxWidth().padding(horizontal = margin)) {
                                BackButton(back, Modifier.padding(top = VibeyFinTokens.Space.s2))
                            }
                            Spacer(Modifier.height(VibeyFinTokens.Space.s2))
                        }

                        if (page?.id == SettingsPageId.Seerr) {
                            // Seerr's page is its own screen, drawn here beside the list
                            SeerrSettingsContent(
                                koinViewModel(),
                                Modifier.widthIn(max = DetailMaxWidth).fillMaxWidth().padding(horizontal = margin),
                                onLeave = { saved = null },
                            )
                        } else if (page?.id == SettingsPageId.QuickConnect) {
                            QuickConnectApproveContent(koinViewModel(), Modifier.widthIn(max = DetailMaxWidth).fillMaxWidth().padding(horizontal = margin))
                        } else if (page != null) {
                            SettingsPageBody(
                                page,
                                hasPage,
                                Modifier.widthIn(max = DetailMaxWidth).fillMaxWidth().padding(horizontal = margin),
                                // A link inside the page opens its page here; a language list opens its picker sheet over both panes
                                selectedLink = null,
                                onToggle,
                                onChoose,
                                onAction,
                                onOpen = openInPane,
                                editors = editors,
                            )
                        }
                    }
                }
            }

            FloatingBackButton(onBack)
        }
    }
}

private const val TRAIL_SEPARATOR: String = ","

/** What the right pane shows: the page of the selected root row, or the last of the pages [opened] from it. */
private data class PanePage(val row: SettingKey?, val opened: List<SettingsPageId>)
