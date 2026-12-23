// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope.data

import android.content.Context
import android.hardware.ConsumerIrManager
import app.tellyscope.adb.RemoteKey
import app.tellyscope.ir.IrButton
import app.tellyscope.ir.IrSignal

/** The phone's infrared emitter. [send] returns once the light has gone out, so it is never called on the main thread. */
fun interface IrEmitter {
    fun send(signal: IrSignal)
}

/** This phone's emitter, or null on the many phones that have none. */
fun irEmitter(context: Context): IrEmitter? {
    val manager = context.getSystemService(ConsumerIrManager::class.java)?.takeIf { it.hasIrEmitter() } ?: return null
    return IrEmitter { manager.transmit(it.carrierHz, it.pattern.toIntArray()) }
}

/** The button of a TV's own remote that does what this key does, or null where remotes have none. */
fun RemoteKey.infrared(): IrButton? = when (this) {
    RemoteKey.UP -> IrButton.UP
    RemoteKey.DOWN -> IrButton.DOWN
    RemoteKey.LEFT -> IrButton.LEFT
    RemoteKey.RIGHT -> IrButton.RIGHT
    RemoteKey.OK -> IrButton.OK
    RemoteKey.BACK -> IrButton.BACK
    RemoteKey.HOME -> IrButton.HOME
    RemoteKey.MENU -> IrButton.MENU
    RemoteKey.VOLUME_UP -> IrButton.VOLUME_UP
    RemoteKey.VOLUME_DOWN -> IrButton.VOLUME_DOWN
    RemoteKey.MUTE -> IrButton.MUTE
    // Remotes split play and pause, or have neither, and backspace only exists while this app types.
    RemoteKey.PLAY_PAUSE, RemoteKey.DEL -> null
}
