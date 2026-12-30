package ru.project.pokupki.data

import java.util.Locale

object CatalogDefaults {
    val sections: List<Pair<String, List<String>>> = listOf(
        "Овощи, фрукты, зелень" to listOf(
            "Картофель", "Морковь", "Лук", "Чеснок", "Капуста", "Свёкла", "Огурцы", "Помидоры",
            "Перец", "Кабачки", "Баклажаны", "Тыква", "Брокколи", "Цветная капуста", "Салат",
            "Зелень", "Яблоки", "Бананы", "Апельсины", "Мандарины", "Лимоны", "Груши", "Виноград",
            "Ягоды", "Грибы", "Авокадо",
        ),
        "Хлеб и выпечка" to listOf(
            "Хлеб белый", "Хлеб чёрный", "Батон", "Багет", "Лаваш", "Лепёшка", "Булочки", "Сушки",
            "Баранки", "Хлебцы",
        ),
        "Молочное и яйца" to listOf(
            "Молоко", "Кефир", "Ряженка", "Сметана", "Творог", "Йогурт", "Сыр", "Масло сливочное",
            "Сливки", "Яйца",
        ),
        "Мясо, птица, рыба" to listOf(
            "Курица", "Индейка", "Говядина", "Свинина", "Фарш", "Колбаса", "Сосиски", "Ветчина",
            "Бекон", "Пельмени", "Рыба", "Сельдь", "Креветки", "Консервы рыбные",
        ),
        "Бакалея и консервы" to listOf(
            "Гречка", "Рис", "Овсянка", "Пшено", "Перловка", "Макароны", "Мука", "Сахар", "Соль",
            "Масло подсолнечное", "Масло оливковое", "Уксус", "Томатная паста",
            "Консервированные помидоры", "Горошек", "Кукуруза", "Фасоль", "Тушёнка", "Соусы",
            "Майонез", "Кетчуп", "Специи", "Лавровый лист",
        ),
        "Заморозка" to listOf(
            "Овощная смесь", "Ягоды замороженные", "Мороженое", "Пельмени замороженные",
            "Рыба замороженная", "Тесто", "Картофель фри", "Пицца",
        ),
        "Напитки" to listOf(
            "Вода", "Сок", "Морс", "Газировка", "Квас", "Сок томатный",
        ),
        "Чай, кофе, сладкое" to listOf(
            "Чай", "Кофе", "Какао", "Печенье", "Пряники", "Вафли", "Конфеты", "Шоколад", "Зефир",
            "Халва", "Варенье", "Мёд", "Торт", "Пирожное",
        ),
        "Бытовая химия" to listOf(
            "Средство для посуды", "Порошок", "Гель для стирки", "Кондиционер для белья", "Губки",
            "Тряпки", "Мешки для мусора", "Средство для пола", "Средство для стёкол", "Освежитель",
            "Фольга", "Пищевая плёнка", "Пакеты", "Бумажные полотенца",
        ),
        "Гигиена" to listOf(
            "Туалетная бумага", "Зубная паста", "Зубная щётка", "Мыло", "Гель для душа", "Шампунь",
            "Бальзам", "Дезодорант", "Прокладки", "Ватные диски", "Салфетки", "Крем",
        ),
        "Детское" to listOf(
            "Подгузники", "Детское питание", "Детское пюре", "Смесь", "Влажные салфетки",
            "Детский шампунь",
        ),
        "Для дома" to listOf(
            "Лампочки", "Батарейки", "Спички", "Свечи", "Клей", "Губка для обуви",
        ),
        "Прочее" to listOf(
            "Корм для животных", "Наполнитель",
        ),
    )

    fun builtin(): List<CatalogSection> = mergeCatalog(CatalogExtras())
}

fun catalogKey(section: String, name: String): String =
    "${section.trim().lowercase()}|${name.trim().lowercase()}"

fun mergeCatalog(extras: CatalogExtras): List<CatalogSection> {
    val builtin = CatalogDefaults.sections.map { it.first }
    val hiddenSections = extras.hiddenSections.map { it.lowercase() }.toSet()
    val hiddenProducts = extras.hiddenProducts.map { it.lowercase() }.toSet()
    val order = builtin.toMutableList()
    extras.sections.forEach { name ->
        if (order.none { it.equals(name, ignoreCase = true) }) order += name
    }
    val products = CatalogDefaults.sections.associate { (section, items) ->
        section.lowercase() to items.toMutableList()
    }.toMutableMap()
    extras.sections.forEach { name -> products.putIfAbsent(name.lowercase(), mutableListOf()) }
    extras.products.forEach { extra ->
        val attached = extras.renamedSections.entries
            .firstOrNull { it.value.equals(extra.section, ignoreCase = true) }?.key
            ?: extra.section
        val key = attached.lowercase()
        val list = products.getOrPut(key) { mutableListOf() }
        if (order.none { it.equals(extra.section, ignoreCase = true) || it.lowercase() == key }) {
            order += extra.section
        }
        if (list.none { it.equals(extra.name, ignoreCase = true) }) list += extra.name
    }
    return order.mapNotNull { original ->
        if (original.lowercase() in hiddenSections) return@mapNotNull null
        val displaySection = extras.renamedSections[original.lowercase()] ?: original
        val id = slug(original)
        val items = products[original.lowercase()].orEmpty()
        val customSection = builtin.none { it.equals(original, ignoreCase = true) }
        CatalogSection(
            id = id,
            name = displaySection,
            custom = customSection,
            products = items.mapNotNull { originalItem ->
                val pkey = catalogKey(original, originalItem)
                if (pkey in hiddenProducts) return@mapNotNull null
                val displayItem = extras.renamedProducts[pkey] ?: originalItem
                val extra = extras.products.firstOrNull {
                    it.name.equals(originalItem, ignoreCase = true) &&
                        (it.section.equals(original, ignoreCase = true) || it.section.equals(displaySection, ignoreCase = true))
                }
                val unit = extras.units[pkey] ?: extra?.unit?.ifBlank { null } ?: "шт"
                CatalogProduct(
                    id = "$id:${slug(originalItem)}",
                    name = capitalizeItemName(displayItem),
                    sectionId = id,
                    custom = extra != null,
                    unit = unit,
                )
            },
        )
    }
}

fun findProduct(name: String, sections: List<CatalogSection>): Pair<CatalogSection, CatalogProduct>? {
    val clean = name.trim()
    if (clean.isBlank()) return null
    return sections.asSequence()
        .flatMap { section -> section.products.map { section to it } }
        .firstOrNull { it.second.name.equals(clean, ignoreCase = true) }
}

fun slug(value: String): String =
    value.trim().lowercase()
        .replace('ё', 'е')
        .replace(Regex("[^a-zа-я0-9]+"), "-")
        .trim('-')
        .ifBlank { "item" }

private val itemLocale = Locale.forLanguageTag("ru")

fun capitalizeItemName(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return clean
    return clean.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(itemLocale) else ch.toString()
    }
}
