package com.tech.stream.ui.components

import androidx.compose.ui.geometry.Offset
import kotlin.math.max

/**
 * Maps a landmark from the analysed camera frame onto the preview it is drawn over.
 *
 * MediaPipe returns each landmark as x and y in 0..1 of the frame it was given. The preview does not
 * show that frame whole: PreviewView in FILL_CENTER mode scales the picture by the larger of the two
 * ratios (view / frame) so it covers the view, and crops whatever sticks out, equally on both sides.
 * Drawing "x * canvas width" ignored the crop, so on any camera area that is not exactly the frame's
 * shape the skeleton drifted off the body. This does what the preview does:
 *
 *   scale   = max(viewWidth / frameWidth, viewHeight / frameHeight)
 *   offsetX = (viewWidth  - frameWidth  * scale) / 2        (negative when the sides are cropped)
 *   offsetY = (viewHeight - frameHeight * scale) / 2        (negative when the top and bottom are cropped)
 *
 * The front camera preview is a mirror, so with [mirrored] a landmark's x is flipped first
 * (x -> 1 - x). The analysed image itself is not mirrored, which is why the flip is needed.
 *
 * [frameWidth] and [frameHeight] are the size of the image the landmarks belong to, after rotation, as
 * the session reads them from the analysed frame at run time; nothing here assumes 640 x 480. Display
 * only: the angle, rep and score maths use the raw normalized landmarks and never touch this.
 */
class OverlayTransform(
    val frameWidth: Int,
    val frameHeight: Int,
    val viewWidth: Float,
    val viewHeight: Float,
    val mirrored: Boolean
) {
    init {
        require(frameWidth > 0 && frameHeight > 0) { "frame size must be positive: ${frameWidth}x$frameHeight" }
        require(viewWidth > 0f && viewHeight > 0f) { "view size must be positive: ${viewWidth}x$viewHeight" }
    }

    /** How much the frame is enlarged to cover the view. */
    val scale: Float = max(viewWidth / frameWidth, viewHeight / frameHeight)

    /** Where the left edge of the (scaled) frame sits in the view; negative when the sides are cropped. */
    val offsetX: Float = (viewWidth - frameWidth * scale) / 2f

    /** Where the top edge of the (scaled) frame sits in the view; negative when top and bottom are cropped. */
    val offsetY: Float = (viewHeight - frameHeight * scale) / 2f

    /** View pixel of a landmark given as normalized [nx], [ny] of the analysed frame. */
    fun map(nx: Float, ny: Float): Offset {
        val x = if (mirrored) 1f - nx else nx
        return Offset(offsetX + x * frameWidth * scale, offsetY + ny * frameHeight * scale)
    }

    /** True when the mapped point is inside the visible view (not in the cropped-off part of the frame). */
    fun isVisible(nx: Float, ny: Float): Boolean {
        val p = map(nx, ny)
        return p.x in 0f..viewWidth && p.y in 0f..viewHeight
    }
}
