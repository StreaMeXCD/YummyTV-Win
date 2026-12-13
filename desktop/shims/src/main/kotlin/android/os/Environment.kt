package android.os

import java.io.File

/** Windows-версия android.os.Environment: стандартные папки пользователя. */
object Environment {
    const val DIRECTORY_DOWNLOADS = "Downloads"
    const val DIRECTORY_PICTURES = "Pictures"
    const val DIRECTORY_MOVIES = "Videos"
    const val DIRECTORY_DOCUMENTS = "Documents"
    const val MEDIA_MOUNTED = "mounted"

    @JvmStatic
    fun getExternalStoragePublicDirectory(type: String): File = userDir(type)

    @JvmStatic
    fun getExternalStorageDirectory(): File = File(System.getProperty("user.home"))

    @JvmStatic
    fun getExternalStorageState(): String = MEDIA_MOUNTED

    @JvmStatic
    fun getDataDirectory(): File = android.content.DesktopAppInfo.dataDir

    /** Папка пользователя Windows по Android-имени («Downloads», «Pictures/YummyTV» и т.п.). */
    @JvmStatic
    fun userDir(relative: String): File {
        val home = File(System.getProperty("user.home"))
        val parts = relative.trim('/').split('/')
        val base = when (parts.first()) {
            DIRECTORY_DOWNLOADS -> home.resolve("Downloads")
            DIRECTORY_PICTURES -> home.resolve("Pictures")
            "Movies", DIRECTORY_MOVIES -> home.resolve("Videos")
            DIRECTORY_DOCUMENTS -> home.resolve("Documents")
            else -> home.resolve("Downloads").resolve(parts.first())
        }
        return parts.drop(1).fold(base) { dir, part -> dir.resolve(part) }
    }
}
