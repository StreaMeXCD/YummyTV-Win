package su.afk.yummy.tv.desktop.player

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Локальный HTTP-прокси между VLC и источниками видео.
 *
 * На Android ExoPlayer ходит в сеть через OkHttp приложения: с нужными заголовками (Referer, Origin,
 * User-Agent источника), DNS-over-HTTPS и т.п. VLC так не умеет, поэтому он получает ссылки вида
 * `http://127.0.0.1:<port>/p/<сессия>/<origin>/<путь>?<query>`, а прокси делает настоящий запрос
 * через тот же OkHttpClient. Путь сохраняется, поэтому относительные ссылки в HLS/DASH работают;
 * абсолютные ссылки в плейлистах переписываются. Синтетические `data:`-плейлисты отдаются из памяти.
 */
object VlcStreamProxy {

    /** Клиент приложения (DoH, таймауты, User-Agent). Подставляется при запуске приложения. */
    @Volatile
    var client: OkHttpClient = OkHttpClient()

    /** Последний HTTP-код ошибки источника: из него плеер собирает понятную ошибку. */
    @Volatile
    var lastUpstreamError: Int? = null
        private set

    private class Session(
        val headers: Map<String, String>,
        @Volatile var maxHeight: Int?,
        @Volatile var pinnedHeight: Boolean,
    )

    private val sessions = ConcurrentHashMap<String, Session>()
    private val inlineDocuments = ConcurrentHashMap<String, String>()
    private val counter = AtomicInteger()

