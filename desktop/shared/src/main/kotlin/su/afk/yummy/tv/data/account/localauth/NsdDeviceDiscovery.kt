package su.afk.yummy.tv.data.account.localauth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.SessionTransferException
import javax.inject.Inject
import javax.jmdns.ServiceEvent
import javax.jmdns.ServiceListener

/** Windows-версия поиска ТВ в локальной сети (на Android — NsdManager) через JmDNS. */
internal class NsdDeviceDiscovery @Inject constructor() {

    fun devices(): Flow<List<DiscoveredDevice>> = callbackFlow {
        val found = LinkedHashMap<String, DiscoveredDevice>()
        val jmdns = runCatching { DesktopMdns.create() }.getOrElse {
            close(SessionTransferException("Discovery failed: ${it.message}"))
            return@callbackFlow
        }

        fun snapshot(): List<DiscoveredDevice> = synchronized(found) { found.values.toList() }

        val listener = object : ServiceListener {
            override fun serviceAdded(event: ServiceEvent) {
                // Запросить адрес и порт; ответ придёт в serviceResolved.
                jmdns.requestServiceInfo(event.type, event.name, RESOLVE_TIMEOUT_MS)
            }

            override fun serviceRemoved(event: ServiceEvent) {
                synchronized(found) { found -= event.name }
                trySend(snapshot())
            }

            override fun serviceResolved(event: ServiceEvent) {
                val info = event.info ?: return
                val address = info.inet4Addresses.firstOrNull()?.hostAddress
                    ?: info.hostAddresses.firstOrNull()
                    ?: return
                val device = DiscoveredDevice(id = event.name, name = event.name, host = address, port = info.port)
                synchronized(found) { found[device.id] = device }
                trySend(snapshot())
            }
        }

        jmdns.addServiceListener(DesktopMdns.serviceType, listener)

        awaitClose {
            runCatching {
                jmdns.removeServiceListener(DesktopMdns.serviceType, listener)
                jmdns.close()
            }
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val RESOLVE_TIMEOUT_MS = 10_000L
    }
}
