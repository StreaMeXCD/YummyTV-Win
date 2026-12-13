package su.afk.yummy.tv.desktop.shim

/** Действия окна Windows-приложения, которые вызываются из общего UI (через патчи). */
object DesktopAppHooks {
    /** Telegram-канал Windows-версии: новые установщики и новости. */
    const val UPDATES_URL = "https://t.me/+pwOoxQ5IpCkzYjgy"

    /** Открыть окно «О программе» (авторы Windows-версии, NOTICE, лицензия). */
    var showAbout: () -> Unit = {}

    /** Переключить полноэкранный режим окна (F11). */
    var toggleFullscreen: () -> Unit = {}

    /** Пауза/продолжение текущего плеера (регистрирует экран плеера, нужно окну «картинка в картинке»). */
    var playPause: () -> Unit = {}

    /** Играет ли сейчас плеер (точнее, просил ли пользователь воспроизведение). */
    var isPlaying: () -> Boolean = { false }

    /** Открыт ли экран плеера (клавиша P включает «картинку в картинке» только в плеере). */
    @Volatile var playerOpen: Boolean = false
}
