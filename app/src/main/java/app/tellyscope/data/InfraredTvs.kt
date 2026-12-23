// SPDX-License-Identifier: GPL-3.0-only

package app.tellyscope.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** A TV this phone knows only by the remote it takes: it has no address, and nothing is ever read from it. */
data class InfraredTv(val id: String, val remote: String, val name: String? = null)

/** The remote-only TVs, one tab-separated line each, as [DeviceStore] keeps the ones with an address. */
class InfraredTvStore(private val file: File) {

    @Synchronized
    fun load(): List<InfraredTv> {
        if (!file.exists()) return emptyList()
        return file.readLines().mapNotNull { line ->
            val f = line.split('\t')
            if (f.size != 4 || f[0] != VERSION || f[1].isEmpty() || f[2].isEmpty()) null else InfraredTv(f[1], f[2], f[3].ifEmpty { null })
        }
    }

    @Synchronized
    fun save(tvs: List<InfraredTv>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(tvs.joinToString("") { listOf(VERSION, it.id, it.remote, clean(it.name)).joinToString("\t") + "\n" })
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    /** A name can't break its line. */
    private fun clean(name: String?) = name.orEmpty().replace('\t', ' ').replace('\n', ' ')

    private companion object {
        const val VERSION = "1"
    }
}

/**
 * [source]'s TVs, plus the ones added as a remote only. Those never reach [source], which knows a TV by its
 * address: here they are offline for good, and that is what makes the Remote speak to them in infrared.
 */
class WithInfraredTvs(private val source: DeviceSource, private val store: InfraredTvStore) : DeviceSource by source {
    private val lock = Mutex()
    private var loaded: List<InfraredTv>? = null

    private suspend fun tvs(): List<InfraredTv> = lock.withLock { read() }

    private suspend fun read(): List<InfraredTv> = loaded ?: withContext(Dispatchers.IO) { store.load() }.also { loaded = it }

    private suspend fun change(edit: (List<InfraredTv>) -> List<InfraredTv>) = lock.withLock {
        val next = edit(read())
        withContext(Dispatchers.IO) { store.save(next) }
        loaded = next
    }

    override suspend fun known(): List<Device> = source.known() + tvs().mapNotNull(::device)

    override suspend fun addInfraredTv(remote: String): Device? {
        if (BUNDLED_REMOTES.none { it.name == remote }) return null
        var added: InfraredTv? = null
        change { tvs ->
            val number = (tvs.mapNotNull { it.id.removePrefix(PREFIX).toIntOrNull() }.maxOrNull() ?: 0) + 1
            tvs + InfraredTv("$PREFIX$number", remote).also { added = it }
        }
        return added?.let(::device)
    }

    override suspend fun rename(deviceId: String, name: String?) {
        if (!mine(deviceId)) return source.rename(deviceId, name)
        change { tvs -> tvs.map { if (it.id == deviceId) it.copy(name = name?.trim()?.ifEmpty { null }) else it } }
    }

    override suspend fun forget(deviceId: String) {
        if (!mine(deviceId)) return source.forget(deviceId)
        change { tvs -> tvs.filter { it.id != deviceId } }
    }

    // There is nothing to connect to, and nothing this app has done on the TV to remember.
    override suspend fun reconnect(deviceId: String) = if (mine(deviceId)) Unit else source.reconnect(deviceId)

    override suspend fun cancelReconnect(deviceId: String) = if (mine(deviceId)) Unit else source.cancelReconnect(deviceId)

    override suspend fun history(deviceId: String): List<HistoryEntry> = if (mine(deviceId)) emptyList() else source.history(deviceId)

    override suspend fun dock(deviceId: String): List<Docked> = if (mine(deviceId)) emptyList() else source.dock(deviceId)

    override suspend fun launcherCardHidden(deviceId: String): Boolean = if (mine(deviceId)) false else source.launcherCardHidden(deviceId)

    private fun mine(deviceId: String) = deviceId.startsWith(PREFIX)

    /** The TV as the screens know one; null for a remote a later version of the app no longer ships. */
    private fun device(tv: InfraredTv): Device? {
        val maker = BUNDLED_REMOTES.firstOrNull { it.name == tv.remote }?.brands?.first() ?: return null
        return Device(
            id = tv.id,
            hit = ScanHit(ip = "", port = 0, kind = ScanKind.Classic, hostname = null, maker = maker),
            state = DeviceState.Offline,
            model = "$maker TV",
            manufacturer = maker,
            android = null,
            lastSeen = null,
            nickname = tv.name,
            brand = maker,
        )
    }

    private companion object {
        /** No address starts like this, so these ids never meet [source]'s. */
        const val PREFIX = "infrared:"
    }
}

/** A TV added as a remote only: it has no address, so there is nothing of it to connect to or read. */
val Device.remoteOnly: Boolean get() = hit.ip.isEmpty()
