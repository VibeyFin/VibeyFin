import SwiftUI
import Shared

/// The Search tab: the system's search field, and under it what matches, grouped into movies, shows, episodes, people and collections.
struct SearchView: View {
    private static let personPortraitSize: CGFloat = 88
    private static let personColumnMinimum: CGFloat = 100

    @StateObject private var model = SearchObservable()
    @Environment(\.horizontalSizeClass) private var sizeClass
    @State private var text = ""

    /// A Seerr title was tapped: its Seerr page, or the library's when the library has it.
    var onOpenSeerr: (SeerrTitle) -> Void = { _ in }
    /// A studio Seerr found was tapped: its page of titles.
    var onOpenCompany: (SeerrCompany) -> Void = { _ in }
    /// A person Seerr found was tapped: their Seerr page, by TMDB id.
    var onOpenSeerrPerson: (Int32) -> Void = { _ in }
    let onOpenResult: (SearchResult) -> Void
    let onExit: (HomeExit) -> Void

    var body: some View {
        ZStack {
            Brand.bg.ignoresSafeArea()
            VStack(spacing: 0) {
                // The same header as the other tabs, then the field.
                TabHeader(title: Strings.shared.tabSearch)
                GlassSearchField(
                    text: $text,
                    prompt: model.state?.offline == true ? Strings.shared.offlineSearchHint : Strings.shared.searchHint,
                    onSubmit: { model.submit() }
                )
                .screenMargin()
                .padding(.bottom, Space.s2)
                if let state = model.state, showsChips(state) {
                    chips(state).padding(.bottom, Space.s2)
                }
                content.frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            }
        }
        .onAppear { model.start() }
        .onChange(of: text) { _, query in model.setQuery(query) }
        .backMenuTitle(Strings.shared.tabSearch.titleCased())
        .tabRootBar(title: Strings.shared.tabSearch)
        .onChange(of: model.state?.exit != nil) { _, hasExit in
            if hasExit, let exit = model.state?.exit { onExit(exit) }
        }
    }

    /// One view above every answer, so a page that changes doesn't reset the chips' scroll.
    private func showsChips(_ state: SearchUiState) -> Bool {
        !state.showsPrompt && state.message == nil
    }

    /// One button per kind, once something is typed: All lists every group, the others only theirs.
    private func chips(_ state: SearchUiState) -> some View {
        HorizontalRow(scrollsUnderStrip: false, lifts: false) {
            HStack(spacing: Space.s2) {
                ForEach(state.chips, id: \.filter) { chip in
                    // The same chip as Home and a category page; the chosen one fills with ink.
                    FilterChipButton(label: chip.label.titleCased(), active: chip.selected) { model.setFilter(chip.filter) }
                        .accessibilityAddTraits(chip.selected ? .isSelected : [])
                }
            }
        }
    }

    @ViewBuilder
    private var content: some View {
        if let state = model.state {
            if state.showsPrompt && !state.history.isEmpty {
                history(state)
            } else if state.showsPrompt {
                if state.offline {
                    prompt(Strings.shared.offlineSearchPrompt, Strings.shared.offlineBannerHelp)
                } else {
                    prompt(Strings.shared.searchPrompt, Strings.shared.searchPromptHelp)
                }
            } else if state.message == nil && state.noResults == false && state.searched.isEmpty {
                // The first answer for this text is on its way.
                skeleton
            } else if let message = state.message {
                LoadErrorView(message: message, onRetry: { model.retry() }).screenMargin()
            } else if state.noResults {
                prompt(Strings.shared.noSearchResults(query: state.searched), state.offline ? Strings.shared.offlineSearchEmpty : Strings.shared.noSearchResultsHelp)
            } else if state.searched.isEmpty {
                skeleton
            } else {
                results(state)
            }
        } else {
            prompt(Strings.shared.searchPrompt, Strings.shared.searchPromptHelp)
        }
    }

