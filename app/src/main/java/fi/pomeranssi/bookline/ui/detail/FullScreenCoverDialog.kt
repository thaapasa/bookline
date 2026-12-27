package fi.pomeranssi.bookline.ui.detail

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.times
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import fi.pomeranssi.bookline.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import coil3.size.Size as CoilSize

private const val MIN_SCALE = 1f
private const val DOUBLE_TAP_SCALE = 2.5f
private const val MAX_SCALE = 5f
private val CoverPadding = 32.dp

/** Shows a cover on the whole screen. Pinch or double-tap to zoom, drag to pan, and tap to close. */
@Composable
internal fun FullScreenCoverDialog(
    imageUrl: String,
    title: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val context = LocalContext.current
        val coverPadding = with(LocalDensity.current) { CoverPadding.toPx() }
        val scope = rememberCoroutineScope()
        val currentOnDismiss by rememberUpdatedState(onDismiss)
        val zoom = remember(imageUrl, coverPadding) { CoverZoomState(coverPadding) }
        // By default, Coil scales the image down to its size on the screen, which blurs it when zoomed.
        val request =
            remember(context, imageUrl) {
                ImageRequest
                    .Builder(context)
                    .data(imageUrl)
                    .size(CoilSize.ORIGINAL)
                    .build()
            }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.9f))
                    .onSizeChanged { zoom.updateViewport(it.toSize()) }
                    .pointerInput(zoom) {
                        detectTapGestures(
                            onTap = { currentOnDismiss() },
                            onDoubleTap = { position ->
                                zoom.animation?.cancel()
                                zoom.animation = scope.launch { zoom.toggle(position) }
                            },
                        )
                    }.pointerInput(zoom) {
                        detectTransformGestures { centroid, pan, scaleChange, _ ->
                            zoom.animation?.cancel()
                            zoom.transform(centroid, pan, scaleChange)
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = request,
                contentDescription = stringResource(R.string.cover_of_book, title),
                contentScale = ContentScale.Fit,
                onSuccess = { zoom.updateImage(it.painter.intrinsicSize) },
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom.scale
                            scaleY = zoom.scale
                            translationX = zoom.offset.x
                            translationY = zoom.offset.y
                        }.padding(CoverPadding),
            )
            // The button has a background because a zoomed cover can be under it.
            FilledTonalIconButton(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.action_close),
                )
            }
        }
    }
}

/** The zoom level of the cover, and its offset in pixels from the center of the screen. */
private class CoverZoomState(
    private val padding: Float,
) {
    var scale by mutableFloatStateOf(MIN_SCALE)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    /** The double-tap animation, which a new gesture cancels. */
    var animation: Job? = null

    private var viewport = Size.Zero
    private var image = Size.Unspecified

    fun updateViewport(size: Size) {
        viewport = size
        offset = limitOffset(offset)
    }

    fun updateImage(size: Size) {
        image = size
        offset = limitOffset(offset)
    }

    /** Zooms so that the point of the cover under [centroid] follows the fingers. */
    fun transform(
        centroid: Offset,
        pan: Offset,
        scaleChange: Float,
    ) {
        val newScale = (scale * scaleChange).coerceIn(MIN_SCALE, MAX_SCALE)
        val focus = centroid - viewport.center
        val newOffset = focus + pan - (focus - offset) * (newScale / scale)
        scale = newScale
        offset = limitOffset(newOffset)
    }

    /** Zooms in to [position], or back out if the cover is already zoomed. */
    suspend fun toggle(position: Offset) {
        val target = if (scale > MIN_SCALE) MIN_SCALE else DOUBLE_TAP_SCALE
        animate(initialValue = scale, targetValue = target) { value, _ ->
            transform(centroid = position, pan = Offset.Zero, scaleChange = value / scale)
        }
    }

    /** Centers the cover while it fits on the screen. A larger cover can move only up to its edges. */
    private fun limitOffset(value: Offset): Offset {
        val available =
            Size(
                width = (viewport.width - 2 * padding).coerceAtLeast(0f),
                height = (viewport.height - 2 * padding).coerceAtLeast(0f),
            )
        val fitted =
            if (image.isSpecified && !image.isEmpty()) {
                image * ContentScale.Fit.computeScaleFactor(image, available)
            } else {
                available
            }
        val maxX = ((fitted.width * scale - viewport.width) / 2).coerceAtLeast(0f)
        val maxY = ((fitted.height * scale - viewport.height) / 2).coerceAtLeast(0f)
        return Offset(x = value.x.coerceIn(-maxX, maxX), y = value.y.coerceIn(-maxY, maxY))
    }
}
