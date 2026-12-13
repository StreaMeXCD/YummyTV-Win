package android.net

/** Windows-заглушки сетевых классов Android: менеджер не выдаётся (getSystemService → null). */
class Network

class NetworkCapabilities {
    fun hasTransport(transportType: Int): Boolean = false
    fun hasCapability(capability: Int): Boolean = false
    val linkDownstreamBandwidthKbps: Int get() = 0

    companion object {
        const val TRANSPORT_CELLULAR = 0
        const val TRANSPORT_WIFI = 1
        const val TRANSPORT_BLUETOOTH = 2
        const val TRANSPORT_ETHERNET = 3
        const val TRANSPORT_VPN = 4
        const val NET_CAPABILITY_INTERNET = 12
        const val NET_CAPABILITY_VALIDATED = 16
        const val NET_CAPABILITY_NOT_METERED = 11
    }
}

abstract class ConnectivityManager {
    abstract val activeNetwork: Network?
    abstract fun getNetworkCapabilities(network: Network?): NetworkCapabilities?
}