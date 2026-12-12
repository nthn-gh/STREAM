package com.tech.stream.media

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.FallbackStrategy
import androidx.camera.core.AspectRatio
import androidx.core.content.ContextCompat
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

internal const val MAX_SESSION_VIDEO_BYTES = 5L * 1024L * 1024L
internal const val MAX_SESSION_VIDEO_MS = 60_000L
internal const val TARGET_VIDEO_BITRATE = 400_000
private const val MAX_ACCEPTED_VIDEO_BITRATE = 450_000
internal fun isSessionVideoWithinSizeLimit(file: File) = file.isFile && file.length() in 1..MAX_SESSION_VIDEO_BYTES
internal fun discardSessionVideoFile(file: File?) { file?.delete() }
internal suspend fun <T> withVideoFileCleanup(file: File, action: suspend () -> T): T =
    try { action() } finally { discardSessionVideoFile(file) }

internal data class SessionVideoFile(val file: File, val durationMs: Int, val sizeBytes: Int,
                                     val width: Int, val height: Int)

/** The recording and every intermediate file stay in app-private cache. No audio is enabled. */
class SessionVideoRecorder(private val context: Context) {
    val videoCapture: VideoCapture<Recorder> = VideoCapture.withOutput(
        Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.SD,
                FallbackStrategy.lowerQualityOrHigherThan(Quality.LOWEST)))
            .setAspectRatio(AspectRatio.RATIO_4_3)
            .setTargetVideoEncodingBitRate(TARGET_VIDEO_BITRATE)
            .build()
    )

    private var recording: Recording? = null
    private var captureFile: File? = null
    private var finalized = CompletableDeferred<File?>()
    private var discardOnFinalize = false

    fun start() {
        if (recording != null || captureFile != null) return
        val file = File(context.cacheDir, "session-video-${UUID.randomUUID()}.mp4")
        captureFile = file
        finalized = CompletableDeferred()
        discardOnFinalize = false
        // Leave one frame of muxer headroom so reported MP4 duration stays below 60 seconds.
        val options = FileOutputOptions.Builder(file).setDurationLimitMillis(MAX_SESSION_VIDEO_MS - 100L).build()
        // Calling withAudioEnabled() would request an audio track; deliberately omit it.
        recording = videoCapture.output.prepareRecording(context, options)
            .start(ContextCompat.getMainExecutor(context)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    recording = null
                    val usable = event.error == VideoRecordEvent.Finalize.ERROR_NONE ||
                        event.error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED
                    if (!usable || discardOnFinalize) discardSessionVideoFile(file)
                    finalized.complete(if (usable && !discardOnFinalize && file.isFile) file else null)
                }
            }
    }

    fun pause() { recording?.pause() }
    fun resume() { recording?.resume() }
    fun stop() { recording?.stop() }

    suspend fun stopAndAwait(): File? {
        stop()
        return withTimeoutOrNull(10_000L) { finalized.await() }.also { if (it == null) discard() }
    }

    fun discard() {
        discardOnFinalize = true
        recording?.stop()
        discardSessionVideoFile(captureFile)
        captureFile = null
        if (!finalized.isCompleted) finalized.complete(null)
    }

    /** Called only after finalization. Re-encodes only if the captured file misses a target. */
    internal suspend fun prepareForUpload(file: File): SessionVideoFile? {
        val source = readVideoMetadata(file) ?: return null
        if (source.durationMs < 1) return null
        val needsTranscode = file.length() > MAX_SESSION_VIDEO_BYTES ||
            source.durationMs > MAX_SESSION_VIDEO_MS ||
            source.width > 640 || source.height > 640 ||
            minOf(source.width, source.height) > 360 || source.bitrate > TARGET_VIDEO_BITRATE ||
            source.frameRate == null || source.frameRate > 24 || source.mime != MimeTypes.VIDEO_H264 ||
            source.hasAudio
        val uploadFile = if (needsTranscode) {
            val output = File(context.cacheDir, "session-video-${UUID.randomUUID()}-360p.mp4")
            try {
                transcode(file, output, source.durationMs)
                output
            } catch (_: Exception) {
                output.delete()
                return null
            }
        } else file
        val result = readVideoMetadata(uploadFile)
        if (result == null || !isSessionVideoWithinSizeLimit(uploadFile) ||
            result.durationMs !in 1..MAX_SESSION_VIDEO_MS ||
            result.width > 640 || result.height > 640 || minOf(result.width, result.height) > 360 ||
            result.mime != MimeTypes.VIDEO_H264 || result.hasAudio || result.bitrate > MAX_ACCEPTED_VIDEO_BITRATE ||
            (result.frameRate != null && result.frameRate > 24)) {
            if (uploadFile != file) uploadFile.delete()
            return null
        }
        if (uploadFile != file) file.delete()
        return SessionVideoFile(uploadFile, result.durationMs.toInt(), uploadFile.length().toInt(),
            result.width, result.height)
    }

    private suspend fun transcode(input: File, output: File, durationMs: Long) = suspendCancellableCoroutine<Unit> { continuation ->
        val settings = VideoEncoderSettings.Builder().setBitrate(TARGET_VIDEO_BITRATE).build()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setEncoderFactory(DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(settings).build())
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    if (continuation.isActive) continuation.resume(Unit)
                }
                override fun onError(composition: Composition, result: ExportResult, exception: ExportException) {
                    if (continuation.isActive) continuation.cancel(exception)
                }
            }).build()
        continuation.invokeOnCancellation { transformer.cancel(); output.delete() }
        val mediaItem = MediaItem.Builder().setUri(Uri.fromFile(input))
            .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
                .setEndPositionMs(minOf(durationMs, MAX_SESSION_VIDEO_MS)).build()).build()
        val item = EditedMediaItem.Builder(mediaItem)
            .setRemoveAudio(true)
            .setFrameRate(20)
            .setEffects(Effects(emptyList(), listOf<Effect>(Presentation.createForShortSide(360))))
            .build()
        transformer.start(item, output.absolutePath)
    }
}

private data class VideoMetadata(val durationMs: Long, val width: Int, val height: Int,
                                 val bitrate: Int, val frameRate: Int?, val mime: String?, val hasAudio: Boolean)

private fun readVideoMetadata(file: File): VideoMetadata? = runCatching {
    val retriever = MediaMetadataRetriever()
    val extractor = MediaExtractor()
    try {
        retriever.setDataSource(file.absolutePath)
        extractor.setDataSource(file.absolutePath)
        var mime: String? = null
        var frameRate: Int? = null
        var hasAudio = false
        for (index in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(index)
            val trackMime = format.getString(MediaFormat.KEY_MIME)
            if (trackMime?.startsWith("audio/") == true) hasAudio = true
            if (trackMime?.startsWith("video/") == true) {
                mime = trackMime
                if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) frameRate = format.getInteger(MediaFormat.KEY_FRAME_RATE)
            }
        }
        VideoMetadata(
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong(),
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)!!.toInt(),
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)!!.toInt(),
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                ?: ((file.length() * 8_000L) /
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong().coerceAtLeast(1L)).toInt(),
            frameRate, mime, hasAudio
        )
    } finally {
        retriever.release()
        extractor.release()
    }
}.getOrNull()
