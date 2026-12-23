// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

private const val NEC_CARRIER = 38_000
private const val NEC_LEADER_ON = 9000
private const val NEC_LEADER_OFF = 4500
private const val NEC_ON = 560
private const val NEC_ZERO_OFF = 560
private const val NEC_ONE_OFF = 1690

/** Classic NEC: the address, its complement, the command and its complement, a byte each. */
internal fun nec(address: Int, command: Int): IrSignal {
    require(address in 0..0xFF) { "NEC addresses are one byte: $address" }
    require(command in 0..0xFF) { "NEC commands are one byte: $command" }
    return necFrame(listOf(address, address.inv() and 0xFF, command, command.inv() and 0xFF))
}

/** Extended NEC: two bytes of address and two of command, low byte first, with no complements added. */
internal fun necExt(address: Int, command: Int): IrSignal {
    require(address in 0..0xFFFF) { "Extended NEC addresses are two bytes: $address" }
    require(command in 0..0xFFFF) { "Extended NEC commands are two bytes: $command" }
    return necFrame(listOf(address and 0xFF, address shr 8, command and 0xFF, command shr 8))
}

/** A leader, then each of [bytes] lowest bit first, a bit being a short light and a pause whose length is its value. */
private fun necFrame(bytes: List<Int>): IrSignal {
    val times = buildList {
        add(NEC_LEADER_ON)
        add(NEC_LEADER_OFF)
        for (byte in bytes) {
            for (bit in 0..7) {
                add(NEC_ON)
                add(if (byte shr bit and 1 == 1) NEC_ONE_OFF else NEC_ZERO_OFF)
            }
        }
        // The last pause needs a light after it to be seen.
        add(NEC_ON)
    }
    return IrSignal(NEC_CARRIER, times)
}
