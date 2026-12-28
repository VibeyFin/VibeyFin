import Foundation

/// What the Apple TV player shows over the picture.
enum PlayerOverlay: Equatable {
    case hidden
    case controls
    case panel
}

enum PlayerMove: Equatable {
    case left
    case right
    case up
    case down
}

enum PlayerAction: Equatable {
    case skipBack
    case skipForward
    case scrubBack
    case scrubForward
    case showControls
    case openPanel
    case none
}

/// What each direction on the remote does, by what is on screen.
enum PlayerRemoteRules {
    static func action(for move: PlayerMove, overlay: PlayerOverlay, onScrubber: Bool) -> PlayerAction {
        switch overlay {
        case .hidden: return hiddenAction(for: move)
        case .controls: return onScrubber ? scrubberAction(for: move) : buttonRowAction(for: move)
        case .panel: return .none
        }
    }

    private static func hiddenAction(for move: PlayerMove) -> PlayerAction {
        switch move {
        case .left: return .skipBack
        case .right: return .skipForward
        case .up: return .showControls
        case .down: return .openPanel
        }
    }

    private static func scrubberAction(for move: PlayerMove) -> PlayerAction {
        switch move {
        case .left: return .scrubBack
        case .right: return .scrubForward
        case .up, .down: return .none
        }
    }

    private static func buttonRowAction(for move: PlayerMove) -> PlayerAction {
        move == .down ? .openPanel : .none
    }

    /// Where Back goes from `overlay`, or nil when it closes the player. `panelOpenedOver` is what the panel covered.
    static func back(from overlay: PlayerOverlay, panelOpenedOver: PlayerOverlay) -> PlayerOverlay? {
        switch overlay {
        case .panel: return panelOpenedOver
        case .controls: return .hidden
        case .hidden: return nil
        }
    }
}

/// How far a press on the scrubber moves: the longer the viewer keeps pressing, the bigger the step.
enum ScrubStep {
    static func seconds(streak: Int) -> TimeInterval {
        switch streak {
        case ..<4: return 10
        case 4..<10: return 30
        default: return 60
        }
    }

    static func target(from position: TimeInterval, duration: TimeInterval, forward: Bool, streak: Int) -> TimeInterval {
        let step: TimeInterval = ScrubStep.seconds(streak: streak)
        let moved: TimeInterval = forward ? position + step : position - step
        let limit: TimeInterval = duration > 0 ? duration : moved
        return min(max(0, moved), max(0, limit))
    }
}

/// Play/pause can arrive twice for one press (the remote's button and the Now Playing command); the second is dropped.
struct PlayToggleGate {
    let window: TimeInterval
    private var lastAccepted: Date?

    init(window: TimeInterval = 0.3) {
        self.window = window
    }

    mutating func accepts(at now: Date) -> Bool {
        if let lastAccepted, now.timeIntervalSince(lastAccepted) < window { return false }
        lastAccepted = now
        return true
    }
}
