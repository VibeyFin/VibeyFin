package app.vibeyfin.tv.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import app.vibeyfin.app.theme.VibeyFinTokens
import app.vibeyfin.app.theme.animationsEnabled
import app.vibeyfin.tv.theme.TvType
import app.vibeyfin.ui.common.BlurHash
import app.vibeyfin.ui.home.CardPicture
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val BLUR_HASH_CACHE_SIZE: Int = 300
private const val TITLE_LINES: Int = 3

private val blurHashCache: LruCache<String, BitmapPainter> = LruCache(BLUR_HASH_CACHE_SIZE)

/** Artwork at the picture's shape, the blurred stand-in while it loads, or the title on `surface-2` when there is none. */
@Composable
internal fun TvArtwork(picture: CardPicture, title: String, modifier: Modifier = Modifier) {
    val colors = VibeyFinTokens.Colors

    Box(
        modifier = modifier.aspectRatio(picture.aspectRatio).background(colors.surface2),
        contentAlignment = Alignment.Center,
    ) {
        if (picture.url != null) {
            val blurred: Painter? = rememberBlurHashPainter(picture.blurHash, picture.aspectRatio)
            val context = LocalPlatformContext.current
            val fadeMs: Int = if (animationsEnabled()) VibeyFinTokens.Motion.BASE_MS else 0
            val request: ImageRequest = remember(context, picture.url, fadeMs) {
                ImageRequest.Builder(context).data(picture.url).crossfade(fadeMs).build()
            }

            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = blurred,
                error = blurred,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = title,
                style = TvType.meta,
                color = colors.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(VibeyFinTokens.Space.s2),
            )
        }
    }
}

@Composable
private fun rememberBlurHashPainter(blurHash: String?, aspectRatio: Float): Painter? {
    if (blurHash == null) return null

    val key: String = "$blurHash@$aspectRatio"
    val painter: BitmapPainter? by produceState<BitmapPainter?>(initialValue = blurHashCache.get(key), key) {
        if (value != null) return@produceState

        value = withContext(Dispatchers.Default) {
            BlurHash.decode(blurHash, aspectRatio)?.let { image ->
                val bitmap: Bitmap = Bitmap.createBitmap(image.pixels, image.width, image.height, Bitmap.Config.ARGB_8888)

                BitmapPainter(bitmap.asImageBitmap()).also { blurHashCache.put(key, it) }
            }
        }
    }

    return painter
}
