// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class Rc5Test {
    /** Reads [signal] back into its 14 bits, first bit first, as a TV's receiver does. */
    private fun bits(signal: IrSignal): List<Int> {
        // The frame's first half bit is dark, so the pattern starts half a bit in.
        val levels = mutableListOf(false)
        signal.pattern.forEachIndexed { i, time ->
            assertEquals(0, time % 889, "every time is a whole number of half bits")
            repeat(time / 889) { levels += i % 2 == 0 }
        }
        if (levels.size % 2 == 1) levels += false
        return levels.chunked(2).map { (first, second) ->
            assertEquals(!first, second, "each bit is half dark and half lit")
            if (second) 1 else 0
        }
    }

    @Test fun powerOfAVestelTv() {
        val signal = IrProtocol.RC5.signal(address = 1, command = 0x0C)
        assertEquals(36_000, signal.carrierHz)
        // Start 1, field 1, toggle 0, address 00001, command 001100, worked out by hand in half bits.
        val halves = listOf(1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 1, 1, 2, 1, 1, 2, 1, 1)
        assertEquals(halves.map { it * 889 }, signal.pattern)
    }

    @Test fun everyAddressAndCommandReadsBack() {
        for (address in listOf(0, 1, 5, 31)) {
            for (command in listOf(0, 1, 12, 32, 63)) {
                val read = bits(IrProtocol.RC5.signal(address, command))
                assertEquals(listOf(1, 1, 0), read.take(3))
                assertEquals(address, read.subList(3, 8).fold(0) { n, bit -> n * 2 + bit })
                assertEquals(command, read.subList(8, 14).fold(0) { n, bit -> n * 2 + bit })
            }
        }
    }

    @Test fun toggleFlipsOnlyTheThirdBit() {
        val off = bits(IrProtocol.RC5.signal(1, 16, toggle = false))
        val on = bits(IrProtocol.RC5.signal(1, 16, toggle = true))
        assertEquals(listOf(2), off.indices.filter { off[it] != on[it] })
        assertEquals(1, on[2])
    }

    @Test fun commandsFrom64ClearTheFieldBit() {
        val read = bits(IrProtocol.RC5.signal(address = 0, command = 64 + 5))
        assertEquals(0, read[1])
        assertEquals(5, read.subList(8, 14).fold(0) { n, bit -> n * 2 + bit })
    }

    @Test fun outOfRangeIsRefused() {
        assertFailsWith<IllegalArgumentException> { IrProtocol.RC5.signal(32, 0) }
        assertFailsWith<IllegalArgumentException> { IrProtocol.RC5.signal(0, 128) }
        assertFailsWith<IllegalArgumentException> { IrProtocol.RC5.signal(-1, 0) }
    }
}
