package app.vibeyfin.ui.quickconnect

import kotlin.math.abs

/** The four mask penalty rules from the QR specification; the mask with the lowest total wins. */
internal class QrPenalty(private val size: Int, private val modules: BooleanArray) {
    fun total(): Int = runPenalty() + blockPenalty() + finderLikePenalty() + balancePenalty()

    private fun runPenalty(): Int {
        var total: Int = 0

        for (line in 0 until size) {
            total += runPenalty { index -> dark(index, line) }
            total += runPenalty { index -> dark(line, index) }
        }
        return total
    }

    private fun runPenalty(at: (Int) -> Boolean): Int {
        var total: Int = 0
        var runLength: Int = 1

        for (index in 1 until size) {
            if (at(index) == at(index - 1)) {
                runLength++
                total += when {
                    runLength == RUN_MINIMUM -> RUN_BASE
                    runLength > RUN_MINIMUM -> 1
                    else -> 0
                }
            } else {
                runLength = 1
            }
        }
        return total
    }

    private fun blockPenalty(): Int {
        var total: Int = 0

        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val color: Boolean = dark(x, y)
                if (color == dark(x + 1, y) && color == dark(x, y + 1) && color == dark(x + 1, y + 1)) total += BLOCK_COST
            }
        }
        return total
    }

    private fun finderLikePenalty(): Int {
        var total: Int = 0

        for (line in 0 until size) {
            for (start in 0..size - FINDER_WINDOW) {
                if (matchesFinderLike(start) { index -> dark(index, line) }) total += FINDER_COST
                if (matchesFinderLike(start) { index -> dark(line, index) }) total += FINDER_COST
            }
        }
        return total
    }

    private fun matchesFinderLike(start: Int, at: (Int) -> Boolean): Boolean {
        val window: List<Boolean> = (0 until FINDER_WINDOW).map { at(start + it) }

        return window == FINDER_BEFORE || window == FINDER_AFTER
    }

    private fun balancePenalty(): Int {
        val total: Int = size * size
        val darkCount: Int = modules.count { it }
        val steps: Int = (abs(darkCount * 20 - total * 10) + total - 1) / total - 1

        return maxOf(0, steps) * BALANCE_COST
    }

    private fun dark(x: Int, y: Int): Boolean = modules[y * size + x]

    private companion object {
        const val RUN_MINIMUM: Int = 5
        const val RUN_BASE: Int = 3
        const val BLOCK_COST: Int = 3
        const val FINDER_COST: Int = 40
        const val FINDER_WINDOW: Int = 11
        const val BALANCE_COST: Int = 10

        val FINDER_BEFORE: List<Boolean> = listOf(true, false, true, true, true, false, true, false, false, false, false)
        val FINDER_AFTER: List<Boolean> = FINDER_BEFORE.reversed()
    }
}
