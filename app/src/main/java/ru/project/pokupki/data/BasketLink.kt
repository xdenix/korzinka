package ru.project.pokupki.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

object BasketLink {
    const val PREFIX = "https://xdenix.github.io/korzinka/b/"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val token = Regex("""(?:pokupki://basket\?d=|https://xdenix\.github\.io/korzinka/b/)([A-Za-z0-9_-]+)""")
    private const val RS = '\u001e'
    private const val US = '\u001f'

    fun encode(lines: List<SharedLine>): String {
        val sections = LinkedHashSet<String>()
        val clean = lines.mapNotNull { line ->
            val name = line.name.trim().replace(RS, ' ').replace(US, ' ')
            if (name.isBlank()) return@mapNotNull null
            val category = line.category.trim().ifBlank { "Прочее" }.replace(RS, ' ').replace(US, ' ')
            sections += category
            line.copy(
                name = name,
                category = category,
                quantity = line.quantity.coerceIn(1, 99),
                unit = line.unit.trim().ifBlank { "шт" }.take(12),
            )
        }
        val order = sections.toList()
        val plain = buildString {
            append('2')
            order.forEach { append(RS).append(it) }
            clean.forEach { line ->
                append(US).append(line.name).append(RS).append(order.indexOf(line.category))
                if (line.quantity != 1 || line.unit != "шт" || line.checked) {
                    append(RS).append(line.quantity)
                    if (line.unit != "шт" || line.checked) {
                        append(RS).append(line.unit)
                        if (line.checked) append(RS).append('1')
                    }
                }
            }
        }.toByteArray(Charsets.UTF_8)
        val packed = gzip(plain).let { zipped -> if (zipped.size < plain.size) zipped else plain }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(packed)
    }

    fun contains(text: String?): Boolean = !text.isNullOrBlank() && token.containsMatchIn(text)

    fun decode(text: String): List<SharedLine> {
        val body = token.find(text)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("В ссылке нет корзины")
        val packed = try {
            Base64.getUrlDecoder().decode(body)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("Ссылка повреждена")
        }
        val payload = if (isGzip(packed)) ungzip(packed) else packed.toString(Charsets.UTF_8)
        val lines = if (payload.startsWith("{")) decodeJson(payload) else decodeCompact(payload)
        return lines.map { line ->
            line.copy(
                name = line.name.trim(),
                category = line.category.trim().ifBlank { "Прочее" },
                quantity = line.quantity.coerceIn(1, 99),
                unit = line.unit.trim().ifBlank { "шт" }.take(12),
            )
        }.filter { it.name.isNotBlank() }
    }

    private fun decodeJson(payload: String): List<SharedLine> {
        val parsed = try {
            json.decodeFromString(SharedPayload.serializer(), payload)
        } catch (error: SerializationException) {
            throw IllegalArgumentException("Ссылка повреждена")
        }
        if (parsed.v != 1) throw IllegalArgumentException("Эта ссылка из более новой версии")
        return parsed.lines
    }

    private fun decodeCompact(payload: String): List<SharedLine> {
        if (!payload.startsWith("2")) throw IllegalArgumentException("Ссылка повреждена")
        val chunks = payload.split(US)
        val sections = chunks.first().split(RS).drop(1)
        return chunks.drop(1).map { chunk ->
            val part = chunk.split(RS)
            val index = part.getOrNull(1)?.toIntOrNull() ?: 0
            SharedLine(
                name = part.getOrElse(0) { "" },
                category = sections.getOrElse(index) { "Прочее" },
                quantity = part.getOrNull(2)?.toIntOrNull() ?: 1,
                unit = part.getOrNull(3)?.ifBlank { "шт" } ?: "шт",
                checked = part.getOrNull(4) == "1",
            )
        }
    }

    private fun gzip(raw: ByteArray): ByteArray = ByteArrayOutputStream().use { output ->
        GZIPOutputStream(output).use { gzip -> gzip.write(raw) }
        output.toByteArray()
    }

    private fun ungzip(raw: ByteArray): String = try {
        GZIPInputStream(ByteArrayInputStream(raw)).use { gzip -> gzip.readBytes().toString(Charsets.UTF_8) }
    } catch (error: Exception) {
        throw IllegalArgumentException("Ссылка повреждена")
    }

    private fun isGzip(raw: ByteArray): Boolean =
        raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()
}