    /// What was searched for before, newest first: a tap runs it again, the cross takes it off, "Clear all" empties the list.
    private func history(_ state: SearchUiState) -> some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 0) {
                HStack {
                    Text(Strings.shared.recentSearches.titleCased()).sectionTitle().accessibilityAddTraits(.isHeader)
                    Spacer()
                    Button(Strings.shared.clearHistory.titleCased()) { model.clearHistory() }
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                ForEach(state.history, id: \.self) { term in
                    HStack(spacing: Space.s3) {
                        Button { text = term } label: {
                            HStack(spacing: Space.s3) {
                                Image(systemName: "clock.arrow.circlepath").foregroundStyle(.secondary)
                                Text(term).font(.body).foregroundStyle(.primary).lineLimit(1)
                                Spacer(minLength: 0)
                            }
                            .frame(minHeight: 44)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(PressableButtonStyle())
                        Button { model.removeFromHistory(term) } label: {
                            Image(systemName: "xmark").foregroundStyle(.secondary).frame(width: 44, height: 44)
                        }
                        .accessibilityLabel(Strings.shared.removeFromHistory(term: term))
                    }
                }
            }
            .screenMargin()
            .padding(.vertical, Space.s2)
        }
    }

    private func prompt(_ title: String, _ help: String) -> some View {
        VStack(spacing: Space.s2) {
            Image(systemName: "magnifyingglass").font(.largeTitle).foregroundStyle(.secondary)
            Text(title).font(.headline).multilineTextAlignment(.center)
            Text(help).font(.subheadline).foregroundStyle(.secondary).multilineTextAlignment(.center)
        }
        .screenMargin()
        // Near the top, under the field: centred it would ride up with the keyboard.
        .padding(.top, 72)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
    }

    private func results(_ state: SearchUiState) -> some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: Space.s2) {
                // The library had nothing, but Seerr's group follows: say so above it (issue #14).
                if state.libraryNoMatch {
                    Text(Strings.shared.libraryNoMatch(query: state.searched))
                        .font(.body)
                        .foregroundStyle(.secondary)
                        .padding(.top, Space.s3)
                }
                ForEach(state.visibleGroups, id: \.kind) { group in
                    Text(group.title.titleCased())
                        .sectionTitle()
                        .padding(.top, Space.s3)
                        .accessibilityAddTraits(.isHeader)
                    // Posters and portraits sit in a narrow grid; episodes are rows, one per line on a phone and more on an iPad.
                    LazyVGrid(
                        columns: [GridItem(.adaptive(minimum: gridMinimum(for: group.kind)), spacing: Space.s3, alignment: .top)],
                        alignment: .leading,
                        spacing: Space.s4
                    ) {
                        ForEach(group.results, id: \.id) { result in
                            Button { model.resultOpened(); onOpenResult(result) } label: { tile(result) }
                                .tileButton(result.asMediaItem())
                                .accessibilityLabel(Strings.shared.searchResultDescription(title: result.title, subtitle: result.subtitle))
                        }
                    }
                }
                if let seerr = state.seerrGroup {
                    seerrGroup(seerr, titled: !state.filter.needsSeerr)
                }
            }
            .screenMargin()
            .padding(.vertical, Space.s2)
            // The older answer stays while the next one is on its way, dimmed.
            .opacity(state.loading ? 0.5 : 1)
        }
    }

    /// Seerr's titles that aren't in the library, always last: the heading (left out when the filter shows nothing else), then the
    /// tiles, three grey tiles while Seerr answers, or why it didn't.
    @ViewBuilder
    private func seerrGroup(_ seerr: SeerrSearch, titled: Bool) -> some View {
        if titled {
            Text(Strings.shared.seerrNotInLibrary.titleCased())
                .sectionTitle()
                .accessibilityAddTraits(.isHeader)
                .padding(.top, Space.s3)
        }
        if let failed = seerr as? SeerrSearchFailed {
            LoadErrorView(message: failed.message, onRetry: { model.retrySeerr() })
        } else {
            if let found = seerr as? SeerrSearchFound {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 110), spacing: Space.s3, alignment: .top)], alignment: .leading, spacing: Space.s4) {
                    ForEach(found.titles, id: \.self) { title in
                        // A tap opens its Seerr page; a long press its Seerr menu (Request, Details, Trailer).
                        Button {
                            model.resultOpened()
                            onOpenSeerr(title)
                        } label: { SeerrPosterTile(title: title) }
                            .seerrTileButton(title)
                    }
                }
                if !found.studios.isEmpty {
                    SeerrCompaniesRow(title: Strings.shared.seerrNetworksAndStudios, companies: found.studios, margin: 0) { company in
                        model.resultOpened()
                        onOpenCompany(company)
                    }
                    .screenMarginBleed()
                    .padding(.top, Space.s3)
                }
                if !found.people.isEmpty {
                    CastSectionView(cast: found.people.map(CastPerson.init), tile: sizeClass == .regular ? 112 : 88, margin: margin, onOpenPerson: openSeerrPerson, title: Strings.shared.searchPeople)
                        .padding(.top, Space.s3)
                }
            } else {
                SkeletonGrid(minimumWidth: 110) { SeerrPosterTile(title: Placeholders.shared.seerrTitle) }
            }
        }
    }

    /// The screen margin the results sit in, which the people row runs out past to the edges.
    private var margin: CGFloat { sizeClass == .regular ? Space.regularMargin : Space.s4 }

    private func openSeerrPerson(_ id: String) {
        guard let personId = Int32(id) else { return }
        model.resultOpened()
        onOpenSeerrPerson(personId)
    }

    @ViewBuilder
    private func tile(_ result: SearchResult) -> some View {
        switch result.kind {
        case .episode: episodeRow(result)
        case .person: personTile(result)
        default: posterTile(result)
        }
    }

    /// The show and episode number need the room a tile doesn't have, so an episode reads as a row with the still beside it.
    private func episodeRow(_ result: SearchResult) -> some View {
        HStack(spacing: Space.s3) {
            picture(result).frame(width: 128)
            VStack(alignment: .leading, spacing: 2) {
                Text(result.title).font(.subheadline.weight(.semibold)).foregroundStyle(.primary).lineLimit(2)
                if let subtitle = result.subtitle {
                    Text(subtitle).font(.caption).foregroundStyle(.secondary).lineLimit(2)
                }
            }
            .multilineTextAlignment(.leading)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .contentShape(Rectangle())
    }

    private func gridMinimum(for kind: SearchKind) -> CGFloat {
        switch kind {
        case .episode: return 300
        case .person: return Self.personColumnMinimum
        default: return 110
        }
    }

    private func personTile(_ result: SearchResult) -> some View {
        VStack(spacing: Space.s2) {
            PortraitView(name: result.title, imageUrl: result.imageUrl, size: Self.personPortraitSize, initialsFont: .headline)
            VStack(spacing: 2) {
                Text(result.title).font(.subheadline.weight(.semibold)).foregroundStyle(.primary).lineLimit(2, reservesSpace: true)
                Text(result.subtitle ?? "").font(.caption).foregroundStyle(.secondary).lineLimit(1, reservesSpace: true)
            }
            .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity, alignment: .top)
        .contentShape(Rectangle())
    }

    private func posterTile(_ result: SearchResult) -> some View {
        VStack(alignment: .leading, spacing: Space.s2) {
            picture(result)
            VStack(alignment: .leading, spacing: 2) {
                Text(result.title).font(.subheadline.weight(.semibold)).foregroundStyle(.primary).lineLimit(2)
                if let subtitle = result.subtitle {
                    Text(subtitle).font(.caption).foregroundStyle(.secondary).lineLimit(1)
                }
            }
            .multilineTextAlignment(.leading)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .contentShape(Rectangle())
    }

    @ViewBuilder
    private func picture(_ result: SearchResult) -> some View {
        switch result.kind {
        case .episode:
            Artwork(url: result.imageUrl, title: result.title, aspectRatio: CGFloat(MediaAspect.shared.WIDE), blurHash: nil)
                .clipShape(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous))
        default:
            Artwork(url: result.imageUrl, title: result.title, aspectRatio: CGFloat(MediaAspect.shared.POSTER), blurHash: nil)
                .clipShape(RoundedRectangle(cornerRadius: Radius.artwork, style: .continuous))
        }
    }

    /// The poster tiles, laid out as the results are (same spacing, padding and margins), so the first answer
    /// replaces them without anything moving.
    private var skeleton: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: Space.s2) {
                SkeletonGrid(minimumWidth: 110) { posterTile(Placeholders.shared.searchResult(kind: .movie)) }
            }
            .screenMargin()
            .padding(.vertical, Space.s2)
        }
        .scrollDisabled(true)
    }
}
