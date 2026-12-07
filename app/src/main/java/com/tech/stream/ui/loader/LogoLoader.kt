package com.tech.stream.ui.loader

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.min

/**
 * Draws the STREAM logo loader driven by [engine]: the approved logo's own geometry (LogoPaths), layered
 * the way the web version layers its SVG. It owns the frame loop: it advances [engine] on every frame and
 * redraws. The background is transparent; the caller provides it. Size it with the logo's aspect ratio
 * (1326 : 1189); effects may glow a little past the box.
 */
@Composable
internal fun LogoLoader(engine: LogoLoaderEngine, modifier: Modifier = Modifier) {
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(engine) {
        while (true) {
            withFrameNanos { nanos ->
                engine.advance(nanos / 1_000_000.0)
                frame = nanos
            }
        }
    }
    LogoLoaderCanvas(engine, modifier, frame)
}

/**
 * Draws the current state of [engine] without advancing it. [tick] only exists so a new value invalidates
 * the draw; [LogoLoader] passes the frame time. Tests and previews use this to render an exact state.
 */
@Composable
internal fun LogoLoaderCanvas(engine: LogoLoaderEngine, modifier: Modifier = Modifier, tick: Long = 0L) {
    val shapes = remember { LogoShapes() }
    Canvas(modifier) {
        tick.let { } // read, so each new tick invalidates this draw
        drawLogoLoader(engine, shapes)
    }
}

/** Paths and paints built once, reused every frame. */
internal class LogoShapes {
    val whiteOutline: Path = PathParser().parsePathString(LogoPaths.WHITE_OUTLINE).toPath().also { it.fillType = PathFillType.EvenOdd }
    val brain: Path = PathParser().parsePathString(LogoPaths.BRAIN_OUTLINE).toPath()
    val scratch = Path()
    val groupPaint = Paint()
    val filterPaint = Paint()
}

private fun c(argb: Int) = Color(argb)

private val RoundJoin = StrokeJoin.Round

