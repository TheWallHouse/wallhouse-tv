// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

private const val RC5_CARRIER = 36_000

/** Half a bit: every bit is this long dark and this long lit, in the order its value says. */
private const val RC5_HALF_BIT = 889

/**
 * An RC-5 frame of 14 bits, first bit first: a start bit, the field bit, the toggle, 5 of address and 6 of
 * command. RC-5X reaches commands 64 to 127 by sending the command's seventh bit, inverted, as the field bit.
 */
internal fun rc5(address: Int, command: Int, toggle: Boolean): IrSignal {
    require(address in 0..31) { "RC-5 addresses are 0 to 31: $address" }
    require(command in 0..127) { "RC-5 commands are 0 to 127: $command" }
    val bits = buildList {
        add(true)
        add(command < 64)
        add(toggle)
        addAll(bits(address, 5))
        addAll(bits(command and 63, 6))
    }
    // A one is dark then lit, a zero lit then dark.
    val levels = bits.flatMap { one -> if (one) listOf(false, true) else listOf(true, false) }
    return IrSignal(RC5_CARRIER, pattern(levels, RC5_HALF_BIT))
}

/** The lowest [count] bits of [value], highest first. */
private fun bits(value: Int, count: Int): List<Boolean> = (count - 1 downTo 0).map { value shr it and 1 == 1 }
