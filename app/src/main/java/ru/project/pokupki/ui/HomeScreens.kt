package ru.project.pokupki.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ru.project.pokupki.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    hasDraft: Boolean,
    onCreate: () -> Unit,
    onOpenDraft: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenTemplate: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var confirmNew by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Color.White,
        topBar = {
            TopAppBar(colors = pokupkiBarColors(), title = { Text("Корзинка") })
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_basket),
                contentDescription = "Логотип",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(200.dp),
            )
            Button(
                onClick = { if (hasDraft) confirmNew = true else onCreate() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep),
            ) { Text("Создать список покупок") }
            if (hasDraft) {
                OutlinedButton(
                    onClick = onOpenDraft,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color.White),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Text("Текущий список")
                }
            }
            TextButton(onClick = onOpenSaved, colors = winterLinkColors()) { Text("Сохранённые списки") }
            TextButton(onClick = onOpenTemplate, colors = winterLinkColors()) { Text("Шаблон списка") }
            TextButton(onClick = onOpenSettings, colors = winterLinkColors()) { Text("Настройки") }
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
                onCreate()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveListScreen(initialTitle: String, onBack: () -> Unit, onSave: (String) -> String?) {
    var title by rememberSaveable(initialTitle) { mutableStateOf(initialTitle) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = Color.White,
        topBar = {
            TopAppBar(
                colors = pokupkiBarColors(),
                title = { Text("Сохранить список") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Список сохраняется сам. Здесь можно задать название.")
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Наименование списка") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = winterFieldColors(),
            )
            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = { error = onSave(title) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = NavyDeep),
            ) { Text("Сохранить") }
        }
    }
}
