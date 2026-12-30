package ru.project.pokupki.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.project.pokupki.R
import ru.project.pokupki.data.BasketLine
import ru.project.pokupki.data.capitalizeItemName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasketScreen(
    lines: List<BasketLine>,
    sectionOrder: List<String>,
    listTitle: String,
    onBack: () -> Unit,
    onCreateList: () -> Unit,
    onOpenCatalog: () -> Unit,
    onShare: () -> Unit,
    onChecked: (String, Boolean) -> Unit,
    onQuantity: (String, Int) -> Unit,
    onUnit: (String) -> Unit,
    onRemove: (String) -> Unit,
    onSaveList: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenSettings: () -> Unit,
    onVoice: () -> Unit,
    onLoadTemplate: () -> Unit,
    onAddNamed: (String) -> String?,
    onRemoveChecked: () -> Unit,
    onRename: (String, String) -> String?,
    onMoveSection: (String, String) -> String?,
) {
    var folded by rememberSaveable { mutableStateOf("") }
    var confirmNew by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmSelected by remember { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var renameId by remember { mutableStateOf<String?>(null) }
    var moveId by remember { mutableStateOf<String?>(null) }
    var editMenu by remember { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var typedError by remember { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    val selectedLine = lines.firstOrNull { it.id == selectedId }
    LaunchedEffect(lines, selectedId) {
        if (selectedId.isNotEmpty() && lines.none { it.id == selectedId }) selectedId = ""
        if (selectedId.isEmpty()) editMenu = false
    }
    fun submitNamed() {
        val error = onAddNamed(typed)
        typedError = error
        if (error == null) {
            typed = ""
            focus.clearFocus()
        }
    }
    val order = sectionOrder.withIndex().associate { it.value.lowercase() to it.index }
    val grouped = lines
        .groupBy { it.sectionName }
        .entries
        .sortedBy { order[it.key.lowercase()] ?: Int.MAX_VALUE }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Color.White,
        topBar = {
            var menuOpen by remember { mutableStateOf(false) }
            TopAppBar(
                colors = pokupkiBarColors(),
                title = {
                    TextButton(onClick = onSaveList, colors = winterLinkColors()) {
                        Text(
                            text = listTitle.ifBlank { "Список покупок" },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.Menu, contentDescription = "Меню")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Создать список покупок") },
                            onClick = {
                                menuOpen = false
                                if (lines.isEmpty()) onCreateList() else confirmNew = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Сохранённые списки") },
                            onClick = {
                                menuOpen = false
                                onOpenSaved()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Настройки") },
                            onClick = {
                                menuOpen = false
                                onOpenSettings()
                            },
                        )
                    }
                    IconButton(onClick = onVoice) {
                        Icon(painterResource(R.drawable.ic_mic), contentDescription = "Назвать продукты")
                    }
                    IconButton(onClick = onShare, enabled = lines.isNotEmpty()) {
                        Icon(Icons.Filled.Share, contentDescription = "Поделиться")
                    }
                    IconButton(onClick = onOpenCatalog) {
                        Icon(Icons.Filled.Add, contentDescription = "Добавить покупку")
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
                Text("Список пуст.")
                Text("Напишите товар, добавьте из каталога или назовите голосом.")
                AddNamedField(typed, typedError, { typed = it; typedError = null }, ::submitNamed)
                Button(
                    onClick = onVoice,
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep),
                ) { Text("Назвать продукты") }
                TextButton(onClick = onLoadTemplate, colors = winterLinkColors()) { Text("Шаблон") }
                TextButton(onClick = onSaveList, colors = winterLinkColors()) { Text("Название списка") }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                item {
                    AddNamedField(
                        typed,
                        typedError,
                        { typed = it; typedError = null },
                        ::submitNamed,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    Row(modifier = Modifier.padding(horizontal = 8.dp)) {
                        TextButton(onClick = onSaveList, colors = winterLinkColors()) { Text("Сохранить список") }
                        TextButton(onClick = onLoadTemplate, colors = winterLinkColors()) { Text("Шаблон") }
                    }
                    if (selectedLine == null) {
                        Text(
                            text = "Нажмите на товар, чтобы выбрать.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    } else {
                        Text(
                            text = "Выбрано: ${selectedLine.name}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                        Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                            TextButton(
                                onClick = { editMenu = true },
                                colors = winterLinkColors(),
                            ) {
                                Text("Изменить")
                            }
                            DropdownMenu(expanded = editMenu, onDismissRequest = { editMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Переименовать") },
                                    onClick = {
                                        editMenu = false
                                        renameId = selectedId
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Изменить раздел") },
                                    onClick = {
                                        editMenu = false
                                        moveId = selectedId
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Единица измерения") },
                                    onClick = {
                                        editMenu = false
                                        onUnit(selectedId)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Удалить") },
                                    onClick = {
                                        editMenu = false
                                        confirmSelected = true
                                    },
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = { confirmClear = true },
                        enabled = lines.any { it.checked },
                        colors = winterLinkColors(),
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        Text("Удалить купленное")
                    }
                }
                grouped.forEach { (section, sectionLines) ->
                    val open = !folded.split('\u0001').contains(section)
                    item(key = "h-$section") {
                        val tint = sectionColor(section)
                        TextButton(
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = tint,
                                contentColor = NavyDeep,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                val names = folded.split('\u0001').filter { it.isNotEmpty() }.toMutableSet()
                                if (!names.add(section)) names.remove(section)
                                folded = names.joinToString("\u0001")
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                        ) {
                            Text(if (open) "▾" else "▸")
                            Text(
                                text = section,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f).padding(start = 8.dp),
                            )
                            Text(sectionLines.size.toString())
                        }
                    }
                    if (open) {
                        val sorted = sectionLines.sortedWith(compareBy({ it.checked }, { it.name }))
                        items(sorted, key = { it.id }) { line ->
                            BasketRow(
                                line = line,
                                selected = line.id == selectedId,
                                onSelect = { selectedId = if (selectedId == line.id) "" else line.id },
                                onChecked = onChecked,
                                onQuantity = onQuantity,
                                onUnit = onUnit,
                                onRemove = onRemove,
                            )
                        }
                    }
                }
            }
        }
    }
    if (confirmNew) {
        ConfirmDialog(
            title = "Новый список?",
            text = "Текущий список останется в сохранённых. Открыть пустой?",
            confirm = "Создать",
            onDismiss = { confirmNew = false },
            onConfirm = {
                confirmNew = false
                onCreateList()
            },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Удалить купленное?",
            text = "Отмеченные товары исчезнут из списка.",
            confirm = "Удалить",
            onDismiss = { confirmClear = false },
            onConfirm = {
                confirmClear = false
                onRemoveChecked()
            },
        )
    }
    if (confirmSelected && selectedLine != null) {
        ConfirmDialog(
            title = "Удалить товар?",
            text = "«${selectedLine.name}» исчезнет из списка.",
            confirm = "Удалить",
            onDismiss = { confirmSelected = false },
            onConfirm = {
                val id = selectedLine.id
                confirmSelected = false
                selectedId = ""
                onRemove(id)
            },
        )
    }
    val lineToRename = renameId?.let { id -> lines.firstOrNull { it.id == id } }
    if (lineToRename != null) {
        RenameItemDialog(
            initial = lineToRename.name,
            onDismiss = { renameId = null },
            onSave = { name ->
                val error = onRename(lineToRename.id, name)
                if (error == null) renameId = null
                error
            },
        )
    }
    val lineToMove = moveId?.let { id -> lines.firstOrNull { it.id == id } }
    if (lineToMove != null) {
        MoveSectionDialog(
            sections = sectionOrder,
            initial = lineToMove.sectionName,
            onDismiss = { moveId = null },
            onSave = { section ->
                val error = onMoveSection(lineToMove.id, section)
                if (error == null) moveId = null
                error
            },
        )
    }
}

@Composable
private fun AddNamedField(
    value: String,
    error: String?,
    onChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Добавить товар") },
            colors = winterFieldColors(),
            trailingIcon = {
                IconButton(onClick = onSubmit) {
                    Icon(Icons.Filled.Add, contentDescription = "Добавить")
                }
            },
        )
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoveSectionDialog(
    sections: List<String>,
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> String?,
) {
    var section by remember { mutableStateOf(initial) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Раздел") },
        text = {
            Column {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = section,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Раздел") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        sections.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    section = name
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onSave(section) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun RenameItemDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> String?,
) {
    var name by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Название товара") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Название") },
                    singleLine = true,
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onSave(name) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun BasketRow(
    line: BasketLine,
    selected: Boolean,
    onSelect: () -> Unit,
    onChecked: (String, Boolean) -> Unit,
    onQuantity: (String, Int) -> Unit,
    onUnit: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val color = if (line.checked) Color.White.copy(alpha = 0.65f) else Color.White
    val decoration = if (line.checked) TextDecoration.LineThrough else TextDecoration.None
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = line.checked,
            onCheckedChange = { onChecked(line.id, it) },
            colors = CheckboxDefaults.colors(
                checkedColor = Color.White,
                uncheckedColor = Color.White,
                checkmarkColor = NavyDeep,
            ),
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = capitalizeItemName(line.name),
                color = color,
                textDecoration = decoration,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f, fill = false).scrollingName(),
            )
            TextButton(
                onClick = { onUnit(line.id) },
                colors = winterLinkColors(),
                contentPadding = PaddingValues(start = 8.dp, end = 4.dp, top = 0.dp, bottom = 0.dp),
                modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
            ) {
                Text("— ${line.quantity} ${line.unit}", color = color, maxLines = 1)
            }
        }
        IconButton(onClick = { onQuantity(line.id, line.quantity - 1) }) {
            Text("−")
        }
        IconButton(onClick = { onQuantity(line.id, line.quantity + 1) }, enabled = line.quantity < 99) {
            Text("+")
        }
        IconButton(onClick = { onRemove(line.id) }) {
            Icon(Icons.Filled.Close, contentDescription = "Убрать покупку")
        }
    }
}
