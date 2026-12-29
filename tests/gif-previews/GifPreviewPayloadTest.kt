package org.fossifymigration.baizhu.gallery.helpers

import java.io.ByteArrayInputStream
import java.io.FilterInputStream
import java.nio.ByteBuffer

private fun fixture(width: Int, height: Int, length: Int, version: String = "GIF89a") = ByteArray(length).also { bytes ->
    version.encodeToByteArray().copyInto(bytes)
    bytes[6] = width.toByte()
    bytes[7] = (width ushr 8).toByte()
    bytes[8] = height.toByte()
    bytes[9] = (height ushr 8).toByte()
}

private fun ByteBuffer.bytes() = ByteArray(remaining()).also { get(it) }

private fun readPayload(input: CountingSource, isCancelled: () -> Boolean = { false }) =
    readGifPreviewPayload(input, GifPreviewBudget.forThumbnail(512, 512), isCancelled)

private class CountingSource(bytes: ByteArray, private val chunkSize: Int = Int.MAX_VALUE) :
    FilterInputStream(ByteArrayInputStream(bytes)) {
    var count = 0
        private set

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val n = super.read(buffer, offset, minOf(length, chunkSize))
        if (n > 0) count += n
        return n
    }
}

fun main() {
    val limit = 768 * 1024
    val small = fixture(800, 640, 600)
    check(readPayload(CountingSource(small, 3))!!.bytes().contentEquals(small))
    check(readPayload(CountingSource(fixture(1024, 1024, 600, "GIF87a"))) != null)
    for ((width, height) in listOf(1025 to 1024, 4096 to 4096, 65535 to 65535, 0 to 300)) {
        val source = CountingSource(fixture(width, height, 900))
        check(readPayload(source) == null)
        check(source.count == 10)
    }
    val wrong = CountingSource(fixture(32, 32, 100, "BAD89a"))
    check(readPayload(wrong) == null && wrong.count == 10)
    check(readPayload(CountingSource(small.copyOf(8))) == null)
    check(readPayload(CountingSource(fixture(32, 32, limit)))!!.remaining() == limit)
    val tooLong = CountingSource(fixture(32, 32, limit + 12_000))
    check(readPayload(tooLong) == null && tooLong.count == limit + 1)
    val cancelled = CountingSource(small, 20)
    check(readPayload(cancelled) { cancelled.count >= 30 } == null && cancelled.count == 30)
    check(readPayload(CountingSource(small)) { true } == null)
    val dense = GifPreviewBudget.forThumbnail(54, 54)
    check(dense.canvasPixels == 16L * 54 * 54 && dense.encodedBytes == 8 * 54 * 54)
    val heavy = CountingSource(small)
    check(readGifPreviewPayload(heavy, dense) { false } == null && heavy.count == 10)
    check(readGifPreviewPayload(CountingSource(fixture(100, 100, 512)), dense) { false } != null)
    val unsized = CountingSource(small)
    check(readGifPreviewPayload(unsized, GifPreviewBudget.forThumbnail(-1, -1)) { false } == null)
    check(unsized.count == 0)
    println("GIF preview payload: dense-grid budget, canvas, bytes, cancellation, short reads and headers passed")
}
