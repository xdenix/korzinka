package ru.project.pokupki.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.project.pokupki.data.BasketLine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasketScreen(
    lines: List<BasketLine>,
    sectionOrder: List<String>,
    onOpenCatalog: () -> Unit,
    onShare: () -> Unit,
    onChecked: (String, Boolean) -> Unit,
    onQuantity: (String, Int) -> Unit,
    onUnit: (String) -> Unit,
    onRemove: (String) -> Unit,
    onSaveList: () -> Unit,
    onOpenSaved: () -> Unit,
) {
    val order = sectionOrder.withIndex().associate { it.value.lowercase() to it.index }
    val grouped = lines
        .groupBy { it.sectionName }
        .entries
        .sortedBy { order[it.key.lowercase()] ?: Int.MAX_VALUE }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = pokupkiBarColors(),
                title = { Text("Корзина") },
                actions = {
                    TextButton(onClick = onOpenSaved) { Text("Списки", color = Color.White) }
                    IconButton(onClick = onShare, enabled = lines.isNotEmpty()) {
                        Icon(Icons.Filled.Share, contentDescription = "Поделиться")
                    }
                    IconButton(onClick = onOpenCatalog) {
                        Icon(Icons.Filled.Add, contentDescription = "Каталог")
                    }
                },
            )
        },
    ) { padding ->
        if (lines.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Корзина пуста.")
                Text("Добавьте товары из каталога, а купленное вычёркивайте.")
                Button(
                    onClick = onOpenCatalog,
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep),
                ) { Text("Открыть каталог") }
                TextButton(onClick = onOpenSaved) { Text("Сохранённые списки") }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                item {
                    TextButton(onClick = onSaveList, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text("Сохранить список")
                    }
                }
                grouped.forEach { (section, sectionLines) ->
                    item(key = "h-$section") {
                        Text(
                            text = section,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    val sorted = sectionLines.sortedWith(compareBy({ it.checked }, { it.name }))
                    items(sorted, key = { it.id }) { line ->
                        BasketRow(line, onChecked, onQuantity, onUnit, onRemove)
                    }
                }
            }
        }
    }
}

@Composable
private fun BasketRow(
    line: BasketLine,
    onChecked: (String, Boolean) -> Unit,
    onQuantity: (String, Int) -> Unit,
    onUnit: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val color = if (line.checked) Color(0xFF8A8F88) else Color(0xFF1C1C1C)
    val decoration = if (line.checked) TextDecoration.LineThrough else TextDecoration.None
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = line.checked, onCheckedChange = { onChecked(line.id, it) })
        Column(modifier = Modifier.weight(1f)) {
            Text(line.name, color = color, textDecoration = decoration)
            TextButton(onClick = { onUnit(line.id) }) {
                Text("${line.quantity} ${line.unit}", color = color)
            }
        }
        IconButton(onClick = { onQuantity(line.id, line.quantity - 1) }, enabled = line.quantity > 1) {
            Text("−")
        }
        IconButton(onClick = { onQuantity(line.id, line.quantity + 1) }) {
            Text("+")
        }
        IconButton(onClick = { onRemove(line.id) }) {
            Icon(Icons.Filled.Close, contentDescription = "Убрать")
        }
    }
}
