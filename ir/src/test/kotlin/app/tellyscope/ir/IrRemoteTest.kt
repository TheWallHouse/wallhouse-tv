// SPDX-License-Identifier: GPL-3.0-only
package app.tellyscope.ir

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IrRemoteTest {
    private val file = """
        Filetype: IR signals file
        Version: 1
        #
        # A made-up remote
        #
        name: Power
        type: parsed
        protocol: RC5
        address: 01 00 00 00
        command: 0C 00 00 00
        #
        name: Enter/ok
        type: parsed
        protocol: NECext
        address: 00 BF 00 00
        command: 0D F2 00 00
        #
        name: Mute
        type: raw
        frequency: 38000
        duty_cycle: 0.330000
        data: 9000 4500 560 560 560
        #
        name: Netflix
        type: parsed
        protocol: RC5
        address: 01 00 00 00
        command: 3A 00 00 00
        #
        name: Menu
        type: parsed
        protocol: Kaseikyo
        address: 80 02 20 00
        command: D0 03 00 00
        #
        name: POWER
        type: parsed
        protocol: RC5
        address: 01 00 00 00
        command: 3F 00 00 00
    """.trimIndent()

    @Test fun readsTheButtonsItKnowsInTheProtocolsItWrites() {
        val remote = IrRemote.parse(file)
        // Netflix isn't a button of ours, Menu is in a protocol we don't write, and the second Power comes too late.
        assertEquals(setOf(IrButton.POWER, IrButton.OK, IrButton.MUTE), remote.buttons)
        assertEquals(IrProtocol.RC5.signal(1, 0x0C), remote.press(IrButton.POWER))
        assertNull(remote.press(IrButton.MENU))
    }

    @Test fun bytesAreLowestFirst() {
        assertEquals(IrProtocol.NEC_EXT.signal(0xBF00, 0xF20D), IrRemote.parse(file).press(IrButton.OK))
    }

    @Test fun aRecordingIsSentAsItIs() {
        assertEquals(IrSignal(38_000, listOf(9000, 4500, 560, 560, 560)), IrRemote.parse(file).press(IrButton.MUTE))
    }

    @Test fun numbersThatDontFitTheProtocolAreLeftOut() {
        val tooBig = "name: Up\ntype: parsed\nprotocol: RC5\naddress: 40 00 00 00\ncommand: 0C 00 00 00\n"
        val notHex = "name: Up\ntype: parsed\nprotocol: RC5\naddress: 01 00 00 00\ncommand: ZZ 00 00 00\n"
        val noData = "name: Up\ntype: raw\nfrequency: 38000\ndata:\n"
        for (broken in listOf(tooBig, notHex, noData, "", "nothing like a remote")) {
            assertEquals(emptySet(), IrRemote.parse(broken).buttons)
        }
    }

    @Test fun eachPressOfAnRc5RemoteFlipsTheToggle() {
        val remote = IrRemote.parse(file)
        val first = remote.press(IrButton.POWER)
        val second = remote.press(IrButton.POWER)
        assertNotEquals(first, second)
        assertEquals(first, remote.press(IrButton.POWER))
    }

    @Test fun theVestelRemoteHasEveryButton() {
        val remote = assertNotNull(IrRemote.bundled("vestel"))
        assertEquals(IrButton.entries.toSet(), remote.buttons)
        assertEquals(IrProtocol.RC5.signal(1, 0x0C), remote.press(IrButton.POWER))
        assertNull(IrRemote.bundled("no-such-remote"))
    }
}
