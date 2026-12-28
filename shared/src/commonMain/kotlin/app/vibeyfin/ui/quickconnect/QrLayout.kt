package app.vibeyfin.ui.quickconnect

import kotlin.math.abs

internal class QrLayout(private val version: QrVersion) {
    private val size: Int = version.size
    private val modules: BooleanArray = BooleanArray(size * size)
    private val reserved: BooleanArray = BooleanArray(size * size)

    fun draw(codewords: IntArray): QrMatrix {
        var bestMask: Int = 0
        var bestPenalty: Int = Int.MAX_VALUE

        drawFunctionPatterns()
        placeCodewords(codewords)

        for (mask in 0 until MASK_COUNT) {
            applyMask(mask)
            drawFormatBits(mask)
            val penalty: Int = QrPenalty(size, modules).total()
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
            }
            applyMask(mask)
        }

        applyMask(bestMask)
        drawFormatBits(bestMask)
        return QrMatrix(size, modules.copyOf())
    }

    private fun drawFunctionPatterns() {
        for (index in 0 until size) {
            setFunction(6, index, index % 2 == 0)
            setFunction(index, 6, index % 2 == 0)
        }
        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)
        drawAlignmentPatterns()
        drawFormatBits(0)
        drawVersionBits()
    }

    private fun drawFinder(centerX: Int, centerY: Int) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val distance: Int = maxOf(abs(dx), abs(dy))
                val x: Int = centerX + dx
                val y: Int = centerY + dy
                if (x in 0 until size && y in 0 until size) setFunction(x, y, distance != 2 && distance != 4)
            }
        }
    }

    private fun drawAlignmentPatterns() {
        val centers: List<Int> = version.alignmentCenters
        val last: Int = centers.size - 1

        for (row in centers.indices) {
            for (column in centers.indices) {
                val onFinder: Boolean = (row == 0 && column == 0) || (row == 0 && column == last) || (row == last && column == 0)
                if (!onFinder) drawAlignment(centers[column], centers[row])
            }
        }
    }

    private fun drawAlignment(centerX: Int, centerY: Int) {
        for (dy in -2..2) {
            for (dx in -2..2) setFunction(centerX + dx, centerY + dy, maxOf(abs(dx), abs(dy)) != 1)
        }
    }

    private fun drawFormatBits(mask: Int) {
        val bits: Int = formatBits(mask)

        for (index in 0..5) setFunction(8, index, bit(bits, index))
        setFunction(8, 7, bit(bits, 6))
        setFunction(8, 8, bit(bits, 7))
        setFunction(7, 8, bit(bits, 8))
        for (index in 9..14) setFunction(14 - index, 8, bit(bits, index))

        for (index in 0..7) setFunction(size - 1 - index, 8, bit(bits, index))
        for (index in 8..14) setFunction(8, size - 15 + index, bit(bits, index))
        setFunction(8, size - 8, true)
    }

    private fun formatBits(mask: Int): Int {
        var remainder: Int = mask

        repeat(10) { remainder = (remainder shl 1) xor ((remainder ushr 9) * FORMAT_POLYNOMIAL) }
        return ((mask shl 10) or remainder) xor FORMAT_XOR
    }

    private fun drawVersionBits() {
        if (version.number < VERSION_INFO_FROM) return
        var remainder: Int = version.number

        repeat(12) { remainder = (remainder shl 1) xor ((remainder ushr 11) * VERSION_POLYNOMIAL) }
        val bits: Int = (version.number shl 12) or remainder

        for (index in 0..17) {
            val near: Int = size - 11 + index % 3
            val far: Int = index / 3
            setFunction(near, far, bit(bits, index))
            setFunction(far, near, bit(bits, index))
        }
    }

    private fun placeCodewords(codewords: IntArray) {
        val totalBits: Int = codewords.size * 8
        var bitIndex: Int = 0
        var right: Int = size - 1

        while (right >= 1) {
            if (right == 6) right = 5
            val upward: Boolean = ((right + 1) and 2) == 0

            for (step in 0 until size) {
                val y: Int = if (upward) size - 1 - step else step
                for (offset in 0..1) {
                    val x: Int = right - offset
                    if (!reserved[y * size + x] && bitIndex < totalBits) {
                        modules[y * size + x] = bit(codewords[bitIndex ushr 3], 7 - (bitIndex and 7))
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(mask: Int) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!reserved[y * size + x] && maskApplies(mask, x, y)) modules[y * size + x] = !modules[y * size + x]
            }
        }
    }

    private fun maskApplies(mask: Int, x: Int, y: Int): Boolean = when (mask) {
        0 -> (x + y) % 2 == 0
        1 -> y % 2 == 0
        2 -> x % 3 == 0
        3 -> (x + y) % 3 == 0
        4 -> (x / 3 + y / 2) % 2 == 0
        5 -> x * y % 2 + x * y % 3 == 0
        6 -> (x * y % 2 + x * y % 3) % 2 == 0
        else -> ((x + y) % 2 + x * y % 3) % 2 == 0
    }

    private fun setFunction(x: Int, y: Int, dark: Boolean) {
        modules[y * size + x] = dark
        reserved[y * size + x] = true
    }

    private fun bit(value: Int, index: Int): Boolean = ((value ushr index) and 1) == 1

    private companion object {
        const val MASK_COUNT: Int = 8
        const val FORMAT_POLYNOMIAL: Int = 0x537
        const val FORMAT_XOR: Int = 0x5412
        const val VERSION_POLYNOMIAL: Int = 0x1F25
        const val VERSION_INFO_FROM: Int = 7
    }
}
