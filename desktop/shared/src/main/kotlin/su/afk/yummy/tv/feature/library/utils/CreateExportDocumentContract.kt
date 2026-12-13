package su.afk.yummy.tv.feature.library.utils

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.DesktopFileDialogs
import su.afk.yummy.tv.feature.library.model.CreateExportDocumentRequest

/** Windows-версия: «Сохранить как» с предложенным именем файла экспорта. */
class CreateExportDocumentContract : ActivityResultContract<CreateExportDocumentRequest, Uri?>() {
    override fun launchOnDesktop(input: CreateExportDocumentRequest, deliver: (Uri?) -> Unit) =
        DesktopFileDialogs.open(save = true, suggestedName = input.fileName) { deliver(it?.let(Uri::fromFile)) }
}

/** MIME-типы для выбора файла импорта (на Windows фильтр не используется). */
val IMPORT_LIST_DOCUMENT_MIME_TYPES: Array<String> = arrayOf("*/*")
