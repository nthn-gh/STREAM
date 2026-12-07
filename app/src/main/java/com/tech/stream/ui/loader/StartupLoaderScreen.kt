package com.tech.stream.ui.loader

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ui.theme.Slate50
import kotlinx.coroutines.delay
import kotlin.math.min

/**
 * Real startup is often quick, so the visible animation catches up faster than the standalone default (1).
 * The sequence and its proportions are unchanged. Same value as the web portal.
 */
internal const val STARTUP_LOADER_SPEED = 1.8f

/** How long the error state stays up before the app carries on to sign-in. Same as the web portal. */
internal const val STARTUP_ERROR_HOLD_MS = 1600L

/** A stuck completion animation must never keep the app from opening. Same as the web portal. */
internal const val STARTUP_COMPLETE_MAX_WAIT_MS = 8000L

private const val LOGO_ASPECT = LogoPaths.VIEW_WIDTH / LogoPaths.VIEW_HEIGHT

/**
 * The startup splash: the STREAM logo, animated by [LogoLoader], driven by the real saved-sign-in restore.
 * [progress] (0-100) is the restore's actual progress; [failed] shows the restrained error state. Once
 * [restoring] ends, the completion animation plays once and then [onDone] runs (exactly once).
 */
@Composable
fun StartupLoaderScreen(
    progress: Int,
    restoring: Boolean,
    failed: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val engine = remember { LogoLoaderEngine(speedScale = STARTUP_LOADER_SPEED, reducedMotion = motionReduced(context)) }
    val currentOnDone by rememberUpdatedState(onDone)
    var completed by remember { mutableStateOf(false) }
    var handedOver by remember { mutableStateOf(false) }

    DisposableEffect(engine) {
        engine.onComplete = { completed = true }
        onDispose { engine.onComplete = null }
    }

    // Real progress only: 100 is sent when the restore has finished, never before.
    LaunchedEffect(engine, progress, restoring, failed) {
        if (failed) {
            engine.setStatus(LogoLoaderEngine.Status.Error)
        } else {
            engine.setStatus(LogoLoaderEngine.Status.Loading)
            engine.setProgress(if (restoring) min(progress, 99).toFloat() else 100f)
        }
    }

    // Hand over exactly once: after the completion animation, or after the error state has been seen.
    LaunchedEffect(completed, failed, restoring) {
        if (handedOver) return@LaunchedEffect
        when {
            failed && !restoring -> {
                delay(STARTUP_ERROR_HOLD_MS)
                handedOver = true
                currentOnDone()
            }
            completed -> {
                handedOver = true
                currentOnDone()
            }
            !restoring -> {
                delay(STARTUP_COMPLETE_MAX_WAIT_MS)
                if (!handedOver) {
                    handedOver = true
                    currentOnDone()
                }
            }
        }
    }

    val loadingLabel = stringResource(R.string.loading_label)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Slate50)
            .semantics {
                contentDescription = loadingLabel
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center,
    ) {
        // Responsive and aspect-correct: 62% of the short side, between 168 dp and 540 dp, never stretched.
        val width = (min(maxWidth.value, maxHeight.value) * 0.62f).coerceIn(168f, 540f).dp
        LogoLoader(engine, Modifier.width(width).aspectRatio(LOGO_ASPECT))
    }
}

/** True when the user has turned system animations off (Remove animations / animator scale 0). */
internal fun motionReduced(context: Context): Boolean =
    runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)
