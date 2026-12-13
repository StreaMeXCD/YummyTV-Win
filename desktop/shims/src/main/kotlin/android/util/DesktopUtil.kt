package android.util

/** Windows-заглушка android.util.Log: пишет в stderr. */
object Log {
    @JvmStatic fun v(tag: String?, msg: String, tr: Throwable? = null): Int = print("V", tag, msg, tr)
    @JvmStatic fun d(tag: String?, msg: String, tr: Throwable? = null): Int = print("D", tag, msg, tr)
    @JvmStatic fun i(tag: String?, msg: String, tr: Throwable? = null): Int = print("I", tag, msg, tr)
    @JvmStatic fun w(tag: String?, msg: String, tr: Throwable? = null): Int = print("W", tag, msg, tr)
    @JvmStatic fun w(tag: String?, tr: Throwable?): Int = print("W", tag, "", tr)
    @JvmStatic fun e(tag: String?, msg: String, tr: Throwable? = null): Int = print("E", tag, msg, tr)

    @JvmStatic fun getStackTraceString(tr: Throwable?): String = tr?.stackTraceToString().orEmpty()

    const val VERBOSE = 2
    const val DEBUG = 3
    const val INFO = 4
    const val WARN = 5
    const val ERROR = 6
    const val ASSERT = 7

    @JvmStatic fun println(priority: Int, tag: String?, msg: String): Int =
        print(listOf("V", "V", "V", "D", "I", "W", "E", "A").getOrElse(priority) { "I" }, tag, msg, null)

    @JvmStatic fun isLoggable(tag: String?, level: Int): Boolean = level >= INFO

    private fun print(level: String, tag: String?, msg: String, tr: Throwable?): Int {
        if (level == "V" || level == "D") return 0
        System.err.println("$level/$tag: $msg")
        tr?.printStackTrace()
        return 0
    }
}

/** Windows-версия android.util.Base64 поверх java.util.Base64 (те же флаги). */
object Base64 {
    const val DEFAULT = 0
    const val NO_PADDING = 1
    const val NO_WRAP = 2
    const val CRLF = 4
    const val URL_SAFE = 8

    @JvmStatic
    fun encodeToString(input: ByteArray, flags: Int): String = String(encode(input, flags), Charsets.US_ASCII)

    @JvmStatic
    fun encode(input: ByteArray, flags: Int): ByteArray {
        var encoder = when {
            flags and URL_SAFE != 0 -> java.util.Base64.getUrlEncoder()
            flags and NO_WRAP != 0 -> java.util.Base64.getEncoder()
            else -> java.util.Base64.getMimeEncoder(76, if (flags and CRLF != 0) "\r\n".toByteArray() else "\n".toByteArray())
        }
        if (flags and NO_PADDING != 0) encoder = encoder.withoutPadding()
        var out = encoder.encode(input)
        if (flags and NO_WRAP == 0 && flags and URL_SAFE == 0 && out.isNotEmpty()) out += '\n'.code.toByte()
        return out
    }

    @JvmStatic
    fun decode(str: String, flags: Int): ByteArray = decode(str.toByteArray(Charsets.US_ASCII), flags)

    @JvmStatic
    fun decode(input: ByteArray, flags: Int): ByteArray {
        val text = String(input, Charsets.US_ASCII).filterNot { it.isWhitespace() }
        val normalized = text.replace('-', '+').replace('_', '/')
        val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
        return java.util.Base64.getDecoder().decode(padded)
    }
}
