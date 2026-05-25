package com.example.hearingsupport.feature.soundsettings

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.VolumeDown
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hearingsupport.domain.repository.TrackedSoundNotifyMode
import com.example.hearingsupport.feature.wordsettings.AlertOptionButton
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SoundSettingsRoute(
    onOpenDrawer: () -> Unit,
    vm: SoundSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val items by vm.items.collectAsStateWithLifecycle()
    var pendingSoundLabel by rememberSaveable { mutableStateOf<String?>(null) }

    SoundSettingsMessageEffect(vm)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val soundLabel = pendingSoundLabel
        pendingSoundLabel = null
        if (granted && soundLabel != null) {
            vm.setNotifyMode(soundLabel, TrackedSoundNotifyMode.MESSAGE)
        }
    }

    SoundSettingsScreen(
        onOpenDrawer = onOpenDrawer,
        items = items,
        onAddSound = vm::addSound,
        onToggleEnabled = vm::setEnabled,
        onGainChange = vm::setGainDb,
        onNotifyModeChange = { soundLabel, notifyMode ->
            if (notifyMode != TrackedSoundNotifyMode.MESSAGE) {
                vm.setNotifyMode(soundLabel, notifyMode)
                return@SoundSettingsScreen
            }

            val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                vm.setNotifyMode(soundLabel, TrackedSoundNotifyMode.MESSAGE)
            } else {
                pendingSoundLabel = soundLabel
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    )
}

@Composable
fun SoundSettingsScreen(
    onOpenDrawer: () -> Unit,
    items: List<TrackedSoundUi>,
    onAddSound: (String) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onGainChange: (String, Float) -> Unit,
    onNotifyModeChange: (String, Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.primaryContainer)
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
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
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
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 54.dp, end = 14.dp)
                ) {
                    Text(
                        text = SCREEN_TITLE,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = SCREEN_SUBTITLE,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "hint") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.96f),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = HINT_TEXT,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                items(items, key = { it.soundLabel }) { item ->
                    SoundCard(
                        item = item,
                        onAddSound = { onAddSound(item.soundLabel) },
                        onToggleEnabled = { onToggleEnabled(item.soundLabel, it) },
                        onGainChange = { onGainChange(item.soundLabel, it) },
                        onNotifyModeChange = { onNotifyModeChange(item.soundLabel, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundCard(
    item: TrackedSoundUi,
    onAddSound: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onGainChange: (Float) -> Unit,
    onNotifyModeChange: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.size(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                    )
                }

                if (item.isAdded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = if (item.isEnabled) ADDED_TEXT else DISABLED_TEXT,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        )
                    }
                } else {
                    Button(
                        onClick = onAddSound,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null
                        )
                    }
                }
            }

            if (item.isAdded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = TRACKING_STATUS_TITLE,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (item.isEnabled) TRACKING_ENABLED_TEXT else TRACKING_DISABLED_TEXT,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        )
                    }

                    Switch(
                        checked = item.isEnabled,
                        onCheckedChange = onToggleEnabled
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = ALERT_MODE_TITLE,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AlertOptionButton(
                            selected = item.notifyMode == TrackedSoundNotifyMode.MESSAGE,
                            icon = Icons.Outlined.Notifications,
                            onClick = { onNotifyModeChange(TrackedSoundNotifyMode.MESSAGE) }
                        )

                        AlertOptionButton(
                            selected = item.notifyMode == TrackedSoundNotifyMode.VIBRATION,
                            icon = Icons.Outlined.Vibration,
                            onClick = { onNotifyModeChange(TrackedSoundNotifyMode.VIBRATION) }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = VOLUME_ACTION_TITLE,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AlertOptionButton(
                            selected = item.gainDb < 0f,
                            icon = Icons.Outlined.VolumeDown,
                            onClick = { onGainChange(-abs(item.gainDb).coerceAtLeast(DEFAULT_GAIN_MAGNITUDE_DB)) }
                        )

                        AlertOptionButton(
                            selected = item.gainDb >= 0f,
                            icon = Icons.Outlined.VolumeUp,
                            onClick = { onGainChange(abs(item.gainDb).coerceAtLeast(DEFAULT_GAIN_MAGNITUDE_DB)) }
                        )
                    }

                    Text(
                        text = if (item.gainDb < 0f) {
                            "$VOLUME_DOWN_TEXT ${abs(item.gainDb).roundToInt()} dB"
                        } else {
                            "$VOLUME_UP_TEXT ${item.gainDb.roundToInt()} dB"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                    )

                    Slider(
                        value = abs(item.gainDb).coerceIn(0f, MAX_GAIN_MAGNITUDE_DB),
                        onValueChange = { value ->
                            val signed = if (item.gainDb < 0f) -value else value
                            onGainChange(signed)
                        },
                        valueRange = 0f..MAX_GAIN_MAGNITUDE_DB
                    )
                }
            }
        }
    }
}

