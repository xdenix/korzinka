package ru.project.pokupki

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
import ru.project.pokupki.ui.WinterScene
import ru.project.pokupki.data.BasketLink
import ru.project.pokupki.ui.AboutScreen
import ru.project.pokupki.ui.MenuScreen
import ru.project.pokupki.ui.PokupkiTheme
import ru.project.pokupki.ui.SaveListScreen
import ru.project.pokupki.ui.SavedListsScreen
import ru.project.pokupki.ui.SettingsScreen
import ru.project.pokupki.ui.SplashScreen
import ru.project.pokupki.ui.TemplateScreen

private data class IncomingLink(val generation: Int, val text: String?)

class MainActivity : ComponentActivity() {
    private val viewModel: PokupkiViewModel by viewModels()
    private val incoming = mutableStateOf(IncomingLink(0, null))
    private lateinit var screenStay: ScreenStayAwake
    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
        if (heard.isEmpty()) viewModel.report("Не расслышала") else viewModel.addSpoken(heard)
    }
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice() else viewModel.report("Нужен доступ к микрофону")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        screenStay = ScreenStayAwake(window)
        takeIncoming(intent)
        setContent {
            PokupkiTheme {
                PokupkiRoot(viewModel, incoming.value, onVoice = ::onMic)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        screenStay.hold()
    }

    override fun onPause() {
        screenStay.release()
        super.onPause()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) screenStay.hold()
    }

    override fun onDestroy() {
        if (::screenStay.isInitialized) screenStay.release()
        super.onDestroy()
    }

    private fun takeIncoming(intent: Intent?) {
        val text = intent?.dataString ?: intent?.getStringExtra(Intent.EXTRA_TEXT)
        incoming.value = IncomingLink(incoming.value.generation + 1, text)
    }

    private fun onMic() {
        val allowed = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) startVoice() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startVoice() {
        val recognize = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Назовите продукты")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        try {
            voiceLauncher.launch(recognize)
        } catch (_: ActivityNotFoundException) {
            viewModel.report("Распознавание речи недоступно")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeIncoming(intent)
    }
}

