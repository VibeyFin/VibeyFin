package app.vibeyfin.ui.quickconnect

/** A square grid of QR modules; the quiet zone around it is up to whoever draws it. */
class QrMatrix(val size: Int, private val modules: BooleanArray) {
    fun isDark(x: Int, y: Int): Boolean = modules[y * size + x]
}

/** Byte mode, error correction level M, versions 1 to 10: enough for a Quick Connect link. */
object QrCode {
    fun encode(text: String): QrMatrix {
        val payload: ByteArray = text.encodeToByteArray()
        val version: QrVersion = requireNotNull(QrVersion.smallestFor(payload.size)) {
            "A text of ${payload.size} bytes does not fit in a QR code"
        }
        val codewords: IntArray = QrCodewords.build(payload, version)

        return QrLayout(version).draw(codewords)
    }
}

internal class QrVersion(
    val number: Int,
    val eccPerBlock: Int,
    val blockDataSizes: List<Int>,
    val alignmentCenters: List<Int>,
) {
    val size: Int = 17 + 4 * number
    val dataCodewords: Int = blockDataSizes.sum()
    val countBits: Int = if (number < COUNT_BITS_SWITCH) 8 else 16
    val capacityBytes: Int = (dataCodewords * 8 - MODE_BITS - countBits) / 8

    companion object {
        private const val COUNT_BITS_SWITCH: Int = 10
        const val MODE_BITS: Int = 4

        private val all: List<QrVersion> = listOf(
            QrVersion(1, 10, listOf(16), emptyList()),
            QrVersion(2, 16, listOf(28), listOf(6, 18)),
            QrVersion(3, 26, listOf(44), listOf(6, 22)),
            QrVersion(4, 18, listOf(32, 32), listOf(6, 26)),
            QrVersion(5, 24, listOf(43, 43), listOf(6, 30)),
            QrVersion(6, 16, listOf(27, 27, 27, 27), listOf(6, 34)),
            QrVersion(7, 18, listOf(31, 31, 31, 31), listOf(6, 22, 38)),
            QrVersion(8, 22, listOf(38, 38, 39, 39), listOf(6, 24, 42)),
            QrVersion(9, 22, listOf(36, 36, 36, 37, 37), listOf(6, 26, 46)),
            QrVersion(10, 26, listOf(43, 43, 43, 43, 44), listOf(6, 28, 50)),
        )

        fun smallestFor(byteCount: Int): QrVersion? = all.firstOrNull { it.capacityBytes >= byteCount }
    }
}

internal object QrCodewords {
    private const val FIRST_PAD: Int = 0xEC
    private const val SECOND_PAD: Int = 0x11
    private const val BYTE_MODE: Int = 0b0100
    private const val MAX_TERMINATOR_BITS: Int = 4

    fun build(payload: ByteArray, version: QrVersion): IntArray {
        val data: IntArray = toBytes(dataBits(payload, version))
        val blocks: List<IntArray> = splitIntoBlocks(data, version)
        val divisor: IntArray = ReedSolomon.divisor(version.eccPerBlock)
        val checks: List<IntArray> = blocks.map { ReedSolomon.remainder(it, divisor) }

        return interleave(blocks, checks)
    }

    private fun dataBits(payload: ByteArray, version: QrVersion): List<Boolean> {
        val capacityBits: Int = version.dataCodewords * 8
        val bits: MutableList<Boolean> = ArrayList(capacityBits)
        var pad: Int = FIRST_PAD

        bits.appendBits(BYTE_MODE, QrVersion.MODE_BITS)
        bits.appendBits(payload.size, version.countBits)
        payload.forEach { bits.appendBits(it.toInt() and 0xFF, 8) }
        bits.appendBits(0, minOf(MAX_TERMINATOR_BITS, capacityBits - bits.size))
        bits.appendBits(0, (8 - bits.size % 8) % 8)

        while (bits.size < capacityBits) {
            bits.appendBits(pad, 8)
            pad = pad xor (FIRST_PAD xor SECOND_PAD)
        }
        return bits
    }

    private fun MutableList<Boolean>.appendBits(value: Int, count: Int) {
        for (index in count - 1 downTo 0) add(((value ushr index) and 1) == 1)
    }

    private fun toBytes(bits: List<Boolean>): IntArray = IntArray(bits.size / 8) { index ->
        (0 until 8).fold(0) { byte, offset -> byte * 2 + if (bits[index * 8 + offset]) 1 else 0 }
    }

    private fun splitIntoBlocks(data: IntArray, version: QrVersion): List<IntArray> {
        var start: Int = 0

        return version.blockDataSizes.map { size ->
            data.copyOfRange(start, start + size).also { start += size }
        }
    }

    private fun interleave(blocks: List<IntArray>, checks: List<IntArray>): IntArray {
        val result: MutableList<Int> = ArrayList()

        for (index in 0 until blocks.maxOf { it.size }) {
            blocks.filter { index < it.size }.forEach { result.add(it[index]) }
        }
        for (index in 0 until checks.first().size) {
            checks.forEach { result.add(it[index]) }
        }
        return result.toIntArray()
    }
}

internal object ReedSolomon {
    private const val FIELD_POLYNOMIAL: Int = 0x11D

    fun divisor(degree: Int): IntArray {
        val coefficients: IntArray = IntArray(degree).also { it[degree - 1] = 1 }
        var root: Int = 1

        repeat(degree) {
            for (index in coefficients.indices) {
                coefficients[index] = multiply(coefficients[index], root)
                if (index + 1 < coefficients.size) coefficients[index] = coefficients[index] xor coefficients[index + 1]
            }
            root = multiply(root, 2)
        }
        return coefficients
    }

    fun remainder(data: IntArray, divisor: IntArray): IntArray {
        val result: IntArray = IntArray(divisor.size)

        for (byte in data) {
            val factor: Int = byte xor result[0]

            for (index in 0 until result.size - 1) result[index] = result[index + 1]
            result[result.size - 1] = 0
            for (index in result.indices) result[index] = result[index] xor multiply(divisor[index], factor)
        }
        return result
    }

    private fun multiply(left: Int, right: Int): Int {
        var product: Int = 0

        for (bit in 7 downTo 0) {
            product = (product shl 1) xor ((product ushr 7) * FIELD_POLYNOMIAL)
            product = product xor (((right ushr bit) and 1) * left)
        }
        return product
    }
}
