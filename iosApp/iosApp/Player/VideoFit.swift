import AVFoundation
import Shared

/// The profile's picture size as the layer gravity both engines take.
enum VideoFit {
    static func gravity(_ fit: Int32) -> AVLayerVideoGravity {
        switch fit {
        case ProfileSettings.Companion.shared.VIDEO_FILL: return .resize
        case ProfileSettings.Companion.shared.VIDEO_ZOOM: return .resizeAspectFill
        default: return .resizeAspect
        }
    }
}
