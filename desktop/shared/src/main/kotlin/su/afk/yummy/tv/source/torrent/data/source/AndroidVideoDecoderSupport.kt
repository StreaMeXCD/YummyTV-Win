package su.afk.yummy.tv.source.torrent.data.source

import javax.inject.Inject
import javax.inject.Singleton

/** Windows-версия: видео играет VLC, который декодирует HEVC Main10 программно. */
@Singleton
internal class AndroidVideoDecoderSupport @Inject constructor() : VideoDecoderSupport {
    override fun supportsHevcMain10(): Boolean = true
}