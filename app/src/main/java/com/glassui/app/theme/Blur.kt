package com.glassui.app.theme

/** Average brightness of ARGB [pixels], 0 to 1. */
fun averageLuma(pixels: IntArray): Float {
    if (pixels.isEmpty()) return 0f
    return (pixels.sumOf { luma(it.toLong()).toDouble() } / pixels.size).toFloat()
}

/** Three box passes in each direction, which is close to a Gaussian blur. */
fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
    if (radius <= 0 || pixels.isEmpty()) return pixels.copyOf()
    var from = pixels.copyOf()
    var to = IntArray(pixels.size)
    repeat(3) {
        blurLines(from, to, lines = height, length = width, lineStep = width, step = 1, radius)
        blurLines(to, from, lines = width, length = height, lineStep = 1, step = width, radius)
    }
    return from
}

private fun blurLines(
    from: IntArray, to: IntArray, lines: Int, length: Int, lineStep: Int, step: Int, radius: Int,
) {
    val window = 2 * radius + 1
    for (line in 0 until lines) {
        val start = line * lineStep
        fun at(i: Int) = from[start + i.coerceIn(0, length - 1) * step]
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val c = at(i)
            r += c shr 16 and 0xFF
            g += c shr 8 and 0xFF
            b += c and 0xFF
        }
        for (i in 0 until length) {
            to[start + i * step] =
                (0xFF shl 24) or (r / window shl 16) or (g / window shl 8) or (b / window)
            val next = at(i + radius + 1)
            val old = at(i - radius)
            r += (next shr 16 and 0xFF) - (old shr 16 and 0xFF)
            g += (next shr 8 and 0xFF) - (old shr 8 and 0xFF)
            b += (next and 0xFF) - (old and 0xFF)
        }
    }
}
