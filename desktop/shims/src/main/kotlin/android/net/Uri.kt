package android.net

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/** Windows-версия android.net.Uri поверх java.net.URI (для разбора и сборки ссылок). */
class Uri private constructor(private val raw: String) : Comparable<Uri> {

    private val parsed: URI? by lazy { runCatching { URI(raw) }.getOrNull() }

    val scheme: String? get() = parsed?.scheme ?: raw.substringBefore(':', "").ifEmpty { null }
    val host: String? get() = parsed?.host
    val port: Int get() = parsed?.port ?: -1
    val path: String? get() = parsed?.rawPath?.let { decodeComponent(it) }
    val encodedPath: String? get() = parsed?.rawPath
    val query: String? get() = parsed?.rawQuery?.let { decodeComponent(it) }
    val encodedQuery: String? get() = parsed?.rawQuery
    val fragment: String? get() = parsed?.rawFragment?.let { decodeComponent(it) }
    val authority: String? get() = parsed?.rawAuthority
    val userInfo: String? get() = parsed?.rawUserInfo
    val schemeSpecificPart: String? get() = parsed?.schemeSpecificPart
    val pathSegments: List<String> get() = path.orEmpty().split('/').filter { it.isNotEmpty() }
    val lastPathSegment: String? get() = pathSegments.lastOrNull()
    val isAbsolute: Boolean get() = scheme != null
    val isRelative: Boolean get() = !isAbsolute
    val queryParameterNames: Set<String> get() = queryPairs().map { it.first }.toCollection(LinkedHashSet())

    fun getQueryParameter(key: String): String? = queryPairs().firstOrNull { it.first == key }?.second

    fun getQueryParameters(key: String): List<String> = queryPairs().filter { it.first == key }.map { it.second }

    fun getBooleanQueryParameter(key: String, defaultValue: Boolean): Boolean =
        getQueryParameter(key)?.let { it != "false" && it != "0" } ?: defaultValue

    private fun queryPairs(): List<Pair<String, String>> =
        encodedQuery.orEmpty().split('&').filter { it.isNotEmpty() }.map {
            decodeComponent(it.substringBefore('=')) to decodeComponent(it.substringAfter('=', ""))
        }

    fun buildUpon(): Builder = Builder().also { b ->
        b.scheme(scheme)
        b.encodedAuthority(authority)
        b.encodedPath(encodedPath)
        b.encodedQuery(encodedQuery)
        b.encodedFragment(parsed?.rawFragment)
    }

    override fun toString(): String = raw
    override fun equals(other: Any?): Boolean = other is Uri && other.raw == raw
    override fun hashCode(): Int = raw.hashCode()
    override fun compareTo(other: Uri): Int = raw.compareTo(other.raw)

    class Builder {
        private var scheme: String? = null
        private var authority: String? = null
        private var path: String? = null
        private val query = StringBuilder()
        private var fragment: String? = null

        fun scheme(value: String?) = apply { scheme = value }
        fun authority(value: String?) = apply { authority = value }
        fun encodedAuthority(value: String?) = apply { authority = value }
        fun path(value: String?) = apply { path = value?.split('/')?.joinToString("/") { encodeComponent(it) } }
        fun encodedPath(value: String?) = apply { path = value }
        fun appendPath(segment: String) = apply {
            path = (path.orEmpty().trimEnd('/')) + "/" + encodeComponent(segment)
        }
        fun appendEncodedPath(segment: String) = apply { path = path.orEmpty().trimEnd('/') + "/" + segment }
        fun encodedQuery(value: String?) = apply { query.setLength(0); if (value != null) query.append(value) }
        fun query(value: String?) = encodedQuery(value?.let { encodeComponent(it) })
        fun appendQueryParameter(key: String, value: String?) = apply {
            if (query.isNotEmpty()) query.append('&')
            query.append(encodeComponent(key)).append('=').append(encodeComponent(value.orEmpty()))
        }
        fun clearQuery() = apply { query.setLength(0) }
        fun fragment(value: String?) = apply { fragment = value?.let { encodeComponent(it) } }
        fun encodedFragment(value: String?) = apply { fragment = value }

        fun build(): Uri = Uri(buildString {
            scheme?.let { append(it).append(':') }
            authority?.let { append("//").append(it) }
            path?.let {
                if (authority != null && it.isNotEmpty() && !it.startsWith('/')) append('/')
                append(it)
            }
            if (query.isNotEmpty()) append('?').append(query)
            fragment?.let { append('#').append(it) }
        })

        override fun toString(): String = build().toString()
    }

    companion object {
        @JvmField val EMPTY: Uri = Uri("")

        @JvmStatic fun parse(uriString: String): Uri = Uri(uriString)

        @JvmStatic fun fromFile(file: java.io.File): Uri = Uri(file.toURI().toString())

        @JvmStatic fun fromParts(scheme: String, ssp: String, fragment: String?): Uri =
            Uri("$scheme:${encodeComponent(ssp)}" + (fragment?.let { "#${encodeComponent(it)}" } ?: ""))

        @JvmStatic fun encode(s: String?): String? = s?.let { encodeComponent(it) }

        @JvmStatic fun encode(s: String?, allow: String?): String? = s?.let { value ->
            val allowed = allow.orEmpty()
            buildString {
                value.forEach { ch ->
                    if (ch in allowed) append(ch) else append(encodeComponent(ch.toString()))
                }
            }
        }

        @JvmStatic fun decode(s: String?): String? = s?.let { decodeComponent(it) }

        private fun encodeComponent(value: String): String =
            URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20").replace("%7E", "~")

        private fun decodeComponent(value: String): String =
            runCatching { URLDecoder.decode(value.replace("+", "%2B"), Charsets.UTF_8) }.getOrDefault(value)
    }
}
