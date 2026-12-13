package androidx.activity.result.contract

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResult
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

/**
 * Windows-версия ActivityResultContract. Вместо Activity контракт сам выполняет действие
 * в [launchOnDesktop]: открывает системный диалог выбора файла или сразу «выдаёт» разрешение.
 */
abstract class ActivityResultContract<I, O> {
    open fun createIntent(context: Context, input: I): Intent = Intent()

    open fun parseResult(resultCode: Int, intent: Intent?): O = throw UnsupportedOperationException()

    /** Выполнить контракт на Windows; [deliver] вызывается в UI-потоке. */
    abstract fun launchOnDesktop(input: I, deliver: (O) -> Unit)
}

object ActivityResultContracts {

    class OpenDocument : ActivityResultContract<Array<String>, Uri?>() {
        override fun launchOnDesktop(input: Array<String>, deliver: (Uri?) -> Unit) =
            DesktopFileDialogs.open(save = false, suggestedName = null) { deliver(it?.let(Uri::fromFile)) }
    }

    class GetContent : ActivityResultContract<String, Uri?>() {
        override fun launchOnDesktop(input: String, deliver: (Uri?) -> Unit) =
            DesktopFileDialogs.open(save = false, suggestedName = null) { deliver(it?.let(Uri::fromFile)) }
    }

    open class CreateDocument(private val mimeType: String = "*/*") : ActivityResultContract<String, Uri?>() {
        override fun launchOnDesktop(input: String, deliver: (Uri?) -> Unit) =
            DesktopFileDialogs.open(save = true, suggestedName = input) { deliver(it?.let(Uri::fromFile)) }
    }

    class OpenDocumentTree : ActivityResultContract<Uri?, Uri?>() {
        override fun launchOnDesktop(input: Uri?, deliver: (Uri?) -> Unit) =
            DesktopFileDialogs.chooseDirectory { deliver(it?.let(Uri::fromFile)) }
    }

    class RequestPermission : ActivityResultContract<String, Boolean>() {
        override fun launchOnDesktop(input: String, deliver: (Boolean) -> Unit) = deliver(true)
    }

    class RequestMultiplePermissions : ActivityResultContract<Array<String>, Map<String, Boolean>>() {
        override fun launchOnDesktop(input: Array<String>, deliver: (Map<String, Boolean>) -> Unit) =
            deliver(input.associateWith { true })
    }

    class StartActivityForResult : ActivityResultContract<Intent, ActivityResult>() {
        override fun launchOnDesktop(input: Intent, deliver: (ActivityResult) -> Unit) {
            runCatching { android.content.DesktopApplicationContext.startActivity(input) }
            deliver(ActivityResult(RESULT_CANCELED, null))
        }
    }

    const val RESULT_OK = -1
    const val RESULT_CANCELED = 0
}

/** Системные диалоги выбора файла/папки. */
object DesktopFileDialogs {

    fun open(save: Boolean, suggestedName: String?, onResult: (File?) -> Unit) {
        SwingUtilities.invokeLater {
            val dialog = FileDialog(null as Frame?, "", if (save) FileDialog.SAVE else FileDialog.LOAD)
            if (suggestedName != null) dialog.file = suggestedName
            dialog.isVisible = true
            val file = dialog.file?.let { File(dialog.directory, it) }
            onResult(file)
        }
    }

    fun chooseDirectory(onResult: (File?) -> Unit) {
        SwingUtilities.invokeLater {
            val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.DIRECTORIES_ONLY }
            val result = chooser.showOpenDialog(null)
            onResult(if (result == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null)
        }
    }
}
