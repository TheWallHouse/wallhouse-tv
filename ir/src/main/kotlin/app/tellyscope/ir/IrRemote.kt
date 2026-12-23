// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

/**
 * One brand's remote: what each of its buttons sends. It remembers the presses it has made, because RC5 tells
 * a new press from a held key by a bit that flips, so one remote serves one TV and isn't shared between threads.
 */
class IrRemote(private val codes: Map<IrButton, IrCode>) {
    private var toggle = false

    /** The buttons this remote has a code for. */
    val buttons: Set<IrButton> get() = codes.keys

    /** The signal for a new press of [button], or null when this remote has no such button. */
    fun press(button: IrButton): IrSignal? {
        val signal = when (val code = codes[button] ?: return null) {
            is IrCode.Parsed -> code.protocol.signal(code.address, code.command, toggle)
            is IrCode.Raw -> code.signal
        }
        toggle = !toggle
        return signal
    }

    companion object {
        /** The remote shipped in the app as `remotes/<name>.ir`, or null when there is none by that name. */
        fun bundled(name: String): IrRemote? =
            IrRemote::class.java.getResourceAsStream("/remotes/$name.ir")?.use { parse(it.readBytes().decodeToString()) }

        /**
         * Reads a remote from a Flipper `.ir` file, the format of Flipper-IRDB. A button this app has no use
         * for, or one in a protocol it can't write, is left out; where a file names a button twice the first counts.
         */
        fun parse(text: String): IrRemote {
            val codes = LinkedHashMap<IrButton, IrCode>()
            for (entry in entries(text)) {
                val button = button(entry["name"] ?: continue) ?: continue
                val code = code(entry) ?: continue
                codes.putIfAbsent(button, code)
            }
            return IrRemote(codes)
        }

        /** The file's buttons, each as its `key: value` lines; a `name` line starts a new one. */
        private fun entries(text: String): List<Map<String, String>> {
            val entries = mutableListOf<MutableMap<String, String>>()
            for (line in text.lineSequence()) {
                if (line.startsWith("#") || ':' !in line) continue
                val key = line.substringBefore(':').trim()
                val value = line.substringAfter(':').trim()
                if (key == "name") entries += mutableMapOf()
                entries.lastOrNull()?.put(key, value)
            }
            return entries
        }

        private fun code(entry: Map<String, String>): IrCode? = when (entry["type"]) {
            "parsed" -> parsed(entry)
            "raw" -> raw(entry)
            else -> null
        }

        private fun parsed(entry: Map<String, String>): IrCode? {
            val protocol = PROTOCOLS[entry["protocol"]] ?: return null
            val code = IrCode.Parsed(protocol, number(entry["address"]) ?: return null, number(entry["command"]) ?: return null)
            // Refuses here, not at the press, a file whose numbers don't fit the protocol.
            return code.takeIf { runCatching { protocol.signal(it.address, it.command) }.isSuccess }
        }

        private fun raw(entry: Map<String, String>): IrCode? {
            val carrier = entry["frequency"]?.toIntOrNull()?.takeIf { it > 0 } ?: return null
            val times = entry["data"]?.split(' ')?.filter { it.isNotEmpty() }?.map { it.toIntOrNull()?.takeIf { time -> time > 0 } }
            if (times.isNullOrEmpty() || null in times) return null
            return IrCode.Raw(IrSignal(carrier, times.filterNotNull()))
        }

        /** `0D F2 00 00`: four bytes in hex, lowest first. */
        private fun number(bytes: String?): Int? {
            val values = bytes?.split(' ')?.filter { it.isNotEmpty() }?.map { it.toIntOrNull(16)?.takeIf { byte -> byte in 0..0xFF } }
            if (values == null || values.size != 4 || null in values) return null
            return values.filterNotNull().foldRight(0) { byte, n -> n shl 8 or byte }.takeIf { it >= 0 }
        }

        private fun button(name: String): IrButton? = BUTTONS[name.lowercase()]

        /** Flipper's names for the protocols this app writes. */
        private val PROTOCOLS = mapOf("RC5" to IrProtocol.RC5, "NEC" to IrProtocol.NEC, "NECext" to IrProtocol.NEC_EXT)

        /** The names Flipper-IRDB's files give each button, in lower case: there is no fixed list, so these are the common ones. */
        private val BUTTONS = mapOf(
            "power" to IrButton.POWER,
            "up" to IrButton.UP,
            "down" to IrButton.DOWN,
            "left" to IrButton.LEFT,
            "right" to IrButton.RIGHT,
            "ok" to IrButton.OK,
            "enter" to IrButton.OK,
            "enter/ok" to IrButton.OK,
            "ok_enter" to IrButton.OK,
            "select" to IrButton.OK,
            "back" to IrButton.BACK,
            "return" to IrButton.BACK,
            "home" to IrButton.HOME,
            "smart_home" to IrButton.HOME,
            "smart_tv" to IrButton.HOME,
            "menu" to IrButton.MENU,
            "vol_up" to IrButton.VOLUME_UP,
            "volume_up" to IrButton.VOLUME_UP,
            "vol_dn" to IrButton.VOLUME_DOWN,
            "vol_down" to IrButton.VOLUME_DOWN,
            "volume_down" to IrButton.VOLUME_DOWN,
            "mute" to IrButton.MUTE,
        )
    }
}
