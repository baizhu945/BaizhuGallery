package org.fossifymigration.baizhu.gallery.helpers

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

// Glide retains the compressed data and a full-canvas pixel buffer per running GIF.
// These are preview budgets, not file validity limits or limits on the full-screen viewer.
private const val MAX_ANIMATION_PIXELS = 1024L * 1024L
private const val MAX_ANIMATION_BYTES = 768 * 1024
private const val GIF_HEADER_BYTES = 10
private const val GIF_SIGNATURE_BYTES = 6
private const val BUFFER_BYTES = 8192
private const val CANVAS_PIXELS_PER_THUMBNAIL_PIXEL = 16L
private const val ENCODED_BYTES_PER_THUMBNAIL_PIXEL = 8L

internal data class GifPreviewBudget(val canvasPixels: Long, val encodedBytes: Int) {
    companion object {
        fun forThumbnail(width: Int, height: Int): GifPreviewBudget {
            val pixels = width.coerceAtLeast(0).toLong() * height.coerceAtLeast(0)
            val area = pixels.coerceAtMost(MAX_ANIMATION_PIXELS)
            return GifPreviewBudget(
                canvasPixels = (area * CANVAS_PIXELS_PER_THUMBNAIL_PIXEL).coerceAtMost(MAX_ANIMATION_PIXELS),
                encodedBytes = (area * ENCODED_BYTES_PER_THUMBNAIL_PIXEL)
                    .coerceAtMost(MAX_ANIMATION_BYTES.toLong()).toInt()
            )
        }
    }
}

/** Read only small GIFs for animation. Null means use the independent first-frame request. */
internal fun readGifPreviewPayload(
    input: InputStream, budget: GifPreviewBudget, isCancelled: () -> Boolean
): ByteBuffer? {
    if (budget.encodedBytes < GIF_HEADER_BYTES) return null
    val header = readHeader(input, isCancelled) ?: return null
    if (!isAnimationCanvasWithinBudget(header, budget.canvasPixels) || isCancelled()) return null

    val result = ByteArrayOutputStream(BUFFER_BYTES)
    result.write(header)
    val buffer = ByteArray(BUFFER_BYTES)
    while (!isCancelled()) {
        // At most one extra byte distinguishes exactly-at-limit from over-budget input.
        val remaining = budget.encodedBytes - result.size()
        val read = input.read(buffer, 0, minOf(buffer.size, remaining + 1))
        if (read == -1) return ByteBuffer.wrap(result.toByteArray())
        if (read == 0 || read > remaining) break
        result.write(buffer, 0, read)
    }
    return null
}

private fun readHeader(input: InputStream, isCancelled: () -> Boolean): ByteArray? {
    val header = ByteArray(GIF_HEADER_BYTES)
    var offset = 0
    while (offset < header.size) {
        if (isCancelled()) return null
        val read = input.read(header, offset, header.size - offset)
        if (read <= 0) return null
        offset += read
    }
    return header
}

private fun isAnimationCanvasWithinBudget(header: ByteArray, canvasPixels: Long): Boolean {
    val signature = header.decodeToString(endIndex = GIF_SIGNATURE_BYTES)
    if (signature != "GIF87a" && signature != "GIF89a") return false
    val dimensions = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).apply { position(GIF_SIGNATURE_BYTES) }
    val width = dimensions.short.toUShort().toLong()
    val height = dimensions.short.toUShort().toLong()
    return width > 0 && height > 0 && width * height <= canvasPixels
}
