package ru.project.pokupki.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ru.project.pokupki.data.BasketLine
import ru.project.pokupki.data.capitalizeItemName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateScreen(
    lines: List<BasketLine>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onLoad: () -> Unit,
    onQuantity: (String, Int) -> Unit,
    onUnit: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Color.White,
        topBar = {
            TopAppBar(
                colors = pokupkiBarColors(),
                title = { Text("Шаблон списка") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Шаблон сохраняется сам. Загрузка добавляет в текущий список товары, которых там ещё нет.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep),
            ) { Text("Добавить из каталога") }
            if (lines.isNotEmpty()) {
                Button(
                    onClick = onLoad,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = NavyDeep),
                ) { Text("Загрузить в текущий список") }
            }
            if (lines.isEmpty()) {
                Text("Шаблон пуст.", modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(lines, key = { it.id }) { line ->
                        TemplateRow(line, onQuantity, onUnit, onRemove)
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateRow(
    line: BasketLine,
    onQuantity: (String, Int) -> Unit,
    onUnit: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = capitalizeItemName(line.name),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f).scrollingName(),
        )
        TextButton(
            onClick = { onUnit(line.id) },
            colors = winterLinkColors(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
        ) { Text("— ${line.quantity} ${line.unit}", maxLines = 1) }
        IconButton(onClick = { onQuantity(line.id, line.quantity - 1) }) {
            Text("−")
        }
        IconButton(onClick = { onQuantity(line.id, line.quantity + 1) }, enabled = line.quantity < 99) {
            Text("+")
        }
        IconButton(onClick = { onRemove(line.id) }) {
            Icon(Icons.Filled.Close, contentDescription = "Убрать из шаблона")
        }
    }
}
