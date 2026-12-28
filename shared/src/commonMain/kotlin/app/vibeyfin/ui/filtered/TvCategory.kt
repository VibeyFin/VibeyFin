package app.vibeyfin.ui.filtered

/** What a TV category page shows under its title: placeholders, the failure, the empty text, or the posters. */
enum class TvCategoryPhase { Loading, Failed, Empty, Content }

fun tvCategoryPhase(state: FilteredListUiState): TvCategoryPhase {
    val list = state.list

    return when {
        list.items.isNotEmpty() -> TvCategoryPhase.Content
        list.loading -> TvCategoryPhase.Loading
        list.message != null -> TvCategoryPhase.Failed
        else -> TvCategoryPhase.Empty
    }
}

/** The buttons are grey placeholders only while the page first opens; once a button has changed the page they stay focusable, so focus is never lost. */
fun tvCategoryButtonsPending(state: FilteredListUiState): Boolean = tvCategoryPhase(state) == TvCategoryPhase.Loading && state.tvChips.none { it.active }
