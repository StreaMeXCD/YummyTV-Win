package android.content

import android.net.Uri
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

/** Windows-версия ClipData: только текст. */
class ClipData private constructor(val label: CharSequence?, val text: CharSequence?) {
    val itemCount: Int get() = if (text == null) 0 else 1
    fun getItemAt(index: Int): Item = Item(text)

    class Item(val text: CharSequence?)

    companion object {
        @JvmStatic
        fun newPlainText(label: CharSequence?, text: CharSequence?): ClipData = ClipData(label, text)
    }
}

/** Windows-версия ClipboardManager поверх системного буфера обмена. */
object ClipboardManager {
    fun setPrimaryClip(clip: ClipData) {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(clip.text?.toString().orEmpty()), null)
    }

    val primaryClip: ClipData?
        get() = runCatching {
            val text = Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as? String
            text?.let { ClipData.newPlainText(null, it) }
        }.getOrNull()

    fun hasPrimaryClip(): Boolean = primaryClip != null
}

/**
 * Windows-версия ContentResolver: Uri выбранных файлов на Windows — обычные `file:` ссылки
 * (см. rememberLauncherForActivityResult), поэтому чтение и запись — это работа с файлами.
 */
object ContentResolver {
    fun openInputStream(uri: Uri): InputStream? = file(uri)?.takeIf { it.isFile }?.let(::FileInputStream)

    fun openOutputStream(uri: Uri): OutputStream? = file(uri)?.let { f ->
        f.parentFile?.mkdirs()
        FileOutputStream(f)
    }

    fun openOutputStream(uri: Uri, mode: String): OutputStream? = file(uri)?.let { f ->
        f.parentFile?.mkdirs()
        FileOutputStream(f, mode.contains('a'))
    }

    fun getType(uri: Uri): String? = file(uri)?.let { java.nio.file.Files.probeContentType(it.toPath()) }

    fun takePersistableUriPermission(uri: Uri, flags: Int) = Unit

    /**
     * Создать файл в «коллекции» MediaStore (папке пользователя). Имя берётся из DISPLAY_NAME,
     * подпапка — из RELATIVE_PATH; при совпадении имён добавляется « (2)», « (3)»…
     */
    fun insert(collection: Uri, values: ContentValues?): Uri? {
        val name = values?.getAsString(android.provider.MediaStore.MediaColumns.DISPLAY_NAME) ?: return null
        val relative = values.getAsString(android.provider.MediaStore.MediaColumns.RELATIVE_PATH)
            ?: when {
                collection.toString().contains("/images/") -> android.os.Environment.DIRECTORY_PICTURES
                collection.toString().contains("/video/") -> android.os.Environment.DIRECTORY_MOVIES
                else -> android.os.Environment.DIRECTORY_DOWNLOADS
            }
        val dir = android.os.Environment.userDir(relative).apply { mkdirs() }
        var target = dir.resolve(name)
        var n = 2
        while (target.exists()) {
            target = dir.resolve("${name.substringBeforeLast('.')} ($n)" + name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" })
            n++
        }
        target.createNewFile()
        return Uri.fromFile(target)
    }

    fun update(uri: Uri, values: ContentValues?, where: String?, args: Array<String>?): Int = 1

    fun delete(uri: Uri, where: String?, args: Array<String>?): Int = if (file(uri)?.delete() == true) 1 else 0

    fun file(uri: Uri): File? = when (uri.scheme) {
        "file" -> runCatching { File(java.net.URI(uri.toString())) }.getOrNull()
        null -> File(uri.toString())
        else -> null
    }
}

/** Windows-заглушки для кода, который ищет Activity через ContextWrapper. */
open class ContextWrapper(val baseContext: Context) : Context()

class IntentFilter(vararg val actions: String)

abstract class BroadcastReceiver {
    abstract fun onReceive(context: Context, intent: Intent)
}
