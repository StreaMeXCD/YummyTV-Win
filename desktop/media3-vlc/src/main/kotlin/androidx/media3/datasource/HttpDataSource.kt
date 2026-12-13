package androidx.media3.datasource

import java.io.IOException

/** Типы сетевых ошибок Media3 — интерфейс плеера разбирает по ним причины сбоев. */
class DataSpec(
    @JvmField val uri: android.net.Uri,
    @JvmField val position: Long = 0,
    @JvmField val length: Long = -1,
)

interface HttpDataSource {
    open class HttpDataSourceException(
        message: String?,
        cause: IOException?,
        @JvmField val dataSpec: DataSpec,
        @JvmField val errorCode: Int,
        @JvmField val type: Int,
    ) : IOException(message, cause) {
        companion object {
            const val TYPE_OPEN = 1
            const val TYPE_READ = 2
            const val TYPE_CLOSE = 3
        }
    }

    class InvalidResponseCodeException(
        @JvmField val responseCode: Int,
        @JvmField val responseMessage: String?,
        cause: IOException?,
        @JvmField val headerFields: Map<String, List<String>>,
        dataSpec: DataSpec,
        @JvmField val responseBody: ByteArray,
    ) : HttpDataSourceException("Response code: $responseCode", cause, dataSpec, 2004, TYPE_OPEN)

    class InvalidContentTypeException(
        @JvmField val contentType: String,
        dataSpec: DataSpec,
    ) : HttpDataSourceException("Invalid content type: $contentType", null, dataSpec, 2003, TYPE_OPEN)
}