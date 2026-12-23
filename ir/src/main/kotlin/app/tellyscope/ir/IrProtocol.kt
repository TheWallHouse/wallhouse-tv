// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

/** How a brand's remotes turn a button's address and command into light. */
enum class IrProtocol {
    /** Philips RC-5, and RC-5X for commands from 64 up: Vestel's TVs, whatever name is on the front. */
    RC5,

    /** NEC with an 8-bit address and command, each followed by its complement: LG and many others. */
    NEC,

    /** NEC with 16 bits of address and 16 of command, sent as they are: TCL, Hisense. */
    NEC_EXT,
    ;

    /**
     * One press of the button at [address] and [command]. [toggle] only matters to [RC5]: it flips with
     * every new press, and a TV takes two frames with the same toggle as one key held down.
     */
    fun signal(address: Int, command: Int, toggle: Boolean = false): IrSignal = when (this) {
        RC5 -> rc5(address, command, toggle)
        NEC -> nec(address, command)
        NEC_EXT -> necExt(address, command)
    }
}
