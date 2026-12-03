package ru.project.pokupki.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

object BasketLink {
    const val PREFIX = "pokupki://basket?d="
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val token = Regex("""pokupki://basket\?d=([A-Za-z0-9_-]+)""")

    fun encode(lines: List<SharedLine>): String {
        val payload = json.encodeToString(SharedPayload.serializer(), SharedPayload(lines = lines))
        val raw = ByteArrayOutputStream().use { output ->
            GZIPOutputStream(output).use { gzip -> gzip.write(payload.toByteArray(Charsets.UTF_8)) }
            output.toByteArray()
        }
        val body = Base64.getUrlEncoder().withoutPadding().encodeToString(raw)
        return PREFIX + body
    }

    fun decode(text: String): List<SharedLine> {
        val token = token.find(text)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("В ссылке нет корзины")
        val compressed = try {
            Base64.getUrlDecoder().decode(token)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("Ссылка повреждена")
        }
        val payloadText = try {
            GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
                gzip.readBytes().toString(Charsets.UTF_8)
            }
        } catch (error: Exception) {
            throw IllegalArgumentException("Ссылка повреждена")
        }
        val payload = try {
            json.decodeFromString(SharedPayload.serializer(), payloadText)
        } catch (error: SerializationException) {
            throw IllegalArgumentException("Ссылка повреждена")
        }
        if (payload.v != 1) throw IllegalArgumentException("Эта ссылка из более новой версии")
        return payload.lines.map { line ->
            line.copy(
                name = line.name.trim(),
                category = line.category.trim().ifBlank { "Прочее" },
                quantity = line.quantity.coerceIn(1, 99),
                unit = line.unit.trim().ifBlank { "шт" }.take(12),
            )
        }.filter { it.name.isNotBlank() }
    }
}
