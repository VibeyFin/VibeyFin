import Shared

/// One row of Home as the TV draws it: cards, a grey row while it loads, or the message of a row that failed.
enum TvHomeRowModel: Identifiable {
    case cards(key: String, title: String, style: TvCardStyle, items: [MediaItem], continueCards: [String: ContinueCard])
    case loading(key: String, style: TvCardStyle)
    case failed(key: String, title: String, message: String, retry: () -> Void)

    var id: String {
        switch self {
        case let .cards(key, _, _, _, _), let .loading(key, _), let .failed(key, _, _, _): return key
        }
    }

    var cardItems: [MediaItem] {
        if case let .cards(_, _, _, items, _) = self { return items }
        return []
    }
}

func tvHomeRows(state: HomeUiState, retryContinue: @escaping () -> Void, retryRow: @escaping (String) -> Void) -> [TvHomeRowModel] {
    let blocks = TvHomeKt.tvHomeBlocks(layout: state.layout, genreRowLimit: TvHomeKt.TV_GENRE_ROW_LIMIT)

    return blocks.compactMap { block -> TvHomeRowModel? in
        if let continueBlock = block as? HomeBlockContinueWatching {
            return continueRow(continueBlock, state.continueRow, retry: retryContinue)
        } else if let rowBlock = block as? HomeBlockRow {
            return posterRow(rowBlock, retry: retryRow)
        } else if block is HomeBlockPlaceholder {
            return .loading(key: block.key, style: .poster)
        }
        return nil
    }
}

private func continueRow(_ block: HomeBlockContinueWatching, _ row: ContinueRow, retry: @escaping () -> Void) -> TvHomeRowModel? {
    let cards = row.cards.filter { $0.media != nil }

    if !cards.isEmpty {
        return .cards(
            key: block.key,
            title: block.title,
            style: .wide,
            items: cards.compactMap { $0.media },
            continueCards: Dictionary(uniqueKeysWithValues: cards.map { ($0.id, $0) })
        )
    } else if row.loading {
        return .loading(key: block.key, style: .wide)
    } else if let message = row.message {
        return .failed(key: block.key, title: block.title, message: message, retry: retry)
    }
    return nil
}

private func posterRow(_ block: HomeBlockRow, retry: @escaping (String) -> Void) -> TvHomeRowModel? {
    let row = block.row

    if !row.items.isEmpty {
        return .cards(key: block.key, title: row.title, style: .poster, items: row.items, continueCards: [:])
    } else if row.loading {
        return .loading(key: block.key, style: .poster)
    } else if let message = row.message {
        return .failed(key: block.key, title: row.title, message: message, retry: { retry(row.id) })
    }
    return nil
}
