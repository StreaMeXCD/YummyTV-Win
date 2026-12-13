package su.afk.yummy.tv.desktop.shim

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Очередь всплывающих сообщений (android.widget.Toast) для Windows-окна. */
object DesktopToasts {

    data class Message(val text: String, val long: Boolean)

    private val _messages = MutableSharedFlow<Message>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val messages: SharedFlow<Message> = _messages

    fun show(text: String, long: Boolean = false) {
        if (text.isNotBlank()) _messages.tryEmit(Message(text, long))
    }
}
