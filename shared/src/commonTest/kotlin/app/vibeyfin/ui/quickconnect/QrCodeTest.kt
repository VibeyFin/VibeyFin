package app.vibeyfin.ui.quickconnect

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QrCodeTest {
    private fun QrMatrix.rows(): String = (0 until size).joinToString("\n") { y ->
        (0 until size).joinToString("") { x -> if (isDark(x, y)) "#" else "." }
    }

    @Test
    fun aShortTextIsVersionOne() {
        assertEquals(21, QrCode.encode("HELLO").size)
    }

    @Test
    fun theSizeGrowsWithTheText() {
        assertEquals(33, QrCode.encode("x".repeat(60)).size)
        assertEquals(41, QrCode.encode("x".repeat(100)).size)
    }

    @Test
    fun aFinderPatternSitsInThreeCorners() {
        val code = QrCode.encode("HELLO")
        val far: Int = code.size - 7

        for ((originX, originY) in listOf(0 to 0, far to 0, 0 to far)) {
            for (offset in 0 until 7) {
                assertTrue(code.isDark(originX + offset, originY), "top edge")
                assertTrue(code.isDark(originX + offset, originY + 6), "bottom edge")
                assertTrue(code.isDark(originX, originY + offset), "left edge")
                assertTrue(code.isDark(originX + 6, originY + offset), "right edge")
            }
            assertFalse(code.isDark(originX + 1, originY + 1))
            assertTrue(code.isDark(originX + 3, originY + 3))
        }
    }

    @Test
    fun theTimingPatternAlternatesBetweenTheFinders() {
        val code = QrCode.encode("HELLO")

        for (index in 8 until code.size - 8) {
            assertEquals(index % 2 == 0, code.isDark(index, 6), "row at $index")
            assertEquals(index % 2 == 0, code.isDark(6, index), "column at $index")
        }
    }

    @Test
    fun theFixedDarkModuleIsSet() {
        val code = QrCode.encode("HELLO")

        assertTrue(code.isDark(8, code.size - 8))
    }

    @Test
    fun theSameTextGivesTheSameCode() {
        assertEquals(QrCode.encode("vibeyfin").rows(), QrCode.encode("vibeyfin").rows())
    }

    @Test
    fun aDifferentTextGivesADifferentCode() {
        assertTrue(QrCode.encode("240772").rows() != QrCode.encode("240773").rows())
    }

    @Test
    fun aTextThatDoesNotFitIsRefused() {
        assertFailsWith<IllegalArgumentException> { QrCode.encode("x".repeat(300)) }
    }

    @Test
    fun aLinkFitsInAReadableCode() {
        val link: String = QuickConnectLink("8f1c2a9be4d34c7a9d0f6b5a1c2e3d4f", "240772").toUrl()

        assertTrue(QrCode.encode(link).size <= 41)
    }

    @Test
    fun helloMatchesTheVerifiedCode() {
        val expected: String = listOf(
            "#######.##.#..#######",
            "#.....#..##.#.#.....#",
            "#.###.#..####.#.###.#",
            "#.###.#.#..#..#.###.#",
            "#.###.#.#...#.#.###.#",
            "#.....#.#.##..#.....#",
            "#######.#.#.#.#######",
            "........#####........",
            "#...#.######.#####..#",
            "...###..#.###..#.####",
            "#.##..#.#.##..###..#.",
            "###..#...#...##.#....",
            "..#.###..#..###...##.",
            "........###.###..#.##",
            "#######.##..##...#.#.",
            "#.....#....##..#...#.",
            "#.###.#.#..#..###.#.#",
            "#.###.#....##....#.##",
            "#.###.#..###..####...",
            "#.....#..#...##......",
            "#######.#...#####.#.#",
        ).joinToString("\n")

        assertEquals(expected, QrCode.encode("HELLO").rows())
    }
}
