package ru.project.pokupki.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ru.project.pokupki.data.SavedList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedListsScreen(
    lists: List<SavedList>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Color.White,
        topBar = {
            androidx.compose.material3.TopAppBar(
                colors = pokupkiBarColors(),
                title = { Text("Сохранённые списки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        if (lists.isEmpty()) {
            Text(
                "Пока нет сохранённых списков. Сохраните корзину, чтобы открыть её в один тап.",
                modifier = Modifier.padding(padding).padding(24.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(lists, key = { it.id }) { list ->
                    ListItem(
                        headlineContent = { Text(list.title) },
                        supportingContent = { Text("Товаров: ${list.lines.size}") },
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(list.id) },
                        trailingContent = {
                            IconButton(onClick = { onDelete(list.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Удалить")
                            }
                        },
                    )
                    androidx.compose.material3.TextButton(
                        onClick = { onOpen(list.id) },
                        modifier = Modifier.padding(start = 8.dp),
                        colors = winterLinkColors(),
                    ) { Text("Открыть") }
                }
            }
        }
    }
}
