// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope

import androidx.lifecycle.viewModelScope
import app.tellyscope.adb.RemoteKey
import app.tellyscope.data.Device
import app.tellyscope.data.DeviceSource
import app.tellyscope.data.DeviceState
import app.tellyscope.data.FakeDeviceSource
import app.tellyscope.data.IrEmitter
import app.tellyscope.data.ScanHit
import app.tellyscope.data.ScanKind
import app.tellyscope.data.Snapshot
import app.tellyscope.ir.IrProtocol
import app.tellyscope.ir.IrSignal
import app.tellyscope.ui.Copy
import app.tellyscope.ui.INFRARED_GAP_MS
import app.tellyscope.ui.TellyscopeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** One TV as the phone remembers it, and the keys that reached it over the network. */
private class OneTv(state: DeviceState, brand: String?) : DeviceSource by FakeDeviceSource(FakeDeviceSource.Scenario.Empty, clock = { 0L }) {
    val sent = mutableListOf<RemoteKey>()
    private val tv = Device("tv", ScanHit("tv", 5555, ScanKind.Classic, "tv", null), state, null, null, null, 0L, nickname = "Lounge", brand = brand)

    override suspend fun known() = listOf(tv)

    override fun live(deviceId: String) = emptyFlow<Snapshot>()

    override suspend fun press(deviceId: String, key: RemoteKey): Boolean {
        sent += key
        return true
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class InfraredRemoteTest {
    private val dispatcher = StandardTestDispatcher()
    private val test = TestScope(dispatcher)
    private val lit = mutableListOf<IrSignal>()
    private lateinit var vm: TellyscopeViewModel

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() {
        if (::vm.isInitialized) vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    private fun start(tv: OneTv, emitter: IrEmitter? = IrEmitter { lit += it }) = with(test) {
        vm = TellyscopeViewModel(tv, clock = { 0L }, emitter = emitter)
        runCurrent()
        vm.select("tv")
        runCurrent()
    }

    private fun press(key: RemoteKey): Boolean = with(test) {
        val took = async { vm.press(key) }
        // Not until idle: the app's own clocks never stop.
        advanceTimeBy(INFRARED_GAP_MS)
        runCurrent()
        took.getCompleted()
    }

    @Test fun aVestelTvOffTheNetworkTakesItsKeysAsLight() {
        val tv = OneTv(DeviceState.Offline, brand = "Telefunken")
        start(tv)
        assertTrue(vm.state.value.infrared)
        assertTrue(press(RemoteKey.UP))
        assertEquals(listOf(IrProtocol.RC5.signal(address = 1, command = 0x14)), lit)
        assertEquals(emptyList<RemoteKey>(), tv.sent)
    }

    @Test fun aSecondPressWaitsOutTheGapAndFlipsTheToggle() = with(test) {
        start(OneTv(DeviceState.Offline, brand = "VESTEL"))
        val first = async { vm.press(RemoteKey.DOWN) }
        val second = async { vm.press(RemoteKey.DOWN) }
        runCurrent()
        assertEquals(listOf(IrProtocol.RC5.signal(1, 0x13, toggle = false)), lit)
        advanceTimeBy(INFRARED_GAP_MS)
        runCurrent()
        assertTrue(first.getCompleted())
        assertEquals(IrProtocol.RC5.signal(1, 0x13, toggle = true), lit.last())
        advanceTimeBy(INFRARED_GAP_MS)
        runCurrent()
        assertTrue(second.getCompleted())
        assertEquals(2, lit.size)
    }

    @Test fun aTvOnTheNetworkTakesLightWhenAskedTo() {
        val tv = OneTv(DeviceState.Online, brand = "Telefunken")
        start(tv)
        vm.setInfrared(true)
        assertTrue(vm.state.value.infrared)
        assertTrue(press(RemoteKey.UP))
        assertEquals(emptyList<RemoteKey>(), tv.sent)
        assertEquals(1, lit.size)
        vm.setInfrared(false)
        assertTrue(press(RemoteKey.UP))
        assertEquals(listOf(RemoteKey.UP), tv.sent)
        assertEquals(1, lit.size)
    }

    @Test fun aTvOnTheNetworkKeepsToIt() {
        val tv = OneTv(DeviceState.Online, brand = "Telefunken")
        start(tv)
        assertFalse(vm.state.value.infrared)
        assertTrue(press(RemoteKey.UP))
        assertEquals(listOf(RemoteKey.UP), tv.sent)
        assertEquals(emptyList<IrSignal>(), lit)
    }

    @Test fun noRemoteForTheBrandOrNoEmitterMeansNoInfrared() {
        start(OneTv(DeviceState.Offline, brand = "Sony"))
        assertFalse(vm.state.value.infrared)
        vm.viewModelScope.cancel()
        start(OneTv(DeviceState.Offline, brand = "Telefunken"), emitter = null)
        assertFalse(vm.state.value.infrared)
    }

    @Test fun anEmitterThatFailsSaysSoAndStopsAHeldKey() {
        start(OneTv(DeviceState.Offline, brand = "Telefunken"), emitter = IrEmitter { error("no such carrier") })
        assertFalse(press(RemoteKey.UP))
        assertEquals(Copy.INFRARED_FAILED, vm.notice.value)
    }

    @Test fun aTvAddedAsARemoteOnlyOpensAndTakesKeysAsLight() = with(test) {
        val none = object : DeviceSource by FakeDeviceSource(FakeDeviceSource.Scenario.Empty, clock = { 0L }) {
            val added = mutableListOf<Device>()
            override suspend fun known() = added.toList()
            override suspend fun addInfraredTv(remote: String) =
                Device("infrared:1", ScanHit("", 0, ScanKind.Classic, null, null), DeviceState.Offline, null, null, null, null, brand = "Vestel").also { added += it }
        }
        vm = TellyscopeViewModel(none, clock = { 0L }, emitter = { lit += it })
        runCurrent()
        vm.addInfraredTv("vestel")
        runCurrent()
        assertEquals("infrared:1", vm.state.value.selectedId)
        assertTrue(press(RemoteKey.OK))
        assertEquals(listOf(IrProtocol.RC5.signal(1, 0x35)), lit)
    }

    @Test fun aKeyTheTvsRemoteLacksIsNotSent() {
        start(OneTv(DeviceState.Offline, brand = "Telefunken"))
        assertFalse(press(RemoteKey.PLAY_PAUSE))
        assertEquals(emptyList<IrSignal>(), lit)
    }
}
