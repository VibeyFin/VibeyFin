/// What to do with the system's progress task, given whether there is something to show.
enum DownloadCardStep: Equatable {
    case update, submit, close, withdraw, nothing

    static func next(wanted: Bool, running: Bool, requested: Bool, canSubmit: Bool) -> DownloadCardStep {
        if wanted {
            if running { return .update }
            return !requested && canSubmit ? .submit : .nothing
        }
        if running { return .close }
        return requested ? .withdraw : .nothing
    }
}
