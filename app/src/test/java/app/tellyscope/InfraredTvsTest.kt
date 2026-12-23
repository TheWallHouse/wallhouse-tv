// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope

import app.tellyscope.data.DeviceSource
import app.tellyscope.data.DeviceState
import app.tellyscope.data.FakeDeviceSource
import app.tellyscope.data.InfraredTvStore
import app.tellyscope.data.WithInfraredTvs
import app.tellyscope.data.irRemoteName
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** A source with no TVs that fails the test if it is asked about one it never had. */
private class NoTvs : DeviceSource by FakeDeviceSource(FakeDeviceSource.Scenario.Empty, clock = { 0L }) {
    override suspend fun known() = emptyList<app.tellyscope.data.Device>()
    override suspend fun forget(deviceId: String) = error("asked to forget $deviceId")
    override suspend fun rename(deviceId: String, name: String?) = error("asked to rename $deviceId")
    override suspend fun reconnect(deviceId: String) = error("asked to reconnect $deviceId")
    override suspend fun history(deviceId: String) = error("asked for the history of $deviceId")
}

class InfraredTvsTest {
    @get:Rule val folder = TemporaryFolder()

    private fun tvs() = WithInfraredTvs(NoTvs(), InfraredTvStore(folder.root.resolve("infrared-tvs.tsv")))

    @Test fun aRemoteOnlyTvIsOfflineAndTakesItsMakersRemote() = runTest {
        val tv = tvs().addInfraredTv("vestel")!!
        assertEquals(DeviceState.Offline, tv.state)
        assertEquals("Vestel TV", tv.model)
        assertEquals("vestel", irRemoteName(tv))
    }

    @Test fun itIsStillThereAfterTheAppRestartsUntilForgotten() = runTest {
        val first = tvs().addInfraredTv("vestel")!!
        val second = tvs().addInfraredTv("vestel")!!
        assertEquals(listOf(first, second), tvs().known())
        tvs().forget(first.id)
        assertEquals(listOf(second), tvs().known())
        // A new one never takes an id that is, or was a moment ago, another's.
        val third = tvs().addInfraredTv("vestel")!!
        assertEquals(3, setOf(first.id, second.id, third.id).size)
    }

    @Test fun aNameGivenToItIsKeptAndABlankOneGoesBackToTheMakers() = runTest {
        val tv = tvs().addInfraredTv("vestel")!!
        tvs().rename(tv.id, "Lounge\tTV")
        assertEquals("Lounge TV", tvs().known().single().nickname)
        tvs().rename(tv.id, "  ")
        assertNull(tvs().known().single().nickname)
    }

    @Test fun theSourceUnderneathIsNeverAskedAboutIt() = runTest {
        val all = tvs()
        val tv = all.addInfraredTv("vestel")!!
        all.reconnect(tv.id)
        assertEquals(emptyList<Any>(), all.history(tv.id))
        all.forget(tv.id)
    }

    @Test fun aRemoteTheAppDoesNotShipAddsNothing() = runTest {
        assertNull(tvs().addInfraredTv("no-such-remote"))
        assertEquals(emptyList<Any>(), tvs().known())
    }
}
