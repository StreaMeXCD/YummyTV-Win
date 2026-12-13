package android.provider

import android.net.Uri

/**
 * Windows-версия MediaStore: «коллекции» — это папки пользователя (Загрузки, Изображения, Видео).
 * ContentResolver.insert создаёт в них файл и возвращает его `file:` Uri.
 */
object MediaStore {
    object MediaColumns {
        const val DISPLAY_NAME = "_display_name"
        const val MIME_TYPE = "mime_type"
        const val RELATIVE_PATH = "relative_path"
        const val IS_PENDING = "is_pending"
        const val SIZE = "_size"
        const val DATA = "_data"
    }

    object Downloads {
        @JvmField val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/external/downloads")
        const val DISPLAY_NAME = MediaColumns.DISPLAY_NAME
        const val MIME_TYPE = MediaColumns.MIME_TYPE
        const val RELATIVE_PATH = MediaColumns.RELATIVE_PATH
        const val IS_PENDING = MediaColumns.IS_PENDING

        @JvmStatic fun getContentUri(volume: String): Uri = EXTERNAL_CONTENT_URI
    }

    object Images {
        object Media {
            @JvmField val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/external/images/media")
            const val DATA = MediaColumns.DATA
            const val DISPLAY_NAME = MediaColumns.DISPLAY_NAME
            const val MIME_TYPE = MediaColumns.MIME_TYPE
            const val RELATIVE_PATH = MediaColumns.RELATIVE_PATH
            const val IS_PENDING = MediaColumns.IS_PENDING

            @JvmStatic fun getContentUri(volume: String): Uri = EXTERNAL_CONTENT_URI
        }
    }

    object Video {
        object Media {
            @JvmField val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/external/video/media")
            const val DISPLAY_NAME = MediaColumns.DISPLAY_NAME
            const val MIME_TYPE = MediaColumns.MIME_TYPE
            const val RELATIVE_PATH = MediaColumns.RELATIVE_PATH
            const val IS_PENDING = MediaColumns.IS_PENDING

            @JvmStatic fun getContentUri(volume: String): Uri = EXTERNAL_CONTENT_URI
        }
    }

    const val VOLUME_EXTERNAL_PRIMARY = "external_primary"
    const val VOLUME_EXTERNAL = "external"
}

object OpenableColumns {
    const val DISPLAY_NAME = "_display_name"
    const val SIZE = "_size"
}
