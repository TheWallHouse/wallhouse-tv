// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NecTest {
    /** Reads [signal]'s four bytes back, in the order sent, from the length of each pause. */
    private fun bytes(signal: IrSignal): List<Int> {
        assertEquals(listOf(9000, 4500), signal.pattern.take(2))
        val bits = signal.pattern.drop(2).chunked(2).filter { it.size == 2 }.map { (on, off) ->
            assertEquals(560, on)
            when (off) {
                560 -> 0
                1690 -> 1
                else -> error("not a bit's pause: $off")
            }
        }
        assertEquals(32, bits.size)
        return bits.chunked(8).map { byte -> byte.foldIndexed(0) { i, n, bit -> n or (bit shl i) } }
    }

    @Test fun powerOfAnLgTv() {
        val signal = IrProtocol.NEC.signal(address = 0x04, command = 0x08)
        assertEquals(38_000, signal.carrierHz)
        // The leader, 32 bits of a light and a pause each, and the closing light.
        assertEquals(2 + 64 + 1, signal.pattern.size)
        assertEquals(560, signal.pattern.last())
        assertEquals(listOf(0x04, 0xFB, 0x08, 0xF7), bytes(signal))
    }

    @Test fun aByteGoesLowestBitFirst() {
        val afterLeader = IrProtocol.NEC.signal(address = 0x01, command = 0).pattern.drop(2)
        assertEquals(listOf(560, 1690, 560, 560), afterLeader.take(4))
    }

    @Test fun extendedSendsBothBytesAsTheyAre() {
        val signal = IrProtocol.NEC_EXT.signal(address = 0xBF00, command = 0xF20D)
        assertEquals(listOf(0x00, 0xBF, 0x0D, 0xF2), bytes(signal))
    }

    @Test fun outOfRangeIsRefused() {
        assertFailsWith<IllegalArgumentException> { IrProtocol.NEC.signal(0x100, 0) }
        assertFailsWith<IllegalArgumentException> { IrProtocol.NEC.signal(0, 0x100) }
        assertFailsWith<IllegalArgumentException> { IrProtocol.NEC_EXT.signal(0x10000, 0) }
    }
}