    private val server: HttpServer by lazy {
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 64).apply {
            createContext("/") { exchange ->
                runCatching { handle(exchange) }.onFailure {
                    if (VlcPlayer.DEBUG) println("[proxy] handler error ${exchange.requestURI}: $it")
                    exchange.fail(502)
                }
            }
            executor = Executors.newCachedThreadPool { r -> Thread(r, "yummytv-stream-proxy").apply { isDaemon = true } }
            start()
        }
    }

    private val base: String get() = "http://127.0.0.1:${server.address.port}"

    /** Новая сессия для одного потока; прежние сессии остаются живы (VLC может ещё дочитывать). */
    fun newSession(headers: Map<String, String>, maxHeight: Int?, pinnedHeight: Boolean): String {
        val id = "s" + counter.incrementAndGet()
        sessions[id] = Session(headers.toMap(), maxHeight, pinnedHeight)
        // Держим только несколько последних сессий.
        sessions.keys.sortedBy { it.drop(1).toIntOrNull() ?: 0 }.dropLast(6).forEach(sessions::remove)
        lastUpstreamError = null
        return id
    }

    fun updateHeightCap(sessionId: String, maxHeight: Int?, pinnedHeight: Boolean) {
        sessions[sessionId]?.let { it.maxHeight = maxHeight; it.pinnedHeight = pinnedHeight }
    }

    /** MRL для VLC. Локальные файлы и неизвестные схемы отдаются как есть. */
    fun mrlFor(url: String, sessionId: String): String = when {
        url.startsWith("data:", ignoreCase = true) -> {
            val key = "d" + counter.incrementAndGet()
            inlineDocuments[key] = decodeDataUri(url)
            if (inlineDocuments.size > 32) inlineDocuments.keys.take(inlineDocuments.size - 32).forEach(inlineDocuments::remove)
            "$base/d/$sessionId/$key/master.m3u8"
        }
        url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true) ->
            proxied(url, sessionId)
        else -> url
    }

    private fun proxied(url: String, sessionId: String): String {
        val uri = URI.create(url.replace(" ", "%20"))
        val origin = "${uri.scheme}://${uri.rawAuthority}"
        val encodedOrigin = Base64.getUrlEncoder().withoutPadding().encodeToString(origin.toByteArray())
        val path = uri.rawPath?.takeIf { it.isNotEmpty() } ?: "/"
        val query = uri.rawQuery?.let { "?$it" } ?: ""
        return "$base/p/$sessionId/$encodedOrigin$path$query"
    }

    private fun handle(exchange: HttpExchange) {
        val rawPath = exchange.requestURI.rawPath
        val parts = rawPath.trimStart('/').split('/', limit = 4)
        when (parts.getOrNull(0)) {
            "d" -> {
                val session = sessions[parts.getOrNull(1)] ?: return exchange.fail(404)
                val text = inlineDocuments[parts.getOrNull(2)] ?: return exchange.fail(404)
                val target = URI.create("http://inline.invalid/master.m3u8")
                exchange.sendText(rewriteHls(text, target, parts[1], session), HLS_TYPE)
            }
            "p" -> {
                if (parts.size < 3) return exchange.fail(400)
                val sessionId = parts[1]
                val session = sessions[sessionId] ?: return exchange.fail(404)
                val origin = String(Base64.getUrlDecoder().decode(parts[2]))
                val rest = "/" + (parts.getOrNull(3) ?: "")
                val query = exchange.requestURI.rawQuery?.let { "?$it" } ?: ""
                forward(exchange, "$origin$rest$query", sessionId, session)
            }
            else -> exchange.fail(404)
        }
    }

    private fun forward(exchange: HttpExchange, target: String, sessionId: String, session: Session) {
        val builder = Request.Builder().url(target)
        session.headers.forEach { (name, value) -> builder.header(name, value) }
        if (session.headers.keys.none { it.equals("User-Agent", true) }) builder.header("User-Agent", DEFAULT_USER_AGENT)
        val targetPath = runCatching { URI.create(target).path.orEmpty().lowercase() }.getOrDefault("")
        val looksLikeManifest = targetPath.endsWith(".m3u8") || targetPath.endsWith(".m3u") || targetPath.endsWith(".mpd")
        // Плейлист переписывается целиком, поэтому его всегда запрашиваем полностью.
        if (!looksLikeManifest) exchange.requestHeaders.getFirst("Range")?.let { builder.header("Range", it) }
        if (exchange.requestMethod.equals("HEAD", true)) builder.head()

        if (VlcPlayer.DEBUG) println("[proxy] ${exchange.requestMethod} $target range=${exchange.requestHeaders.getFirst("Range")}")
        val response: Response = try {
            client.newCall(builder.build()).execute()
        } catch (e: Exception) {
            if (VlcPlayer.DEBUG) println("[proxy] failed $target: $e")
            lastUpstreamError = 0
            return exchange.fail(502)
        }
        response.use { upstream ->
            if (!upstream.isSuccessful) lastUpstreamError = upstream.code
            val contentType = upstream.header("Content-Type").orEmpty()
            val path = URI.create(target).path.orEmpty().lowercase()
            val isHls = contentType.contains("mpegurl", true) || path.endsWith(".m3u8") || path.endsWith(".m3u")
            val isDash = contentType.contains("dash+xml", true) || path.endsWith(".mpd")
            if (upstream.isSuccessful && (isHls || isDash) && exchange.requestMethod != "HEAD") {
                val text = upstream.body.string()
                val targetUri = URI.create(upstream.request.url.toString())
                val body = when {
                    isHls || text.trimStart().startsWith("#EXTM3U") -> rewriteHls(text, targetUri, sessionId, session)
                    else -> rewriteAbsoluteUrls(text, sessionId)
                }
                return exchange.sendText(body, if (isHls) HLS_TYPE else contentType.ifEmpty { "application/dash+xml" }, 200)
            }
            listOf("Content-Type", "Content-Range", "Accept-Ranges", "Content-Length", "Last-Modified", "ETag").forEach { name ->
                upstream.header(name)?.let { exchange.responseHeaders.set(name, it) }
            }
            val length = upstream.header("Content-Length")?.toLongOrNull()
            if (exchange.requestMethod.equals("HEAD", true)) {
                exchange.sendResponseHeaders(upstream.code, -1)
                exchange.close()
                return
            }
            exchange.sendResponseHeaders(upstream.code, if (length != null && length > 0) length else 0)
            try {
                upstream.body.byteStream().use { input -> exchange.responseBody.use { input.copyTo(it, 64 * 1024) } }
            } catch (_: Exception) {
                // VLC закрыл соединение (перемотка, смена серии) — это нормально.
            }
        }
    }

    private fun rewriteHls(text: String, playlistUri: URI, sessionId: String, session: Session): String {
        val lines = text.lines()
        val out = ArrayList<String>(lines.size)
        val isMaster = lines.any { it.startsWith("#EXT-X-STREAM-INF") }
        val keep = if (isMaster) variantFilter(lines, session) else null
        var skipNext = false
        lines.forEachIndexed { index, line ->
            if (skipNext && line.isNotBlank() && !line.startsWith("#")) {
                skipNext = false
                return@forEachIndexed
            }
            when {
                line.startsWith("#EXT-X-STREAM-INF") && keep != null && index !in keep -> skipNext = true
                line.startsWith("#") -> out += URI_ATTRIBUTE.replace(line) { match ->
                    "URI=\"${resolveAndProxy(match.groupValues[1], playlistUri, sessionId)}\""
                }
                line.isBlank() -> out += line
                else -> out += resolveAndProxy(line.trim(), playlistUri, sessionId)
            }
        }
        return out.joinToString("\n")
    }

    /** Индексы строк #EXT-X-STREAM-INF, которые остаются после ограничения высоты. */
    private fun variantFilter(lines: List<String>, session: Session): Set<Int>? {
        val cap = session.maxHeight ?: return null
        val variants = lines.withIndex()
            .filter { it.value.startsWith("#EXT-X-STREAM-INF") }
            .map { it.index to (RESOLUTION.find(it.value)?.groupValues?.get(2)?.toIntOrNull()) }
        if (variants.any { it.second == null }) return null
        val allowed = variants.filter { (_, h) -> if (session.pinnedHeight) h == cap else h!! <= cap }
        val chosen = allowed.ifEmpty { listOf(variants.minBy { it.second!! }) }
        return chosen.map { it.first }.toSet()
    }

    private fun resolveAndProxy(reference: String, base: URI, sessionId: String): String {
        if (reference.startsWith("data:", true)) return reference
        val absolute = runCatching {
            if (reference.startsWith("http://", true) || reference.startsWith("https://", true)) reference
            else base.resolve(URI.create(reference.replace(" ", "%20"))).toString()
        }.getOrDefault(reference)
        return if (absolute.startsWith("http", true) && !absolute.contains("inline.invalid")) proxied(absolute, sessionId) else absolute
    }

    private fun rewriteAbsoluteUrls(text: String, sessionId: String): String =
        ABSOLUTE_URL.replace(text) { proxied(it.value.replace("&amp;", "&"), sessionId).replace("&", "&amp;") }

    private fun decodeDataUri(uri: String): String {
        val comma = uri.indexOf(',')
        if (comma < 0) return ""
        val meta = uri.substring(5, comma)
        val data = uri.substring(comma + 1)
        return if (meta.endsWith(";base64", true)) {
            String(Base64.getMimeDecoder().decode(data), Charsets.UTF_8)
        } else {
            URLDecoder.decode(data, Charsets.UTF_8)
        }
    }

    private fun HttpExchange.sendText(text: String, type: String, code: Int = 200) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        responseHeaders.set("Content-Type", type)
        sendResponseHeaders(code, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    }

    private fun HttpExchange.fail(code: Int) {
        runCatching {
            sendResponseHeaders(code, -1)
            close()
        }
    }

    private const val HLS_TYPE = "application/vnd.apple.mpegurl"
    private const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"
    private val URI_ATTRIBUTE = Regex("""URI="([^"]+)"""")
    private val RESOLUTION = Regex("""RESOLUTION=(\d+)x(\d+)""")
    private val ABSOLUTE_URL = Regex("""https?://[^\s"<>']+""")
}