private const val SCREEN_TITLE =
    "\u041e\u0442\u0441\u043b\u0435\u0436\u0438\u0432\u0430\u0435\u043c\u044b\u0435 \u0437\u0432\u0443\u043a\u0438"
private const val SCREEN_SUBTITLE =
    "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u043a\u0440\u0438\u0442\u0438\u0447\u043d\u044b\u0435 \u0437\u0432\u0443\u043a\u0438"
private const val HINT_TEXT =
    "\u0417\u0432\u0443\u043a\u0438 \u043e\u0442\u0441\u043b\u0435\u0436\u0438\u0432\u0430\u044e\u0442\u0441\u044f, \u043a\u043e\u0433\u0434\u0430 \u0432\u043a\u043b\u044e\u0447\u0451\u043d \u0440\u0435\u0436\u0438\u043c \u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0438 \u0432 \u0440\u0435\u0430\u043b\u044c\u043d\u043e\u043c \u0432\u0440\u0435\u043c\u0435\u043d\u0438. \u0414\u043b\u044f \u043a\u0430\u0436\u0434\u043e\u0433\u043e \u0437\u0432\u0443\u043a\u0430 \u043c\u043e\u0436\u043d\u043e \u0432\u044b\u0431\u0440\u0430\u0442\u044c \u0443\u0432\u0435\u0434\u043e\u043c\u043b\u0435\u043d\u0438\u0435 \u0438 \u0443\u0441\u0438\u043b\u0435\u043d\u0438\u0435 \u0438\u043b\u0438 \u043f\u0440\u0438\u0433\u043b\u0443\u0448\u0435\u043d\u0438\u0435."
private const val ADDED_TEXT = "\u0414\u043e\u0431\u0430\u0432\u043b\u0435\u043d"
private const val DISABLED_TEXT = "\u041f\u0430\u0443\u0437\u0430"
private const val TRACKING_STATUS_TITLE =
    "\u041e\u0442\u0441\u043b\u0435\u0436\u0438\u0432\u0430\u043d\u0438\u0435"
private const val TRACKING_ENABLED_TEXT =
    "\u0417\u0432\u0443\u043a \u0430\u043a\u0442\u0438\u0432\u043d\u043e \u043e\u0442\u0441\u043b\u0435\u0436\u0438\u0432\u0430\u0435\u0442\u0441\u044f"
private const val TRACKING_DISABLED_TEXT =
    "\u0417\u0432\u0443\u043a \u0432\u0440\u0435\u043c\u0435\u043d\u043d\u043e \u0438\u0441\u043a\u043b\u044e\u0447\u0451\u043d"
private const val ALERT_MODE_TITLE =
    "\u0420\u0435\u0430\u043a\u0446\u0438\u044f \u043d\u0430 \u043e\u0431\u043d\u0430\u0440\u0443\u0436\u0435\u043d\u0438\u0435"
private const val VOLUME_ACTION_TITLE =
    "\u0418\u0437\u043c\u0435\u043d\u0435\u043d\u0438\u0435 \u0433\u0440\u043e\u043c\u043a\u043e\u0441\u0442\u0438"
private const val VOLUME_UP_TEXT =
    "\u0423\u0441\u0438\u043b\u0438\u0442\u044c \u043d\u0430"
private const val VOLUME_DOWN_TEXT =
    "\u041f\u0440\u0438\u0433\u043b\u0443\u0448\u0438\u0442\u044c \u043d\u0430"
private const val MAX_GAIN_MAGNITUDE_DB = 12f
private const val DEFAULT_GAIN_MAGNITUDE_DB = 6f
