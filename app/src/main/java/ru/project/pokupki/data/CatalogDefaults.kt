package ru.project.pokupki.data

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

fun mergeCatalog(extras: CatalogExtras): List<CatalogSection> {
    val builtin = CatalogDefaults.sections.map { it.first }
    val order = builtin.toMutableList()
    extras.sections.forEach { name ->
        if (order.none { it.equals(name, ignoreCase = true) }) order += name
    }
    val products = CatalogDefaults.sections.associate { (section, items) ->
        section.lowercase() to items.toMutableList()
    }.toMutableMap()
    extras.sections.forEach { name -> products.putIfAbsent(name.lowercase(), mutableListOf()) }
    extras.products.forEach { extra ->
        val key = extra.section.lowercase()
        val list = products.getOrPut(key) { mutableListOf() }
        if (order.none { it.equals(extra.section, ignoreCase = true) }) order += extra.section
        if (list.none { it.equals(extra.name, ignoreCase = true) }) list += extra.name
    }
    return order.map { name ->
        val id = slug(name)
        val items = products[name.lowercase()].orEmpty()
        val customSection = builtin.none { it.equals(name, ignoreCase = true) }
        CatalogSection(
            id = id,
            name = name,
            custom = customSection,
            products = items.map { item ->
                val customProduct = extras.products.any {
                    it.name.equals(item, ignoreCase = true) && it.section.equals(name, ignoreCase = true)
                }
                CatalogProduct(
                    id = "$id:${slug(item)}",
                    name = item,
                    sectionId = id,
                    custom = customProduct,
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
