package androidx.media3.session

import androidx.media3.common.Player

/**
 * На Android интерфейс подключается к плееру в MediaSessionService через MediaController.
 * В Windows-версии сервиса нет: контроллер и есть плеер (su.afk.yummy.tv.desktop.player.VlcPlayer).
 */
abstract class MediaController : Player