package androidx.core.content

import android.content.Context
import android.net.Uri
import java.io.File

/** Windows-версия FileProvider: файлы и так доступны по `file:` Uri. */
open class FileProvider {
    companion object {
        @JvmStatic
        fun getUriForFile(context: Context, authority: String, file: File): Uri = Uri.fromFile(file)
    }
}
