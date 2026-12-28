import Foundation

extension PlayerPictureInPicture {
    /// The screen turns upright first and the window opens after, so the window does not turn with it.
    func startAfterTurningUpright() {
        Task { @MainActor in
            if OrientationLock.restore() { try? await Task.sleep(nanoseconds: Self.turnDuration) }
            if !start() { OrientationLock.lockLandscape() }
        }
    }
}
