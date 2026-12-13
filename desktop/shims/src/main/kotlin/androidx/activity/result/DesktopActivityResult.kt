package androidx.activity.result

import androidx.activity.result.contract.ActivityResultContract

abstract class ActivityResultLauncher<I> {
    abstract fun launch(input: I)
    fun launch(input: I, options: Any?) = launch(input)
    open fun unregister() = Unit
    abstract val contract: ActivityResultContract<I, *>
}

@JvmName("launchUnit")
fun ActivityResultLauncher<Unit>.launch() = launch(Unit)

@JvmName("launchVoid")
fun ActivityResultLauncher<Void?>.launch() = launch(null)

/** Результат StartActivityForResult; на Windows всегда «отменено». */
class ActivityResult(val resultCode: Int, val data: android.content.Intent?)

interface ActivityResultCaller
