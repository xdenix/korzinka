package ru.project.pokupki

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.project.pokupki.ui.BasketScreen
import ru.project.pokupki.ui.CatalogScreen
import ru.project.pokupki.ui.GroceryWatermark
import ru.project.pokupki.ui.PokupkiTheme
import ru.project.pokupki.ui.SavedListsScreen
import ru.project.pokupki.ui.SplashScreen

class MainActivity : ComponentActivity() {
    private val viewModel: PokupkiViewModel by viewModels()
    private val incoming = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incoming.value = intent?.dataString
        setContent {
            PokupkiTheme {
                PokupkiRoot(viewModel, incoming.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incoming.value = intent.dataString
    }
}

@Composable
private fun PokupkiRoot(viewModel: PokupkiViewModel, link: String?) {
    val basket by viewModel.basket.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val greetingPending by viewModel.greetingPending.collectAsStateWithLifecycle()
    val savedLists by viewModel.savedLists.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var catalogOpen by rememberSaveable { mutableStateOf(false) }
    var savedOpen by rememberSaveable { mutableStateOf(false) }
    var saveDialog by remember { mutableStateOf(false) }
    var unitLine by rememberSaveable { mutableStateOf<String?>(null) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1600)
        showSplash = false
    }
    if (showSplash) {
        SplashScreen()
        return
    }

    LaunchedEffect(link) { viewModel.openLink(link) }
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        viewModel.consumeMessage()
    }

    GroceryWatermark {
    Box(modifier = Modifier.fillMaxSize()) {
    if (catalogOpen) {
        CatalogScreen(
            sections = catalog,
            onBack = { catalogOpen = false },
            onAdd = { product, section -> viewModel.addToBasket(product, section) },
            onAddSection = viewModel::addSection,
            onAddProduct = viewModel::addProduct,
        )
    } else if (savedOpen) {
        SavedListsScreen(
            lists = savedLists,
            onBack = { savedOpen = false },
            onOpen = { id ->
                viewModel.openSaved(id)
                savedOpen = false
            },
            onDelete = viewModel::deleteSaved,
        )
    } else {
        BasketScreen(
            lines = basket,
            sectionOrder = catalog.map { it.name },
            onOpenCatalog = { catalogOpen = true },
            onOpenSaved = { savedOpen = true },
            onSaveList = { saveDialog = true },
            onShare = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, viewModel.shareText())
                }
                context.startActivity(Intent.createChooser(send, "Поделиться корзиной"))
            },
            onChecked = viewModel::setChecked,
            onQuantity = viewModel::setQuantity,
            onUnit = { unitLine = it },
            onRemove = viewModel::remove,
        )
    }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }
    }
    if (userName.isBlank()) {
        NameEntryDialog(onSave = viewModel::setName)
    } else if (greetingPending) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Приветик, $userName") },
            text = { Text("Приступим к покупкам?") },
            confirmButton = {
                TextButton(onClick = { viewModel.finishGreeting() }) { Text("Да") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.finishGreeting()
                    catalogOpen = false
                    savedOpen = true
                }) { Text("Нет") }
            },
        )
    }
    if (saveDialog) {
        NameEntryDialog(
            title = "Сохранить список",
            label = "Название",
            confirm = "Сохранить",
            onSave = { title ->
                val error = viewModel.saveCurrentList(title)
                if (error == null) saveDialog = false
                error
            },
            onDismiss = { saveDialog = false },
        )
    }
    if (unitLine != null) {
        val id = unitLine!!
        val current = basket.firstOrNull { it.id == id }?.unit.orEmpty()
        UnitDialog(
            initial = current,
            onDismiss = { unitLine = null },
            onSave = { unit ->
                viewModel.setUnit(id, unit)
                unitLine = null
            },
        )
    }
}

@Composable
private fun NameEntryDialog(
    title: String = "Как вас зовут?",
    label: String = "Имя",
    confirm: String = "Дальше",
    onSave: (String) -> String?,
    onDismiss: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { onDismiss?.invoke() },
        title = { Text(title) },
        text = {
            androidx.compose.foundation.layout.Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(label) },
                    singleLine = true,
                )
                if (error != null) {
                    Text(error!!, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { error = onSave(name) }) { Text(confirm) }
        },
        dismissButton = if (onDismiss == null) {
            null
        } else {
            { TextButton(onClick = onDismiss) { Text("Отмена") } }
        },
    )
}

@Composable
private fun UnitDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var unit by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Единица") },
        text = {
            OutlinedTextField(
                value = unit,
                onValueChange = { unit = it },
                label = { Text("шт, кг, л") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(unit) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
