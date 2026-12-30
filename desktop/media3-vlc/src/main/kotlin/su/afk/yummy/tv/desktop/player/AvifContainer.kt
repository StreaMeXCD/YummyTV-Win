package su.afk.yummy.tv.desktop.player

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Главная картинка AVIF: сжатый кадр AV1 и его параметры.
 *
 * VLC умеет AV1, но не контейнер AVIF, поэтому кадр достаём сами и отдаём ему в IVF.
 */
internal class AvifImage(
    val width: Int,
    val height: Int,
    /** Яркость 0..255 (`true`) или 16..235. */
    val fullRange: Boolean,
    /** Матрица цвета BT.709 (`true`) или BT.601. */
    val bt709: Boolean,
    private val frame: ByteArray,
) {
    /**
     * IVF с двумя одинаковыми кадрами: на единственном VLC доходит до конца файла раньше, чем
     * показывает картинку. Метки времени с единицы: ноль VLC считает отсутствием метки.
     */
    fun toIvf(): ByteArray {
        val out = ByteBuffer.allocate(IVF_HEADER + FRAMES * (IVF_FRAME_HEADER + frame.size)).order(ByteOrder.LITTLE_ENDIAN)
        out.put("DKIF".toByteArray()).putShort(0).putShort(IVF_HEADER.toShort()).put("AV01".toByteArray())
        out.putShort(width.toShort()).putShort(height.toShort()).putInt(FPS).putInt(1).putInt(FRAMES).putInt(0)
        repeat(FRAMES) { index -> out.putInt(frame.size).putLong(index + 1L).put(frame) }
        return out.array()
    }

    companion object {
        private const val IVF_HEADER = 32
        private const val IVF_FRAME_HEADER = 12
        private const val FRAMES = 2
        private const val FPS = 25
        private const val MAX_SIDE = 16_384

        /** `null`, если это не AVIF или главная картинка собрана из плиток (`grid`). */
        fun parse(bytes: ByteArray): AvifImage? = runCatching { Parser(bytes).parse() }.getOrNull()
    }

    private class Box(val type: String, val start: Int, val end: Int)

    private class Parser(private val bytes: ByteArray) {
        private val data = ByteBuffer.wrap(bytes)

        fun parse(): AvifImage? {
            val meta = boxes(0, bytes.size).firstOrNull { it.type == "meta" } ?: return null
            val parts = boxes(meta.start + 4, meta.end).associateBy { it.type }
            val primary = parts["pitm"]?.let { if (version(it) == 0) u16(it.start + 4) else data.getInt(it.start + 4) } ?: return null
            if (itemType(parts["iinf"] ?: return null, primary) != "av01") return null
            val frame = itemData(parts["iloc"] ?: return null, parts["idat"], primary) ?: return null

            val properties = properties(parts["iprp"] ?: return null, primary)
            val size = properties.firstOrNull { it.type == "ispe" } ?: return null
            val width = data.getInt(size.start + 4)
            val height = data.getInt(size.start + 8)
            if (width !in 1..MAX_SIDE || height !in 1..MAX_SIDE) return null
            val color = properties.firstOrNull { it.type == "colr" && fourCc(it.start) == "nclx" }
            return AvifImage(
                width = width,
                height = height,
                fullRange = color == null || bytes[color.start + 10].toInt() and 0x80 != 0,
                bt709 = color != null && u16(color.start + 8) == 1,
                frame = frame,
            )
        }

        private fun boxes(from: Int, to: Int): List<Box> = buildList {
            var at = from
            while (at + 8 <= to) {
                val size = u32(at)
                val header = if (size == 1L) 16 else 8
                val length = when (size) {
                    0L -> (to - at).toLong()
                    1L -> data.getLong(at + 8)
                    else -> size
                }
                if (length < header || at + length > to) break
                add(Box(fourCc(at + 4), at + header, (at + length).toInt()))
                at += length.toInt()
            }
        }

        private fun itemType(iinf: Box, id: Int): String? {
            val first = iinf.start + 4 + if (version(iinf) == 0) 2 else 4
            return boxes(first, iinf.end).firstNotNullOfOrNull { entry ->
                val wide = version(entry) >= 3
                val entryId = if (wide) data.getInt(entry.start + 4) else u16(entry.start + 4)
                fourCc(entry.start + if (wide) 10 else 8).takeIf { entryId == id }
            }
        }

        private fun properties(iprp: Box, id: Int): List<Box> {
            val children = boxes(iprp.start, iprp.end)
            val all = children.firstOrNull { it.type == "ipco" }?.let { boxes(it.start, it.end) }.orEmpty()
            val ipma = children.firstOrNull { it.type == "ipma" } ?: return emptyList()
            val wideId = version(ipma) >= 1
            val wideIndex = bytes[ipma.start + 3].toInt() and 1 != 0
            var at = ipma.start + 8
            repeat(data.getInt(ipma.start + 4)) {
                val itemId = if (wideId) data.getInt(at) else u16(at)
                at += if (wideId) 4 else 2
                val indexes = List(u8(at++)) {
                    if (wideIndex) (u16(at) and 0x7fff).also { at += 2 } else u8(at++) and 0x7f
                }
                if (itemId == id) return indexes.mapNotNull { all.getOrNull(it - 1) }
            }
            return emptyList()
        }

        private fun itemData(iloc: Box, idat: Box?, id: Int): ByteArray? {
            val version = version(iloc)
            val offsetSize = u8(iloc.start + 4) shr 4
            val lengthSize = u8(iloc.start + 4) and 15
            val baseSize = u8(iloc.start + 5) shr 4
            val indexSize = if (version > 0) u8(iloc.start + 5) and 15 else 0
            var at = iloc.start + 6
            fun next(size: Int): Long = when (size) {
                0 -> 0L
                2 -> u16(at).toLong()
                4 -> u32(at)
                else -> data.getLong(at)
            }.also { at += size }

            repeat(next(if (version < 2) 2 else 4).toInt()) {
                val itemId = next(if (version < 2) 2 else 4).toInt()
                val method = if (version > 0) next(2).toInt() and 15 else 0
                next(2) // data_reference_index
                val base = next(baseSize)
                val extents = List(next(2).toInt()) {
                    next(indexSize)
                    next(offsetSize) to next(lengthSize)
                }
                if (itemId != id) return@repeat
                val origin = when (method) {
                    0 -> 0
                    1 -> idat?.start ?: return null
                    else -> return null
                }
                return extents.map { (offset, length) ->
                    val from = Math.toIntExact(origin + base + offset)
                    bytes.copyOfRange(from, if (length == 0L) bytes.size else Math.addExact(from, Math.toIntExact(length)).also { require(it <= bytes.size) })
                }.reduce(ByteArray::plus)
            }
            return null
        }

        private fun version(box: Box) = u8(box.start)
        private fun u8(at: Int) = bytes[at].toInt() and 0xff
        private fun u16(at: Int) = data.getShort(at).toInt() and 0xffff
        private fun u32(at: Int) = data.getInt(at).toLong() and 0xffffffffL
        private fun fourCc(at: Int) = String(bytes, at, 4, Charsets.ISO_8859_1)
    }
}
