import Foundation
import Shared

/// What the player tells the shared playback model. Positions are milliseconds.
struct PlayerEvents {
    var playing: (Int64) -> Void = { _ in }
    var paused: (Int64) -> Void = { _ in }
    var seeked: (Int64) -> Void = { _ in }
    var position: (Int64) -> Void = { _ in }
    var ended: (Int64) -> Void = { _ in }
    var failed: (PlaybackFailure) -> Void = { _ in }
    var diagnostics: (LiveDiagnostics) -> Void = { _ in }
}