@Composable
private fun PokupkiRoot(viewModel: PokupkiViewModel, incoming: IncomingLink, onVoice: () -> Unit) {
    val basket by viewModel.basket.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val greetingPending by viewModel.greetingPending.collectAsStateWithLifecycle()
    val savedLists by viewModel.savedLists.collectAsStateWithLifecycle()
    val template by viewModel.template.collectAsStateWithLifecycle()
    val autoUpdate by viewModel.autoUpdateEnabled.collectAsStateWithLifecycle()
    val updateOffer by viewModel.updateOffer.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
    val updateChecking by viewModel.updateChecking.collectAsStateWithLifecycle()
    val installRequest by viewModel.installRequest.collectAsStateWithLifecycle()
    val pendingVoice by viewModel.pendingVoice.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf("menu") }
    var settingsBack by rememberSaveable { mutableStateOf("menu") }
    var catalogBack by rememberSaveable { mutableStateOf("list") }
    var savedBack by rememberSaveable { mutableStateOf("menu") }
    var unitFromTemplate by rememberSaveable { mutableStateOf(false) }
    var unitLine by rememberSaveable { mutableStateOf<String?>(null) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(2400)
        showSplash = false
    }
    if (showSplash) {
        SplashScreen()
        return
    }

    LaunchedEffect(Unit) { viewModel.checkOnStart() }
    DisposableEffect(installRequest) {
        val owner = context as ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) tryInstallUpdate(context, viewModel)
        }
        owner.lifecycle.addObserver(observer)
        tryInstallUpdate(context, viewModel)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(incoming.generation, incoming.text) {
        viewModel.openLink(incoming.text, incoming.generation)
        if (BasketLink.contains(incoming.text)) screen = "list"
    }
    BackHandler(enabled = screen != "menu") {
        screen = when (screen) {
            "catalog" -> catalogBack
            "save" -> "list"
            "saved" -> savedBack
            "settings" -> settingsBack
            "about" -> "settings"
            else -> "menu"
        }
    }
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text, duration = SnackbarDuration.Long)
        viewModel.consumeMessage()
    }

    WinterScene {
    Box(modifier = Modifier.fillMaxSize()) {
    when (screen) {
        "catalog" -> CatalogScreen(
            sections = catalog,
            addedKeys = if (catalogBack == "template") {
                template.map { "${it.sectionId}|${it.name.lowercase()}" }.toSet()
            } else {
                basket.map { "${it.sectionId}|${it.name.lowercase()}" }.toSet()
            },
            onBack = { screen = catalogBack },
            onAdd = { product, section ->
                if (catalogBack == "template") viewModel.addToTemplate(product, section)
                else viewModel.addToBasket(product, section)
            },
            onAddSection = viewModel::addSection,
            onAddProduct = viewModel::addProduct,
            onRenameSection = viewModel::renameSection,
            onEditProduct = viewModel::editProduct,
            onRemoveSection = viewModel::removeSection,
            onRemoveProduct = viewModel::removeProduct,
        )
        "template" -> TemplateScreen(
            lines = template,
            onBack = { screen = "menu" },
            onAdd = {
                catalogBack = "template"
                screen = "catalog"
            },
            onLoad = {
                viewModel.loadTemplateIntoList()
                screen = "list"
            },
            onQuantity = viewModel::setTemplateQuantity,
            onUnit = {
                unitFromTemplate = true
                unitLine = it
            },
            onRemove = viewModel::removeTemplate,
        )
        "saved" -> SavedListsScreen(
            lists = savedLists,
            onBack = { screen = savedBack },
            onOpen = { id ->
                viewModel.openSaved(id)
                screen = "list"
            },
            onDelete = viewModel::deleteSaved,
        )
        "save" -> SaveListScreen(
            initialTitle = viewModel.listTitle(),
            onBack = { screen = "list" },
            onSave = { title ->
                val error = viewModel.saveCurrentList(title)
                if (error == null) screen = "list"
                error
            },
        )
        "list" -> BasketScreen(
            lines = basket,
            sectionOrder = catalog.map { it.name },
            listTitle = viewModel.listTitle(),
            onBack = { screen = "menu" },
            onCreateList = { viewModel.startNewList() },
            onOpenCatalog = {
                catalogBack = "list"
                screen = "catalog"
            },
            onOpenSaved = {
                savedBack = "list"
                screen = "saved"
            },
            onSaveList = { screen = "save" },
            onShare = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, viewModel.shareText())
                }
                try {
                    context.startActivity(Intent.createChooser(send, "Поделиться списком"))
                } catch (_: ActivityNotFoundException) {
                    viewModel.report("Нечем поделиться")
                }
            },
            onAddNamed = viewModel::addNamed,
            onRemoveChecked = viewModel::removeChecked,
            onRename = viewModel::renameLine,
            onMoveSection = viewModel::moveLine,
            onChecked = viewModel::setChecked,
            onQuantity = viewModel::setQuantity,
            onUnit = { unitLine = it },
            onRemove = viewModel::remove,
            onOpenSettings = {
                settingsBack = "list"
                screen = "settings"
            },
            onVoice = onVoice,
            onLoadTemplate = viewModel::loadTemplateIntoList,
        )
        "settings" -> SettingsScreen(
            userName = userName,
            onBack = { screen = settingsBack },
            onAbout = { screen = "about" },
            onRename = viewModel::setName,
        )
        "about" -> AboutScreen(
            autoUpdate = autoUpdate,
            status = updateStatus,
            checking = updateChecking,
            onBack = { screen = "settings" },
            onAutoUpdate = viewModel::setAutoUpdate,
            onCheck = { viewModel.checkForUpdate(manual = true) },
        )
        else -> MenuScreen(
            hasDraft = basket.isNotEmpty(),
            onCreate = {
                viewModel.startNewList()
                screen = "list"
            },
            onOpenDraft = { screen = "list" },
            onOpenSaved = {
                savedBack = "menu"
                screen = "saved"
            },
            onOpenTemplate = { screen = "template" },
            onOpenSettings = {
                settingsBack = "menu"
                screen = "settings"
            },
        )
    }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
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
                    (context as? android.app.Activity)?.finishAndRemoveTask()
                }) { Text("Нет") }
            },
        )
    }
    val offer = updateOffer
    if (userName.isNotBlank() && !greetingPending && offer != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissUpdate,
            title = { Text("Доступно обновление") },
            text = { Text("Версия ${offer.version} от ${offer.date}") },
            confirmButton = {
                TextButton(onClick = viewModel::downloadUpdate, enabled = !updateChecking) { Text("Скачать") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissUpdate) { Text("Позже") }
            },
        )
    }
    val voiceChoice = pendingVoice.firstOrNull()
    if (userName.isNotBlank() && !greetingPending && voiceChoice != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissVoiceChoices,
            title = { Text("Уточните «${voiceChoice.word}»") },
            text = {
                Column {
                    voiceChoice.names.forEach { name ->
                        TextButton(onClick = { viewModel.chooseVoiceProduct(name) }) { Text(name) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::skipVoiceChoice) { Text("Пропустить") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissVoiceChoices) { Text("Закрыть") }
            },
        )
    }
    if (unitLine != null) {
        val id = unitLine!!
        val current = if (unitFromTemplate) {
            template.firstOrNull { it.id == id }?.unit.orEmpty()
        } else {
            basket.firstOrNull { it.id == id }?.unit.orEmpty()
        }
        UnitDialog(
            initial = current,
            onDismiss = {
                unitFromTemplate = false
                unitLine = null
            },
            onSave = { unit ->
                if (unitFromTemplate) viewModel.setTemplateUnit(id, unit) else viewModel.setUnit(id, unit)
                unitFromTemplate = false
                unitLine = null
            },
        )
    }
}

private fun tryInstallUpdate(context: android.content.Context, viewModel: PokupkiViewModel) {
    val file = viewModel.pendingInstallFile() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
        )
        return
    }
    viewModel.consumeInstall()
    installUpdate(context, file)
}

private fun installUpdate(context: android.content.Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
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
