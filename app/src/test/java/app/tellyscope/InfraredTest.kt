// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope

import app.tellyscope.adb.RemoteKey
import app.tellyscope.data.infrared
import app.tellyscope.ir.IrButton
import app.tellyscope.ir.IrRemote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class InfraredTest {
    @Test fun everyKeyOfTheRemoteScreenHasItsButtonButPlayAndBackspace() {
        val none = RemoteKey.entries.filter { it.infrared() == null }
        assertEquals(listOf(RemoteKey.PLAY_PAUSE, RemoteKey.DEL), none)
        assertEquals(IrButton.VOLUME_DOWN, RemoteKey.VOLUME_DOWN.infrared())
    }

    @Test fun theVestelRemoteShipsInTheApp() {
        val remote = IrRemote.bundled("vestel")
        assertNotNull(remote)
        for (key in RemoteKey.entries) key.infrared()?.let { assertNotNull(key.name, remote!!.press(it)) }
    }
}
