// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

/** The buttons of a TV's remote this app has a use for, whatever each brand prints on them. */
enum class IrButton {
    POWER,
    UP,
    DOWN,
    LEFT,
    RIGHT,
    OK,
    BACK,
    HOME,
    MENU,
    VOLUME_UP,
    VOLUME_DOWN,
    MUTE,
}

/** What one button sends, as a remote's file gives it. */
sealed interface IrCode {
    /** A button of a protocol this app can write: small, and each press can differ where the protocol asks. */
    data class Parsed(val protocol: IrProtocol, val address: Int, val command: Int) : IrCode

    /** A recording of the button's light, for remotes whose protocol isn't one of [IrProtocol]. */
    data class Raw(val signal: IrSignal) : IrCode
}
