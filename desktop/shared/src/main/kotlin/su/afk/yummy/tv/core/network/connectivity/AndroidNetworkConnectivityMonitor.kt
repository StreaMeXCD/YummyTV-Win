package su.afk.yummy.tv.core.network.connectivity

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Windows-версия монитора сети (имя класса сохранено ради ConnectivityModule). Раз в 10 секунд
 * смотрит, есть ли поднятый сетевой интерфейс; [isInternetReachable] пробует TCP-соединение.
 * На ПК сеть считается безлимитной.
 */
@Singleton
internal class AndroidNetworkConnectivityMonitor @Inject constructor() : NetworkConnectivityMonitor {

    private val online = MutableStateFlow(hasActiveInterface())
    private val offline = MutableStateFlow(!online.value)

    override val isOnline: StateFlow<Boolean> = online.asStateFlow()
    override val isUnmetered: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    override val isOffline: StateFlow<Boolean> = offline.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            while (true) {
                delay(POLL_INTERVAL_MS)
                val up = hasActiveInterface()
                online.value = up
                offline.value = !up && !isInternetReachable()
            }
        }
    }

    override suspend fun isInternetReachable(): Boolean = withContext(Dispatchers.IO) {
        PROBES.any { (host, port) ->
            runCatching {
                Socket().use { it.connect(InetSocketAddress(host, port), PROBE_TIMEOUT_MS) }
                true
            }.getOrDefault(false)
        }
    }

    private fun hasActiveInterface(): Boolean = runCatching {
        NetworkInterface.getNetworkInterfaces().toList().any { nic ->
            nic.isUp && !nic.isLoopback && !nic.isVirtual && nic.inetAddresses.toList().isNotEmpty()
        }
    }.getOrDefault(true)

    private companion object {
        const val POLL_INTERVAL_MS = 10_000L
        const val PROBE_TIMEOUT_MS = 2_000
        val PROBES = listOf("1.1.1.1" to 443, "8.8.8.8" to 443)
    }
}
