package com.pevuPDF.data

import kotlin.math.sqrt

/** Bound both total pixels and texture dimensions, including very narrow/tall PDF pages. */
fun boundedRenderSize(requestedWidth: Int, aspect: Float): Pair<Int, Int> {
    require(requestedWidth > 0 && aspect.isFinite() && aspect > 0)
    val width = minOf(requestedWidth.toDouble(), 8192.0, 8192.0 / aspect,
        sqrt(6_000_000.0 / aspect)).coerceAtLeast(1.0)
    return width.toInt().coerceAtLeast(1) to (width * aspect).toInt().coerceIn(1, 8192)
}
