import SwiftUI
import UIKit
import Shared

/// Artwork at `aspectRatio`, or the title on a plain `surface-2` tile when there is none. While the image
/// loads, or if it fails, the tile shows `blurHash` (the server's blurred stand-in for the picture) and the
/// picture fades in over it; without a hash the tile's own colour shows.
struct Artwork: View {
    let url: String?
    let title: String
    let aspectRatio: CGFloat
    var blurHash: String?
    /// False in small thumbnails beside a title: a neutral film symbol stands in, so the title is not written twice.
    var showsTitle = true

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.redactionReasons) private var redactionReasons: RedactionReasons

    /// `dur-base` in `design/tokens.json`; no fade when the system asks for Reduce Motion.
    private var fade: Animation? { reduceMotion ? nil : .easeIn(duration: 0.14) }

    var body: some View {
        // The colour sets the size from the aspect ratio; the image fills it and is cropped to it.
        Brand.surface2
            .aspectRatio(aspectRatio, contentMode: .fit)
            .overlay {
                if redactionReasons.contains(.placeholder) {
                    EmptyView()
                } else if let url = url.flatMap(URL.init(string:)) {
                    // Each picture gets the tile's exact size and is cropped to it. Left to size itself, a picture and its BlurHash
                    // (both larger than the tile) end up offset from each other, and a strip of the blur shows at one edge.
                    GeometryReader { geo in
                        CachedImage(url: url, fade: fade) { image in
                            image.resizable().scaledToFill().frame(width: geo.size.width, height: geo.size.height).clipped()
                        } placeholder: {
                            if let blurHash, let blurred = BlurHashCache.image(for: blurHash, aspectRatio: aspectRatio) {
                                Image(uiImage: blurred)
                                    .resizable()
                                    .interpolation(.medium)
                                    .scaledToFill()
                                    .frame(width: geo.size.width, height: geo.size.height)
                                    .clipped()
                            } else {
                                Color.clear
                            }
                        }
                        .frame(width: geo.size.width, height: geo.size.height)
                    }
                } else if !showsTitle {
                    Image(systemName: "film").font(.title3).foregroundStyle(.tertiary).accessibilityHidden(true)
                } else {
                    Text(title)
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                        .lineLimit(3)
                        .padding(Space.s2)
                }
            }
            .clipped()
    }
}

/// Decoded pictures kept in memory. `AsyncImage` keeps none of its own and leans on `URLCache`, whose memory part is too small
/// for backdrops, so a page that scrolls away and back (the hero carousel) would fetch and show its BlurHash all over again.
enum ImageMemoryCache {
    private static let images: NSCache<NSURL, UIImage> = {
        let cache = NSCache<NSURL, UIImage>()
        cache.totalCostLimit = 150 * 1024 * 1024
        return cache
    }()

    static func image(for url: URL) -> UIImage? { images.object(forKey: url as NSURL) }

    static func load(_ url: URL) async -> UIImage? {
        if let cached = image(for: url) { return cached }
        guard let (data, response) = try? await URLSession.shared.data(from: url),
              (response as? HTTPURLResponse).map({ (200..<300).contains($0.statusCode) }) ?? true,
              let image = UIImage(data: data) else { return nil }
        let cost = Int(image.size.width * image.scale * image.size.height * image.scale * 4)
        images.setObject(image, forKey: url as NSURL, cost: cost)
        return image
    }
}

/// Like `AsyncImage`, but a picture already loaded shows at once, with no placeholder and no fade.
struct CachedImage<Content: View, Placeholder: View>: View {
    let url: URL
    var fade: Animation?
    @ViewBuilder let content: (Image) -> Content
    @ViewBuilder let placeholder: () -> Placeholder

    @State private var loaded: UIImage?

    var body: some View {
        let shown = loaded ?? ImageMemoryCache.image(for: url)
        ZStack {
            placeholder()
            if let shown {
                content(Image(uiImage: shown)).transition(.opacity)
            }
        }
        .task(id: url) {
            guard ImageMemoryCache.image(for: url) == nil else { return }
            let image = await ImageMemoryCache.load(url)
            withAnimation(fade) { loaded = image }
        }
    }
}

/// Decodes each BlurHash once: a grid redraws its tiles often, and the picture only depends on the hash and the shape.
private enum BlurHashCache {
    private static let images = NSCache<NSString, UIImage>()

    static func image(for hash: String, aspectRatio: CGFloat) -> UIImage? {
        let key = "\(hash)@\(aspectRatio)" as NSString
        if let cached = images.object(forKey: key) { return cached }
        guard let image = BlurHashImages.shared.image(hash: hash, aspectRatio: Float(aspectRatio)) else { return nil }
        images.setObject(image, forKey: key)
        return image
    }
}
