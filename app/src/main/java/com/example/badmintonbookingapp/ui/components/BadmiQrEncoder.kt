package com.example.badmintonbookingapp.ui.components

import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Pure Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, Versions 1..8, EC Level M/L)
 * plus EMVCo VietQR payload builder with CRC-16/CCITT-FALSE checksum.
 */
object BadmiQrEncoder {

    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCodewords: Int,
        val group2Blocks: Int,
        val group2DataCodewords: Int,
        val alignmentCenters: IntArray,
        val remainderBits: Int,
    ) {
        val totalDataCodewords: Int
            get() = group1Blocks * group1DataCodewords + group2Blocks * group2DataCodewords
    }

    // EC Level M specs for Versions 1..8 (ISO/IEC 18004 Table 9)
    private val specsM = listOf(
        VersionSpec(1, 26, 10, 1, 16, 0, 0, intArrayOf(), 0),
        VersionSpec(2, 44, 16, 1, 28, 0, 0, intArrayOf(6, 18), 7),
        VersionSpec(3, 70, 26, 1, 44, 0, 0, intArrayOf(6, 22), 7),
        VersionSpec(4, 100, 18, 2, 32, 0, 0, intArrayOf(6, 26), 7),
        VersionSpec(5, 134, 24, 2, 43, 0, 0, intArrayOf(6, 30), 7),
        VersionSpec(6, 172, 16, 4, 27, 0, 0, intArrayOf(6, 34), 7),
        VersionSpec(7, 196, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38), 0),
        VersionSpec(8, 242, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42), 0),
    )

    // GF(256) log/exp tables with primitive polynomial 0x11D (285)
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(ecCount: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until ecCount) {
            val next = IntArray(poly.size + 1)
            val factor = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeEc(data: IntArray, ecCount: Int): IntArray {
        val gen = rsGeneratorPoly(ecCount)
        val buffer = IntArray(data.size + ecCount)
        System.arraycopy(data, 0, buffer, 0, data.size)
        for (i in data.indices) {
            val coef = buffer[i]
            if (coef != 0) {
                for (j in gen.indices) {
                    buffer[i + j] = buffer[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return buffer.copyOfRange(data.size, buffer.size)
    }

    fun encode(text: String): Array<BooleanArray> {
        val rawBytes = text.toByteArray(StandardCharsets.UTF_8)
        // Byte mode header = 4-bit mode (0100) + 8-bit length (for V1..V9) = 12 bits
        val spec = specsM.firstOrNull { (rawBytes.size + 2) <= it.totalDataCodewords }
            ?: specsM.last()

        val maxDataBytes = (spec.totalDataCodewords - 2).coerceAtLeast(1)
        val payloadBytes = if (rawBytes.size > maxDataBytes) rawBytes.copyOf(maxDataBytes) else rawBytes

        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Mode 0100 (Byte), 8-bit character count (Versions 1..9)
        appendBits(0b0100, 4)
        appendBits(payloadBytes.size, 8)
        payloadBytes.forEach { b -> appendBits(b.toInt() and 0xFF, 8) }

        val targetBits = spec.totalDataCodewords * 8
        val terminator = (targetBits - bits.size).coerceAtMost(4)
        appendBits(0, terminator)
        while (bits.size % 8 != 0) bits.add(0)

        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < targetBits) {
            appendBits(padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataCodewords = IntArray(spec.totalDataCodewords) { idx ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[idx * 8 + b]
            }
            v
        }

        // Split into RS blocks and interleave
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()
        var offset = 0
        repeat(spec.group1Blocks) {
            val blk = dataCodewords.copyOfRange(offset, offset + spec.group1DataCodewords)
            dataBlocks.add(blk)
            ecBlocks.add(rsComputeEc(blk, spec.ecCodewordsPerBlock))
            offset += spec.group1DataCodewords
        }
        repeat(spec.group2Blocks) {
            val blk = dataCodewords.copyOfRange(offset, offset + spec.group2DataCodewords)
            dataBlocks.add(blk)
            ecBlocks.add(rsComputeEc(blk, spec.ecCodewordsPerBlock))
            offset += spec.group2DataCodewords
        }

        val finalBits = ArrayList<Int>(spec.totalCodewords * 8 + spec.remainderBits)
        val maxDataLen = maxOf(spec.group1DataCodewords, spec.group2DataCodewords)
        for (i in 0 until maxDataLen) {
            for (blk in dataBlocks) {
                if (i < blk.size) {
                    val v = blk[i]
                    for (b in 7 downTo 0) finalBits.add((v ushr b) and 1)
                }
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (ec in ecBlocks) {
                val v = ec[i]
                for (b in 7 downTo 0) finalBits.add((v ushr b) and 1)
            }
        }
        repeat(spec.remainderBits) { finalBits.add(0) }

        val size = 17 + 4 * spec.version
        var bestMatrix: Array<BooleanArray>? = null
        var bestPenalty = Int.MAX_VALUE

        for (mask in 0 until 8) {
            val candidate = buildMatrixWithMask(spec, size, finalBits, mask)
            val penalty = evaluatePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMatrix = candidate
            }
        }
        return bestMatrix ?: buildMatrixWithMask(spec, size, finalBits, 0)
    }

    private fun buildMatrixWithMask(
        spec: VersionSpec,
        size: Int,
        bits: List<Int>,
        mask: Int
    ): Array<BooleanArray> {
        val m = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        fun setFn(r: Int, c: Int, value: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                m[r][c] = value
                isFunction[r][c] = true
            }
        }

        fun placeFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr !in 0 until size || cc !in 0 until size) continue
                    val dark = r in 0..6 && c in 0..6 && (
                        r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                    )
                    setFn(rr, cc, dark)
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, size - 7)
        placeFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            setFn(6, i, i % 2 == 0)
            setFn(i, 6, i % 2 == 0)
        }

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (rCenter in centers) {
            for (cCenter in centers) {
                val overlapsFinder =
                    (rCenter <= 8 && cCenter <= 8) ||
                        (rCenter <= 8 && cCenter >= size - 9) ||
                        (rCenter >= size - 9 && cCenter <= 8)
                if (overlapsFinder) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = dr == -2 || dr == 2 || dc == -2 || dc == 2 || (dr == 0 && dc == 0)
                        setFn(rCenter + dr, cCenter + dc, dark)
                    }
                }
            }
        }

        // Reserve format info modules + dark module
        for (i in 0..8) {
            if (i != 6) {
                setFn(8, i, false)
                setFn(i, 8, false)
            }
        }
        for (i in 0 until 8) {
            setFn(8, size - 1 - i, false)
            setFn(size - 1 - i, 8, false)
        }
        setFn(4 * spec.version + 9, 8, true) // Dark module

        // Reserve & write Version info for Version >= 7
        if (spec.version >= 7) {
            val verBits = computeVersionBits(spec.version)
            for (i in 0 until 18) {
                val bit = ((verBits ushr i) and 1) == 1
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFn(a, b, bit)
                setFn(b, a, bit)
            }
        }

        // Zigzag data placement with mask
        var bitIdx = 0
        var upward = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col-- // Skip vertical timing column
            for (step in 0 until size) {
                val row = if (upward) (size - 1 - step) else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunction[row][c]) {
                        val rawBit = if (bitIdx < bits.size) bits[bitIdx++] == 1 else false
                        val maskFlip = when (mask) {
                            0 -> (row + c) % 2 == 0
                            1 -> row % 2 == 0
                            2 -> c % 3 == 0
                            3 -> (row + c) % 3 == 0
                            4 -> ((row / 2) + (c / 3)) % 2 == 0
                            5 -> ((row * c) % 2 + (row * c) % 3) == 0
                            6 -> (((row * c) % 2 + (row * c) % 3) % 2) == 0
                            else -> (((row + c) % 2 + (row * c) % 3) % 2) == 0
                        }
                        m[row][c] = rawBit xor maskFlip
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Format info bits (EC Level M = 00)
        val fmt = computeFormatBits(ecLevelBits = 0b00, mask = mask)
        for (i in 0..5) setFn(8, i, ((fmt ushr (14 - i)) and 1) == 1)
        setFn(8, 7, ((fmt ushr 8) and 1) == 1)
        setFn(8, 8, ((fmt ushr 7) and 1) == 1)
        setFn(7, 8, ((fmt ushr 6) and 1) == 1)
        for (i in 0..5) setFn(5 - i, 8, ((fmt ushr (5 - i)) and 1) == 1)

        for (i in 0..6) setFn(size - 1 - i, 8, ((fmt ushr (14 - i)) and 1) == 1)
        for (i in 0..7) setFn(8, size - 8 + i, ((fmt ushr (7 - i)) and 1) == 1)

        return m
    }

    private fun computeFormatBits(ecLevelBits: Int, mask: Int): Int {
        val data = (ecLevelBits shl 3) or mask
        var rem = data shl 10
        val poly = 0x537
        for (i in 14 downTo 10) {
            if ((rem ushr i) and 1 != 0) {
                rem = rem xor (poly shl (i - 10))
            }
        }
        return ((data shl 10) or rem) xor 0x5412
    }

    private fun computeVersionBits(version: Int): Int {
        var rem = version shl 12
        val poly = 0x1F25
        for (i in 17 downTo 12) {
            if ((rem ushr i) and 1 != 0) {
                rem = rem xor (poly shl (i - 12))
            }
        }
        return (version shl 12) or rem
    }

    private fun evaluatePenalty(m: Array<BooleanArray>): Int {
        val n = m.size
        var penalty = 0

        // Rule 1: 5+ consecutive same-color modules in rows & cols
        for (r in 0 until n) {
            var runLen = 1
            for (c in 1 until n) {
                if (m[r][c] == m[r][c - 1]) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (c in 0 until n) {
            var runLen = 1
            for (r in 1 until n) {
                if (m[r][c] == m[r - 1][c]) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks
        for (r in 0 until n - 1) {
            for (c in 0 until n - 1) {
                val color = m[r][c]
                if (m[r][c + 1] == color && m[r + 1][c] == color && m[r + 1][c + 1] == color) {
                    penalty += 3
                }
            }
        }

        // Rule 4: dark ratio balance
        var darkCount = 0
        for (r in 0 until n) for (c in 0 until n) if (m[r][c]) darkCount++
        val total = n * n
        val percent = (darkCount * 100) / total
        val prev5 = (percent / 5) * 5
        val next5 = prev5 + 5
        val dev = minOf(kotlin.math.abs(prev5 - 50), kotlin.math.abs(next5 - 50)) / 5
        penalty += dev * 10

        return penalty
    }

    /**
     * Builds an EMVCo / Napas VietQR string with valid CRC-16/CCITT-FALSE checksum.
     */
    fun buildVietQrPayload(
        bankBin: String = "970422", // MBBank
        accountNumber: String = "1908190228",
        amount: Int,
        description: String,
    ): String {
        fun tlv(id: String, value: String): String {
            val lenStr = String.format(Locale.US, "%02d", value.length)
            return "$id$lenStr$value"
        }

        val bankInfo = tlv("00", bankBin) + tlv("01", accountNumber)
        val merchantAccount = tlv("00", "A000000727") + tlv("01", bankInfo) + tlv("02", "QRIBFTTA")
        val cleanDesc = description
            .replace(Regex("[^A-Za-z0-9 ]"), "")
            .trim()
            .take(25)
            .ifBlank { "BADMISPOT" }
        val extraData = tlv("08", cleanDesc)

        val bodyWithoutCrc = StringBuilder()
            .append(tlv("00", "01"))
            .append(tlv("01", "12"))
            .append(tlv("38", merchantAccount))
            .append(tlv("53", "704"))
            .append(tlv("54", amount.coerceAtLeast(0).toString()))
            .append(tlv("58", "VN"))
            .append(tlv("62", extraData))
            .append("6304")
            .toString()

        val crc = crc16Ccitt(bodyWithoutCrc.toByteArray(StandardCharsets.US_ASCII))
        return bodyWithoutCrc + String.format(Locale.US, "%04X", crc)
    }

    private fun crc16Ccitt(bytes: ByteArray): Int {
        var crc = 0xFFFF
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc
    }
}
