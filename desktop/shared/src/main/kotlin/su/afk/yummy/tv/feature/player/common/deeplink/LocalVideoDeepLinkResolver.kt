package su.afk.yummy.tv.feature.player.common.deeplink

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.deeplink.api.DeepLinkReference
import su.afk.yummy.tv.core.deeplink.api.DeepLinkResolver
import javax.inject.Inject

/** Windows-версия: открытие локальных видео через «Открыть с помощью» Android не поддерживается. */
internal class LocalVideoDeepLinkResolver @Inject constructor() : DeepLinkResolver {
    override fun resolve(link: DeepLinkReference): NavKey? = null
}