package ru.project.pokupki.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import ru.project.pokupki.data.CatalogProduct
import ru.project.pokupki.data.CatalogSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    sections: List<CatalogSection>,
    addedKeys: Set<String>,
    onBack: () -> Unit,
    onAdd: (CatalogProduct, String) -> Unit,
    onAddSection: (String) -> String?,
    onAddProduct: (String, String, String) -> String?,
    onRenameSection: (String, String) -> String?,
    onEditProduct: (String, String, String, String) -> String?,
    onRemoveSection: (String) -> String?,
    onRemoveProduct: (String, String) -> String?,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var folded by rememberSaveable { mutableStateOf("") }
    var sectionDialog by remember { mutableStateOf(false) }
    var productDialog by remember { mutableStateOf(false) }
    var editSection by remember { mutableStateOf<String?>(null) }
    var editProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    var editProductSection by remember { mutableStateOf("") }
    var dropSection by remember { mutableStateOf<String?>(null) }
    var dropProduct by remember { mutableStateOf<Pair<String, String>?>(null) }
    val visible = remember(sections, query) { filterCatalog(sections, query) }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Color.White,
        topBar = {
            TopAppBar(
                colors = pokupkiBarColors(),
                title = { Text("Каталог") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    singleLine = true,
                    label = { Text("Найти товар") },
                    colors = winterFieldColors(),
                )
                TextButton(
                    onClick = { sectionDialog = true },
                    modifier = Modifier.padding(horizontal = 8.dp),
                    colors = winterLinkColors(),
                ) {
                    Text("Добавить раздел")
                }
                TextButton(
                    onClick = { productDialog = true },
                    modifier = Modifier.padding(horizontal = 8.dp),
                    colors = winterLinkColors(),
                ) {
                    Text("Добавить товар")
                }
            }
            visible.forEach { section ->
                val open = !folded.split('\u0001').contains(section.id)
                item(key = "h-${section.id}") {
                    val tint = sectionColor(section.name)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = tint,
                                contentColor = NavyDeep,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                val ids = folded.split('\u0001').filter { it.isNotEmpty() }.toMutableSet()
                                if (!ids.add(section.id)) ids.remove(section.id)
                                folded = ids.joinToString("\u0001")
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (open) "▾" else "▸")
                            Text(
                                text = section.name,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f).padding(start = 8.dp),
                            )
                            Text(section.products.size.toString())
                        }
                        IconButton(onClick = { editSection = section.name }) {
                            Text("✎", color = Color.White)
                        }
                        IconButton(onClick = { dropSection = section.name }) {
                            Icon(Icons.Filled.Close, contentDescription = "Удалить раздел")
                        }
                    }
                }
                if (!open) return@forEach
                items(section.products, key = { it.id }) { product ->
                    val added = product.addedKey() in addedKeys
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { onAdd(product, section.name) },
                            modifier = Modifier.weight(1f),
                            colors = winterLinkColors(),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text(
                                "${product.name}, ${product.unit}",
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.weight(1f).padding(start = 8.dp).scrollingName(),
                            )
                            if (added) StrawberryMark()
                        }
                        IconButton(onClick = {
                            editProduct = product
                            editProductSection = section.name
                        }) {
                            Text("✎", color = Color.White)
                        }
                        IconButton(onClick = { dropProduct = product.name to section.name }) {
                            Icon(Icons.Filled.Close, contentDescription = "Удалить товар")
                        }
                    }
                }
            }
        }
    }
    if (sectionDialog) {
        NameDialog(
            title = "Новый раздел",
            label = "Название",
            onDismiss = { sectionDialog = false },
            onSave = { name ->
                val error = onAddSection(name)
                if (error == null) sectionDialog = false
                error
            },
        )
    }
    if (productDialog) {
        ProductDialog(
            sections = sections,
            onDismiss = { productDialog = false },
            onSave = { name, section, unit ->
                val error = onAddProduct(name, section, unit)
                if (error == null) productDialog = false
                error
            },
        )
    }
    val sectionToRename = editSection
    if (sectionToRename != null) {
        NameDialog(
            title = "Раздел",
            label = "Название",
            initial = sectionToRename,
            onDismiss = { editSection = null },
            onSave = { name ->
                val error = onRenameSection(sectionToRename, name)
                if (error == null) editSection = null
                error
            },
        )
    }
    val productToEdit = editProduct
    if (productToEdit != null) {
        ProductDialog(
            sections = sections,
            title = "Товар",
            initialName = productToEdit.name,
            initialSection = editProductSection,
            initialUnit = productToEdit.unit,
            sectionLocked = true,
            onDismiss = { editProduct = null },
            onSave = { name, section, unit ->
                val error = onEditProduct(section, productToEdit.name, name, unit)
                if (error == null) editProduct = null
                error
            },
        )
    }
    val sectionToDrop = dropSection
    if (sectionToDrop != null) {
        ConfirmDialog(
            title = "Удалить раздел?",
            text = "Раздел «$sectionToDrop» и товары в нём пропадут из каталога.",
            confirm = "Удалить",
            onDismiss = { dropSection = null },
            onConfirm = {
                onRemoveSection(sectionToDrop)
                dropSection = null
            },
        )
    }
    val productToDrop = dropProduct
    if (productToDrop != null) {
        ConfirmDialog(
            title = "Удалить товар?",
            text = "«${productToDrop.first}» исчезнет из каталога.",
            confirm = "Удалить",
            onDismiss = { dropProduct = null },
            onConfirm = {
                onRemoveProduct(productToDrop.first, productToDrop.second)
                dropProduct = null
            },
        )
    }
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onSave: (String) -> String?,
) {
    var name by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(label) }, singleLine = true)
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onSave(name) }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDialog(
    sections: List<CatalogSection>,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> String?,
    title: String = "Новый товар",
    initialName: String = "",
    initialSection: String = sections.firstOrNull()?.name.orEmpty(),
    initialUnit: String = "шт",
    sectionLocked: Boolean = false,
) {
    var name by remember { mutableStateOf(initialName) }
    var section by remember { mutableStateOf(initialSection) }
    var unit by remember { mutableStateOf(initialUnit) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(expanded = expanded && !sectionLocked, onExpandedChange = { if (!sectionLocked) expanded = it }) {
                    OutlinedTextField(
                        value = section,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !sectionLocked,
                        label = { Text("Раздел") },
                        trailingIcon = {
                            if (!sectionLocked) ExposedDropdownMenuDefaults.TrailingIcon(expanded)
                        },
                        modifier = Modifier.menuAnchor().fillMaxWidth().padding(top = 8.dp),
                    )
                    if (!sectionLocked) {
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            sections.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.name) },
                                    onClick = {
                                        section = item.name
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Единица измерения") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onSave(name, section, unit) }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun StrawberryMark() {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.50f, h * 0.30f)
            cubicTo(w * 0.96f, h * 0.46f, w * 0.84f, h * 0.96f, w * 0.50f, h * 0.98f)
            cubicTo(w * 0.16f, h * 0.96f, w * 0.04f, h * 0.46f, w * 0.50f, h * 0.30f)
            close()
        }
        drawPath(body, Color(0xFFE23D4A))
        drawCircle(Color(0xFF2E8B45), w * 0.14f, Offset(w * 0.34f, h * 0.26f))
        drawCircle(Color(0xFF43B35A), w * 0.15f, Offset(w * 0.50f, h * 0.16f))
        drawCircle(Color(0xFF2E8B45), w * 0.14f, Offset(w * 0.66f, h * 0.26f))
        listOf(
            Offset(w * 0.40f, h * 0.55f),
            Offset(w * 0.60f, h * 0.50f),
            Offset(w * 0.48f, h * 0.70f),
            Offset(w * 0.66f, h * 0.72f),
            Offset(w * 0.34f, h * 0.76f),
        ).forEach { seed ->
            drawCircle(Color(0xFFFFE08A), w * 0.035f, seed)
        }
    }
}

private fun CatalogProduct.addedKey(): String = "$sectionId|${name.lowercase()}"

private fun filterCatalog(sections: List<CatalogSection>, query: String): List<CatalogSection> {
    val needle = query.trim()
    if (needle.isBlank()) return sections
    return sections.mapNotNull { section ->
        if (section.name.contains(needle, ignoreCase = true)) section
        else {
            val products = section.products.filter { it.name.contains(needle, ignoreCase = true) }
            if (products.isEmpty()) null else section.copy(products = products)
        }
    }
}
