package su.afk.yummy.tv.data.account.localauth

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import javax.jmdns.JmDNS

/**
 * mDNS (Bonjour/NSD) на Windows через JmDNS. Привязывается к адресу локальной сети:
 * у Windows бывает много адаптеров (Hyper-V, VPN, WSL), и адрес по умолчанию часто не тот,
 * который видит телефон.
 */
internal object DesktopMdns {

    /** «_yummytv_auth._tcp.» (как в Android NSD) → «_yummytv_auth._tcp.local.» для JmDNS. */
    val serviceType: String = LocalAuthContract.SERVICE_TYPE.trimEnd('.') + ".local."

    fun create(): JmDNS = JmDNS.create(lanAddress(), "yummytv-desktop")

    fun lanAddress(): InetAddress? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual && !it.isPointToPoint }
            .filterNot { nic ->
                val name = (nic.displayName + " " + nic.name).lowercase()
                VIRTUAL_HINTS.any { it in name }
            }
            .flatMap { nic -> nic.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .sortedByDescending { it.isSiteLocalAddress }
            .firstOrNull()
    }.getOrNull()

    private val VIRTUAL_HINTS = listOf("virtual", "hyper-v", "vethernet", "vmware", "virtualbox", "wsl", "tap", "tun", "vpn")
}
