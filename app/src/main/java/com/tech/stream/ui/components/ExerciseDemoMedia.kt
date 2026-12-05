package com.tech.stream.ui.components

import android.content.Context
import android.graphics.drawable.Animatable
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.decode.BitmapFactoryDecoder
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.tech.stream.R
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.Slate100
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.TextSecondary

/** Smallest touch target for the demo's own buttons (the app's buttons use 52 dp). */
internal val DEMO_BUTTON_SIZE = 52.dp

/**
 * The one image loader for exercise demos: decodes animated GIFs with the platform ImageDecoder on
 * API 28+ and Coil's own GifDecoder on API 26-27 (the app's minSdk is 26).
 */
internal object DemoImageLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader =
        instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(ImageDecoderDecoder.Factory())
                    else add(GifDecoder.Factory())
                }
                .build()
                .also { instance = it }
        }
}

/** True when the user has turned system animations off (Remove animations / animator scale 0): the demo then starts as a still frame. */
internal fun demoMotionReduced(context: Context): Boolean =
    runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)

/** True when the running animation can be frozen on its current frame (Animatable stop() on API 28+). */
internal val canHoldCurrentFrame: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

/**
 * The exercise demo (an animated GIF from [demoUrl]).
 *
 * - [playing] true: animated. false: stopped.
 * - Pause: on API 28+ the decoded drawable's Animatable is stop()ped, which keeps the frame that is on
 *   screen, and start()ed again on resume. If that is not possible (API 26-27, the drawable is not
 *   Animatable, or it is still running after stop()) the first frame is shown instead (a still decode
 *   of the same file), and playing again reloads the animation.
 * - Never shows a broken image: while loading it is a plain block; on failure an icon block.
 * - [description] is what a screen reader says; the pixels themselves carry no text.
 */
@Composable
internal fun ExerciseDemoMedia(
    demoUrl: String,
    description: String,
    playing: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loader = remember(context) { DemoImageLoader.get(context) }
    var animatable by remember(demoUrl) { mutableStateOf<Animatable?>(null) }
    var holdFailed by remember(demoUrl) { mutableStateOf(false) }
    var failed by remember(demoUrl) { mutableStateOf(false) }

    val canHold = canHoldCurrentFrame && !holdFailed
    // A still first frame is requested only when we are not playing AND cannot freeze a running animation.
    val still = !playing && !(canHold && animatable != null)

    val request = remember(demoUrl, still) {
        ImageRequest.Builder(context)
            .data(demoUrl)
            .apply {
                if (still) {
                    // No GIF decoder for this request: the platform bitmap decoder gives the first frame.
                    decoderFactory(BitmapFactoryDecoder.Factory())
                    // A separate cache key, so the still bitmap is never served to an animated request.
                    memoryCacheKey("$demoUrl#still")
                }
            }
            .build()
    }

    LaunchedEffect(playing, animatable) {
        val running = animatable ?: return@LaunchedEffect
        if (playing) {
            runCatching { running.start() }
        } else if (canHold) {
            val stopped = runCatching { running.stop(); !running.isRunning }.getOrDefault(false)
            if (!stopped) holdFailed = true
        }
    }

    val unavailable = stringResource(R.string.demo_unavailable)
    Box(
        modifier = modifier
            .background(Slate100)
            .clearAndSetSemantics {
                contentDescription = if (failed) unavailable else description
                role = Role.Image
            }
    ) {
        SubcomposeAsyncImage(
            model = request,
            imageLoader = loader,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
            loading = { Box(Modifier.fillMaxSize().background(Slate100)) },
            error = { Box(Modifier.fillMaxSize()) },
            onSuccess = {
                failed = false
                animatable = it.result.drawable as? Animatable
            },
            onError = { failed = true }
        )
        if (failed) DemoUnavailableBlock(Modifier.fillMaxSize())
    }
}

/** Shown over the image area when the file cannot be loaded: an icon and a short line, never a broken image. */
@Composable
private fun DemoUnavailableBlock(modifier: Modifier = Modifier) {
    Column(
        // Scrolls rather than clips when the text size is large and the picture area is small.
        modifier = modifier.background(Slate100).verticalScroll(rememberScrollState()).padding(Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(StreamIcons.VideoPlay, contentDescription = null, tint = TextSecondary)
        Text(
            text = stringResource(R.string.demo_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/** Round icon button of the demo controls: 52 dp, label read by a screen reader. */
@Composable
internal fun DemoIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(DEMO_BUTTON_SIZE),
        colors = IconButtonDefaults.iconButtonColors(containerColor = container, contentColor = content)
    ) {
        Icon(icon, contentDescription = label)
    }
}
