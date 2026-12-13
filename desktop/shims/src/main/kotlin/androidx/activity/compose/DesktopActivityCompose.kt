package androidx.activity.compose

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/** Метрика «первый кадр готов» для Android-профилировщика; на Windows не нужна. */
@Composable
fun ReportDrawnWhen(predicate: () -> Boolean) = Unit

@Composable
fun ReportDrawn() = Unit

/**
 * Windows-версия rememberLauncherForActivityResult: контракт исполняется на месте
 * (диалог выбора файла Windows, разрешения выдаются сразу), результат приходит в [onResult].
 */
@Composable
fun <I, O> rememberLauncherForActivityResult(
    contract: ActivityResultContract<I, O>,
    onResult: (O) -> Unit,
): ActivityResultLauncher<I> {
    val currentOnResult = rememberUpdatedState(onResult)
    return remember(contract) {
        object : ActivityResultLauncher<I>() {
            override fun launch(input: I) {
                contract.launchOnDesktop(input) { currentOnResult.value(it) }
            }

            override val contract: ActivityResultContract<I, *> get() = contract
        }
    }
}
