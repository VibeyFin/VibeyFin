import AVFoundation
import Shared

/// The profile's picture size as the layer gravity both engines take.
enum VideoGravity {
    static func of(_ fit: VideoFit) -> AVLayerVideoGravity {
        switch fit {
        case .fill: return .resize
        case .zoom: return .resizeAspectFill
        default: return .resizeAspect
        }
    }
}
