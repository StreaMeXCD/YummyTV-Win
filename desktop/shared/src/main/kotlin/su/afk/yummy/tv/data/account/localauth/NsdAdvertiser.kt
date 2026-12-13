package su.afk.yummy.tv.data.account.localauth

import javax.inject.Inject
import javax.jmdns.JmDNS
import javax.jmdns.ServiceInfo
import kotlin.concurrent.thread

/**
 * Windows-версия анонса в локальной сети (на Android — NsdManager): ПК объявляет себя как «ТВ»,
 * и приложение YummyTV на телефоне может передать на него вход в аккаунт.
 */
internal class NsdAdvertiser @Inject constructor() {

    fun register(port: Int, onRegistered: (serviceName: String) -> Unit, onFailed: () -> Unit): Registration {
        val registration = Registration()
        thread(name = "yummytv-mdns-register", isDaemon = true) {
            runCatching {
                val jmdns = DesktopMdns.create()
                val name = LocalAuthContract.deviceServiceName(desktopModelName())
                val info = ServiceInfo.create(DesktopMdns.serviceType, name, port, "")
                jmdns.registerService(info)
                registration.attach(jmdns)
                onRegistered(info.name ?: name)
            }.onFailure { onFailed() }
        }
        return registration
    }

    private fun desktopModelName(): String =
        System.getenv("COMPUTERNAME")?.takeIf { it.isNotBlank() } ?: "Windows"

    /** Снятие анонса идемпотентно: остановка сервера может прийти несколькими путями. */
    internal class Registration {
        @Volatile
        private var jmdns: JmDNS? = null

        @Volatile
        private var unregistered = false

        fun attach(instance: JmDNS) {
            synchronized(this) {
                if (unregistered) {
                    runCatching { instance.unregisterAllServices(); instance.close() }
                    return
                }
                jmdns = instance
            }
        }

        fun unregister() {
            val instance = synchronized(this) {
                if (unregistered) return
                unregistered = true
                jmdns
            } ?: return
            thread(name = "yummytv-mdns-unregister", isDaemon = true) {
                runCatching { instance.unregisterAllServices(); instance.close() }
            }
        }
    }
}
