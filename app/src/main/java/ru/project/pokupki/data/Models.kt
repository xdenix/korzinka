package ru.project.pokupki.data

import kotlinx.serialization.Serializable

@Serializable
data class CatalogSection(
    val id: String,
    val name: String,
    val products: List<CatalogProduct>,
    val custom: Boolean = false,
)

@Serializable
data class CatalogProduct(
    val id: String,
    val name: String,
    val sectionId: String,
    val custom: Boolean = false,
    val unit: String = "шт",
)

@Serializable
data class BasketLine(
    val id: String,
    val name: String,
    val sectionId: String,
    val sectionName: String,
    val quantity: Int = 1,
    val unit: String = "шт",
    val checked: Boolean = false,
)

@Serializable
data class SharedLine(
    val name: String,
    val category: String,
    val quantity: Int = 1,
    val unit: String = "шт",
    val checked: Boolean = false,
)

@Serializable
data class SharedPayload(
    val v: Int = 1,
    val lines: List<SharedLine> = emptyList(),
)

@Serializable
data class CatalogExtras(
    val sections: List<String> = emptyList(),
    val products: List<ExtraProduct> = emptyList(),
    val hiddenSections: List<String> = emptyList(),
    val hiddenProducts: List<String> = emptyList(),
    val renamedSections: Map<String, String> = emptyMap(),
    val renamedProducts: Map<String, String> = emptyMap(),
    val units: Map<String, String> = emptyMap(),
    val movedProducts: Map<String, String> = emptyMap(),
)

@Serializable
data class ExtraProduct(
    val name: String,
    val section: String,
    val unit: String = "шт",
)

@Serializable
data class SavedList(
    val id: String,
    val title: String,
    val lines: List<BasketLine> = emptyList(),
)