internal fun DrawScope.drawLogoLoader(engine: LogoLoaderEngine, shapes: LogoShapes) {
    val boxW = size.width
    val boxH = size.height
    if (boxW <= 0f || boxH <= 0f) return
    val fit = min(boxW / LogoPaths.VIEW_WIDTH, boxH / LogoPaths.VIEW_HEIGHT)
    val left = (boxW - LogoPaths.VIEW_WIDTH * fit) / 2f
    val top = (boxH - LogoPaths.VIEW_HEIGHT * fit) / 2f
    // Layer bounds. The brightness layer is in canvas pixels; group layers (below) are in logo units and
    // must cover the whole viewBox plus the glow that spills past it.
    val bounds = Rect(-boxW, -boxH, boxW * 2f, boxH * 2f)
    val logoBounds = Rect(-LogoPaths.VIEW_WIDTH, -LogoPaths.VIEW_HEIGHT, LogoPaths.VIEW_WIDTH * 2f, LogoPaths.VIEW_HEIGHT * 2f)

    // The soft halo behind the logo (an ellipse, like the web's closest-side radial gradient).
    if (engine.haloOpacity > 0.001f) {
        val center = Offset(boxW / 2f, boxH / 2f)
        val radius = 0.88f * boxW * engine.haloScale
        withTransform({ scale(1f, boxH / boxW, pivot = center) }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(70, 214, 230, 107),
                    0.48f to Color(25, 169, 157, 41),
                    0.74f to Color(25, 169, 157, 0),
                    1f to Color(25, 169, 157, 0),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
                alpha = engine.haloOpacity,
            )
        }
    }

    // Whole-logo brightness (completion) wraps everything in one layer, like CSS `filter: brightness()`.
    val bright = engine.logoBrightness
    val brightLayer = bright > 1.001f
    if (brightLayer) {
        val m = ColorMatrix(
            floatArrayOf(
                bright, 0f, 0f, 0f, 0f,
                0f, bright, 0f, 0f, 0f,
                0f, 0f, bright, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        shapes.filterPaint.colorFilter = ColorFilter.colorMatrix(m)
        drawIntoCanvas { it.saveLayer(bounds, shapes.filterPaint) }
    }

    withTransform({
        translate(left, top)
        scale(fit, fit, pivot = Offset.Zero)
        scale(engine.logoScale, engine.logoScale, pivot = Offset(LogoPaths.VIEW_WIDTH * 0.5f, LogoPaths.VIEW_HEIGHT * 0.49f))
    }) {
        drawArtwork(engine, shapes, logoBounds)
    }

    if (brightLayer) drawIntoCanvas { it.restore() }
}

/** Group opacity, like an SVG `<g opacity>`: draw opaque into a layer, then blend the layer. */
private inline fun DrawScope.group(shapes: LogoShapes, bounds: Rect, alpha: Float, block: DrawScope.() -> Unit) {
    if (alpha <= 0.001f) return
    if (alpha >= 0.999f) {
        block()
        return
    }
    shapes.groupPaint.alpha = alpha
    drawIntoCanvas { it.saveLayer(bounds, shapes.groupPaint) }
    block()
    drawIntoCanvas { it.restore() }
}

private fun DrawScope.drawArtwork(engine: LogoLoaderEngine, shapes: LogoShapes, bounds: Rect) {
    val e = engine
    val lineStroke = LogoPaths.LINE_STROKE
    val blue = c(LogoLoaderEngine.BLUE)
    val teal = c(LogoLoaderEngine.TEAL)

    // ---- White_Outline ----
    drawPath(shapes.whiteOutline, Color.White, alpha = e.outlineOpacity.coerceIn(0f, 1f))

    // ---- Heartbeat: base, then active reveal + pulse trail ----
    val hbStroke = Stroke(width = LogoPaths.HEARTBEAT_STROKE, cap = StrokeCap.Butt, join = RoundJoin)
    if (!e.heartbeatBaseHidden) {
        polyline(shapes.scratch, e, 0f, e.heartbeatLength)
        drawPath(shapes.scratch, teal, alpha = e.heartbeatBaseOpacity.coerceIn(0f, 1f), style = hbStroke)
    }
    group(shapes, bounds, e.heartbeatLayerOpacity) {
        if (e.heartbeatDrawn > 0f) {
            polyline(shapes.scratch, e, 0f, e.heartbeatDrawn * e.heartbeatLength)
            drawPath(shapes.scratch, c(e.heartbeatStroke), style = hbStroke)
        }
        if (e.pulseOpacity > 0.001f) {
            polyline(shapes.scratch, e, e.pulseTrailFrom, e.pulseTrailTo)
            drawPath(shapes.scratch, c(LogoLoaderEngine.TEAL_HI), alpha = (e.pulseOpacity * 0.9f).coerceIn(0f, 1f), style = hbStroke)
        }
    }

    // ---- Brain: base, then active (lit behind the heartbeat pulse) and the pulse spotlight ----
    val brainStroke = Stroke(width = LogoPaths.BRAIN_STROKE, cap = StrokeCap.Butt, join = RoundJoin)
    if (!e.brainBaseHidden) {
        drawPath(shapes.brain, teal, alpha = e.brainBaseOpacity.coerceIn(0f, 1f), style = brainStroke)
    }
    if (e.brainActiveOpacity > 0.001f) {
        val lit = teal.copy(alpha = e.brainActiveOpacity.coerceIn(0f, 1f))
        drawPath(
            shapes.brain,
            brush = Brush.horizontalGradient(
                0f to lit,
                1f to lit.copy(alpha = 0f),
                startX = e.brainSweepX + 20f,
                endX = e.brainSweepX + 280f,
            ),
            style = brainStroke,
        )
    }
    if (e.brainSpotOpacity > 0.001f) {
        val spot = c(LogoLoaderEngine.TEAL_HI).copy(alpha = e.brainSpotOpacity.coerceIn(0f, 1f))
        drawPath(
            shapes.brain,
            brush = Brush.radialGradient(
                0f to spot,
                1f to spot.copy(alpha = 0f),
                center = Offset(e.spotX, e.spotY),
                radius = 240f,
            ),
            style = brainStroke,
        )
    }

    // ---- Neural network: base layer (original geometry at low opacity) ----
    group(shapes, bounds, e.networkBaseOpacity) {
        for (i in e.lines.indices.reversed()) {
            val l = e.lines[i]
            if (!l.baseHidden) drawLine(blue, Offset(l.x0, l.y0), Offset(l.x1, l.y1), strokeWidth = lineStroke)
        }
        for (i in e.nodes.indices.reversed()) {
            val n = e.nodes[i]
            if (!n.baseHidden) drawCircle(blue, radius = n.r, center = Offset(n.cx, n.cy))
        }
    }

    // ---- Neural network: active layer ----
    for (i in e.lines.indices.reversed()) {
        val l = e.lines[i]
        if (!l.activeVisible || l.activeOpacity <= 0.001f || l.drawTo <= l.drawFrom) continue
        drawLine(
            blue,
            Offset(l.x0 + (l.x1 - l.x0) * l.drawFrom, l.y0 + (l.y1 - l.y0) * l.drawFrom),
            Offset(l.x0 + (l.x1 - l.x0) * l.drawTo, l.y0 + (l.y1 - l.y0) * l.drawTo),
            strokeWidth = lineStroke,
            alpha = l.activeOpacity.coerceIn(0f, 1f),
        )
    }
    val trailColor = c(LogoLoaderEngine.BLUE_HI)
    for (l in e.lines) {
        if (l.trailOpacity <= 0.001f || l.trailTo <= l.trailFrom) continue
        drawLine(
            trailColor,
            Offset(l.x0 + (l.x1 - l.x0) * l.trailFrom, l.y0 + (l.y1 - l.y0) * l.trailFrom),
            Offset(l.x0 + (l.x1 - l.x0) * l.trailTo, l.y0 + (l.y1 - l.y0) * l.trailTo),
            strokeWidth = lineStroke,
            alpha = l.trailOpacity.coerceIn(0f, 1f),
        )
    }
    for (n in e.nodes) {
        if (n.haloOpacity <= 0.001f) continue
        val center = Offset(n.cx, n.cy)
        val radius = n.r * n.haloScale
        drawCircle(
            brush = Brush.radialGradient(
                0f to blue.copy(alpha = 0.55f),
                0.55f to blue.copy(alpha = 0.42f),
                1f to blue.copy(alpha = 0f),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
            alpha = n.haloOpacity.coerceIn(0f, 1f),
        )
    }
    for (i in e.nodes.indices.reversed()) {
        val n = e.nodes[i]
        if (n.opacity <= 0.001f) continue
        drawCircle(
            c(LogoLoaderEngine.mix(LogoLoaderEngine.BLUE, LogoLoaderEngine.BLUE_HI, n.bright)),
            radius = n.r * n.scale,
            center = Offset(n.cx, n.cy),
            alpha = n.opacity.coerceIn(0f, 1f),
        )
    }
    if (e.warningOpacity > 0.001f) {
        drawCircle(
            c(LogoLoaderEngine.AMBER),
            radius = e.warningRadius,
            center = Offset(e.warningX, e.warningY),
            alpha = e.warningOpacity.coerceIn(0f, 1f),
            style = Stroke(width = 5f),
        )
    }
    val headBlue = intArrayOf(0xFFF4FBFF.toInt(), LogoLoaderEngine.BLUE_HI, LogoLoaderEngine.BLUE, LogoLoaderEngine.BLUE)
    for (l in e.lines) {
        if (l.headOpacity <= 0.001f) continue
        val center = Offset(l.headX, l.headY)
        drawCircle(
            brush = Brush.radialGradient(
                0f to c(headBlue[0]),
                0.22f to c(headBlue[1]).copy(alpha = 0.95f),
                0.58f to c(headBlue[2]).copy(alpha = 0.32f),
                1f to c(headBlue[3]).copy(alpha = 0f),
                center = center,
                radius = 30f,
            ),
            radius = 30f,
            center = center,
            alpha = l.headOpacity.coerceIn(0f, 1f),
        )
    }

    // ---- Effects ----
    val c7 = e.nodes[6]
    if (e.centerGlowOpacity > 0.001f) {
        val col = c(e.centerGlowColor)
        val center = Offset(c7.cx, c7.cy)
        drawCircle(
            brush = Brush.radialGradient(
                0f to col.copy(alpha = 0.7f),
                0.42f to col.copy(alpha = 0.3f),
                1f to col.copy(alpha = 0f),
                center = center,
                radius = e.centerGlowRadius,
            ),
            radius = e.centerGlowRadius,
            center = center,
            alpha = e.centerGlowOpacity.coerceIn(0f, 1f),
        )
    }
    if (e.energyOpacity > 0.001f) {
        val col = c(e.energyColor)
        val center = Offset(e.energyX, LogoLoaderEngine.TRANSFER_Y)
        drawCircle(
            brush = Brush.radialGradient(
                0f to c(0xFFF4FBFF.toInt()),
                0.25f to col.copy(alpha = 0.95f),
                0.6f to col.copy(alpha = 0.32f),
                1f to col.copy(alpha = 0f),
                center = center,
                radius = 34f,
            ),
            radius = 34f,
            center = center,
            alpha = e.energyOpacity.coerceIn(0f, 1f),
        )
    }
    if (e.pulseOpacity > 0.001f) {
        val tealHi = c(LogoLoaderEngine.TEAL_HI)
        val center = Offset(e.pulseX, e.pulseY)
        drawCircle(
            brush = Brush.radialGradient(
                0f to c(0xFFF2FFFD.toInt()),
                0.22f to tealHi.copy(alpha = 0.95f),
                0.58f to teal.copy(alpha = 0.32f),
                1f to teal.copy(alpha = 0f),
                center = center,
                radius = 36f,
            ),
            radius = 36f,
            center = center,
            alpha = e.pulseOpacity.coerceIn(0f, 1f),
        )
    }
    if (e.completionGlowOpacity > 0.001f) {
        val center = Offset(663f, 594f)
        drawCircle(
            brush = Brush.radialGradient(
                0f to c(0xFFE9FFFC.toInt()).copy(alpha = 0.7f),
                0.35f to c(LogoLoaderEngine.CYAN).copy(alpha = 0.32f),
                1f to teal.copy(alpha = 0f),
                center = center,
                radius = e.completionGlowRadius,
            ),
            radius = e.completionGlowRadius,
            center = center,
            alpha = e.completionGlowOpacity.coerceIn(0f, 1f),
        )
    }
}

/** Builds the part of the heartbeat polyline between two distances (in its own length units). */
private fun polyline(path: Path, engine: LogoLoaderEngine, from: Float, to: Float) {
    path.reset()
    val total = engine.heartbeatLength
    val a = from.coerceIn(0f, total)
    val b = to.coerceIn(0f, total)
    if (b <= a) return
    val (sx, sy) = engine.pointAt(a)
    path.moveTo(sx, sy)
    val cum = engine.heartbeatCumulative
    val pts = LogoPaths.HEARTBEAT
    for (i in 1 until cum.size) {
        if (cum[i] > a && cum[i] < b) path.lineTo(pts[2 * i], pts[2 * i + 1])
    }
    val (ex, ey) = engine.pointAt(b)
    path.lineTo(ex, ey)
}
