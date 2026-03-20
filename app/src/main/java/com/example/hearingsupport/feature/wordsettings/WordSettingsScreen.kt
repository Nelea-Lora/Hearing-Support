package com.example.hearingsupport.feature.wordsettings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

@Composable
fun WordSettingsRoute(
    onOpenDrawer: () -> Unit,
    vm: WordSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val items by vm.items.collectAsStateWithLifecycle()
    var pendingMessageId by rememberSaveable { mutableLongStateOf(-1L) }
    WordSettingsMessageEffect(vm)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val id = pendingMessageId
        pendingMessageId = -1L
        if (granted && id >= 0L) {
            vm.setAlertOption(id, WordAlertOption.MESSAGE)
        }
    }
    WordSettingsScreen(
        onOpenDrawer = onOpenDrawer,
        items = items,
        onAddPhrase = vm::addPhrase,
        onDelete = vm::delete,
        onGainChange = vm::setGainDb,
        onAlertOptionChange = { id, option ->
            if (option != WordAlertOption.MESSAGE) {
                vm.setAlertOption(id, option)
                return@WordSettingsScreen
            }

            val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                vm.setAlertOption(id, WordAlertOption.MESSAGE)
            } else {
                pendingMessageId = id
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    )
}
@Composable
fun WordSettingsScreen(
    onOpenDrawer: () -> Unit,
    items: List<KeywordUi>,
    onAddPhrase: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onGainChange: (Long, Float) -> Unit,
    onAlertOptionChange: (Long, WordAlertOption) -> Unit
) {
    var newWord by rememberSaveable { mutableStateOf("") }
    var deleteTarget by rememberSaveable { mutableStateOf<KeywordUi?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2B2B2B), Color(0xFF8A8A8A))
                )
            )
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(38.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF111111), Color(0xFFBEBEBE))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        tint = Color.White
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 54.dp, end = 14.dp)
                ) {
                    Text(
                        text = "Настройка слов",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Персональные настройки слов для детекции",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Какие слова нужно отслеживать",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF111111),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Эти слова будут переданы в словарь распознавания",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF111111).copy(alpha = 0.55f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = newWord,
                                onValueChange = { newWord = it },
                                singleLine = true,
                                shape = RoundedCornerShape(22.dp),
                                placeholder = { Text("Добавить новое слово...") },
                                modifier = Modifier.weight(1f)
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF111111),
                                modifier = Modifier.size(56.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val w = newWord.trim()
                                        if (w.isNotEmpty()) {
                                            onAddPhrase(w)
                                            newWord = ""
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                items(items, key = { it.id }) { item ->
                    WordCard(
                        item = item,
                        onGainChange = { onGainChange(item.id, it) },
                        onAlertOptionChange = { onAlertOptionChange(item.id, it) },
                        onDelete = { deleteTarget = item }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        if (deleteTarget != null) {
            val target = deleteTarget!!
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Удалить слово?") },
                text = { Text(target.phrase) },
                confirmButton = {
                    Button(
                        onClick = {
                            onDelete(target.id)
                            deleteTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF111111),
                            contentColor = Color.White
                        )
                    ) { Text("Удалить") }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
                }
            )
        }
    }
}

@Composable
private fun WordCard(
    item: KeywordUi,
    onGainChange: (Float) -> Unit,
    onAlertOptionChange: (WordAlertOption) -> Unit,
    onDelete: () -> Unit
) {
    val sliderValue = (item.gainDb / 12f).coerceIn(0f, 1f)

    val alertOption = when {
        item.notifyMode == 1 -> WordAlertOption.MESSAGE
        item.notifyVibrate -> WordAlertOption.VIBRATION
        else -> WordAlertOption.NONE
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF111111).copy(alpha = 0.06f),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = Color(0xFF111111).copy(alpha = 0.75f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.size(14.dp))

                Text(
                    text = item.phrase,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF111111),
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "${item.gainDb.roundToInt()} dB",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF111111).copy(alpha = 0.55f)
                )

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        tint = Color(0xFFD32F2F)
                    )
                }
            }

            Slider(
                value = sliderValue,
                onValueChange = { onGainChange((it * 12f).coerceIn(0f, 12f)) },
                valueRange = 0f..1f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AlertOptionButton(
                    selected = alertOption == WordAlertOption.NONE,
                    icon = Icons.Outlined.NotificationsOff,
                    onClick = { onAlertOptionChange(WordAlertOption.NONE) }
                )

                AlertOptionButton(
                    selected = alertOption == WordAlertOption.VIBRATION,
                    icon = Icons.Outlined.Vibration,
                    onClick = { onAlertOptionChange(WordAlertOption.VIBRATION) }
                )

                AlertOptionButton(
                    selected = alertOption == WordAlertOption.MESSAGE,
                    icon = Icons.Outlined.Notifications,
                    onClick = { onAlertOptionChange(WordAlertOption.MESSAGE) }
                )
            }
        }
    }
}
