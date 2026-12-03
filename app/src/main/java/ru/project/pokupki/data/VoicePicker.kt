package ru.project.pokupki.data

data class VoiceOption(
    val word: String,
    val names: List<String>,
)

data class VoicePick(
    val added: List<CatalogProduct> = emptyList(),
    val unclear: List<VoiceOption> = emptyList(),
    val unknown: List<String> = emptyList(),
) {
    fun text(): String {
        val parts = mutableListOf<String>()
        if (added.isNotEmpty()) parts += "Добавлено: " + added.joinToString(", ") { it.name }
        unclear.forEach { option ->
            parts += "Уточните «${option.word}»: " + option.names.take(4).joinToString(", ")
        }
        if (unknown.isNotEmpty()) parts += "Не нашла: " + unknown.joinToString(", ")
        return parts.joinToString(". ").ifBlank { "Не нашла продукты" }
    }
}

object VoicePicker {
    private val skip = setOf(
        "и", "или", "а", "но", "еще", "ещё", "тоже", "пожалуйста", "добавь", "добавить", "добавьте",
        "купи", "купить", "нужно", "надо", "хочу", "дай", "мне", "кило", "кг", "литр", "литра",
        "литров", "штука", "штук", "штуки", "грамм", "граммов", "пачку", "пачка", "упаковку",
        "один", "одна", "два", "две", "три", "четыре", "пять",
    )

    fun pick(phrase: String, sections: List<CatalogSection>): VoicePick {
        val products = sections.flatMap { section -> section.products }
            .sortedByDescending { normalize(it.name).length }
        var hay = " ${normalize(phrase)} "
        val added = mutableListOf<CatalogProduct>()
        products.forEach { product ->
            val needle = " ${normalize(product.name)} "
            if (hay.contains(needle)) {
                added += product
                hay = hay.replace(needle, " ".repeat(needle.length))
            }
        }
        val unclear = mutableListOf<VoiceOption>()
        val unknown = mutableListOf<String>()
        hay.split(' ').map { it.trim() }.filter { it.isNotEmpty() }.forEach { word ->
            if (word in skip || word.length < 3 || word.all { it.isDigit() }) return@forEach
            val options = products.filter { product ->
                product !in added && sameStem(word, normalize(product.name).substringBefore(' '))
            }
            when {
                options.size == 1 -> added += options.first()
                options.size > 1 -> unclear += VoiceOption(word, options.map { it.name })
                else -> unknown += word
            }
        }
        val phraseOrder = normalize(phrase)
        added.sortBy { phraseOrder.indexOf(normalize(it.name).take(4)).let { index -> if (index < 0) Int.MAX_VALUE else index } }
        return VoicePick(added, unclear, unknown)
    }

    private fun sameStem(word: String, head: String): Boolean {
        if (head == word) return true
        val size = minOf(4, word.length, head.length)
        if (size < 3) return false
        return word.take(size) == head.take(size) && (word.length >= 4 || head.length >= 4)
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace('ё', 'е')
            .replace(Regex("[^a-zа-я0-9]+"), " ")
            .trim()
            .replace(Regex(" +"), " ")
}
