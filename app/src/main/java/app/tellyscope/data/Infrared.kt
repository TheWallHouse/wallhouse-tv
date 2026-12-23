// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope.data

import android.content.Context
import android.hardware.ConsumerIrManager
import app.tellyscope.adb.RemoteKey
import app.tellyscope.ir.IrButton
import app.tellyscope.ir.IrSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The phone's infrared emitter. [send] returns once the light has gone out. */
fun interface IrEmitter {
    suspend fun send(signal: IrSignal)
}

/** This phone's emitter, or null on the many phones that have none. */
fun irEmitter(context: Context): IrEmitter? {
    val manager = context.getSystemService(ConsumerIrManager::class.java)?.takeIf { it.hasIrEmitter() } ?: return null
    // transmit blocks for as long as the signal lasts.
    return IrEmitter { withContext(Dispatchers.IO) { manager.transmit(it.carrierHz, it.pattern.toIntArray()) } }
}

/** A remote the app ships as `remotes/<name>.ir`, and the names on the TVs that take it: first whoever builds them. */
data class BundledRemote(val name: String, val brands: List<String>)

val BUNDLED_REMOTES = listOf(
    BundledRemote("vestel", listOf("Vestel", "Telefunken", "Finlux", "Digihome", "Bush", "Techwood")),
)

/** The remote this app ships for [device]'s maker, by its name for [app.tellyscope.ir.IrRemote.bundled]; null when it ships none. */
fun irRemoteName(device: Device): String? {
    val makers = listOfNotNull(device.brand, device.manufacturer, device.lastKnown?.brand, device.lastKnown?.manufacturer)
        .map { it.trim().lowercase() }
    return BUNDLED_REMOTES.firstOrNull { remote -> remote.brands.any { it.lowercase() in makers } }?.name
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
    RemoteKey.POWER -> IrButton.POWER
    // Remotes split play and pause, or have neither, and backspace only exists while this app types.
    RemoteKey.PLAY_PAUSE, RemoteKey.DEL -> null
}
