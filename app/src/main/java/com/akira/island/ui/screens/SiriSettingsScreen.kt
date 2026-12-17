package com.akira.island.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.akira.island.core.IslandBus
import com.akira.island.core.SiriConfig
import com.akira.island.core.siriTr
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.ChoiceDialog
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Perms
import com.akira.island.ui.Pos
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile
import com.akira.island.ui.Ui

@Composable
fun SiriSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s by SettingsRepo.state.collectAsState()
    val serviceRunning by IslandBus.serviceRunning.collectAsState()

    var apiKeyInput by remember(s.geminiApiKey) { mutableStateOf(s.geminiApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var modelDialog by remember { mutableStateOf(false) }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micGranted = granted
        if (!granted) {
            Toast.makeText(
                context,
                siriTr(
                    "Разрешите доступ к микрофону в настройках приложения.",
                    "Grant Microphone permission in app settings.",
                    "Aktifkan izin Mikrofon di pengaturan aplikasi.",
                ),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    val trimmedInput = apiKeyInput.trim()
    val hasUnsavedChanges = trimmedInput != s.geminiApiKey.trim()
    val hasSavedKey = s.geminiApiKey.isNotBlank()

    fun saveKey() {
        SettingsRepo.update { copy(geminiApiKey = trimmedInput) }
        Toast.makeText(
            context,
            if (trimmedInput.isEmpty()) {
                siriTr("API-ключ удалён", "API key cleared", "API key dihapus")
            } else {
                siriTr("Gemini API Key сохранён", "Gemini API Key saved", "Gemini API Key tersimpan")
            },
            Toast.LENGTH_SHORT,
        ).show()
    }

    Page(
        title = siriTr("Siri AI (Gemini)", "Siri AI (Gemini)", "Siri AI (Gemini)"),
        onBack = onBack,
        subtitle = siriTr(
            "Ассистент в стиле iOS 27 Liquid Glass прямо в Dynamic Island на базе вашего ключа Gemini API",
            "iOS 27 Liquid Glass assistant right inside Dynamic Island powered by your Gemini API key",
            "Asisten iOS 27 Liquid Glass langsung di Dynamic Island ditenagai Gemini API Key milikmu",
        ),
    ) {
        SectionHeader(siriTr("Подключение Gemini", "Gemini connection", "Koneksi Gemini"))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ui.Card)
                .border(1.dp, Ui.CardBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Tile.Purple.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = Tile.Purple, modifier = Modifier.size(19.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Gemini API Key",
                        color = Ui.Text,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (hasSavedKey) {
                            siriTr("Ключ сохранён на устройстве", "Saved privately on this device", "Tersimpan aman di perangkat ini")
                        } else {
                            siriTr("Получите бесплатный ключ в Google AI Studio", "Get a key in Google AI Studio", "Dapatkan API key di Google AI Studio")
                        },
                        color = if (hasSavedKey) Tile.Green else Ui.Sub,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                singleLine = true,
                placeholder = {
                    Text("AIza...", color = Ui.Sub.copy(alpha = 0.6f))
                },
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.testTag("siri_toggle_key_visibility"),
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showKey) {
                                    siriTr("Скрыть ключ", "Hide API key", "Sembunyikan API key")
                                } else {
                                    siriTr("Показать ключ", "Show API key", "Tampilkan API key")
                                },
                                tint = Ui.Sub,
                            )
                        }
                        if (apiKeyInput.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    apiKeyInput = ""
                                    SettingsRepo.update { copy(geminiApiKey = "") }
                                },
                                modifier = Modifier.testTag("siri_clear_key_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = siriTr("Очистить ключ", "Clear API key", "Hapus API key"),
                                    tint = Ui.Sub,
                                )
                            }
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { saveKey() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Ui.Primary,
                    unfocusedBorderColor = Ui.Outline,
                    focusedTextColor = Ui.Text,
                    unfocusedTextColor = Ui.Text,
                    cursorColor = Ui.Primary,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("siri_api_key_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (hasUnsavedChanges) Ui.Primary else Ui.IconBg)
                        .clickable(enabled = hasUnsavedChanges, role = Role.Button) { saveKey() }
                        .padding(vertical = 12.dp)
                        .testTag("siri_save_key_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (hasUnsavedChanges) {
                            siriTr("Сохранить ключ", "Save API Key", "Simpan API Key")
                        } else if (hasSavedKey) {
                            siriTr("Сохранено", "Saved", "Tersimpan")
                        } else {
                            siriTr("Введите ключ выше", "Enter key above", "Masukkan key di atas")
                        },
                        color = if (hasUnsavedChanges) Ui.OnPrimary else Ui.Sub,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Group {
            GroupItem(
                pos = Pos.Single,
                icon = Icons.Rounded.Memory,
                title = siriTr("Модель Gemini", "Gemini model", "Model Gemini"),
                subtitle = modelLabel(SiriConfig.sanitizeModel(s.geminiModel)),
                color = Tile.Indigo,
                onClick = { modelDialog = true },
            ) { Arrow() }
        }

        SectionHeader(siriTr("Голос и запуск", "Voice & triggers", "Suara & pemicu"))
        Group {
            GroupToggle(
                pos = Pos.First,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = siriTr("Озвучивать ответы Siri (TTS)", "Siri Voice Reply (TTS)", "Suara Jawaban Siri (TTS)"),
                subtitle = siriTr(
                    "Читать ответы Gemini вслух по предложениям",
                    "Read Gemini answers aloud sentence by sentence",
                    "Bacakan jawaban Gemini secara langsung per kalimat",
                ),
                checked = s.siriSpeakResponse,
                color = Tile.Teal,
            ) { value -> SettingsRepo.update { copy(siriSpeakResponse = value) } }

            GroupToggle(
                pos = Pos.Middle,
                icon = Icons.Rounded.Visibility,
                title = siriTr("Анализ экрана (Видит экран)", "Screen awareness", "Lihat layar saat dipanggil"),
                subtitle = siriTr(
                    "Siri видит открытый экран, чтобы отвечать на вопросы о нём",
                    "Allow Siri to read the current screen so you can ask about what's open",
                    "Izinkan Siri melihat layar yang dibuka agar bisa tanya tentang isi layar",
                ),
                checked = s.siriScreenContext,
                color = Tile.Blue,
            ) { value -> SettingsRepo.update { copy(siriScreenContext = value) } }

            GroupToggle(
                pos = Pos.Middle,
                icon = Icons.Rounded.TouchApp,
                title = siriTr("Долгое нажатие на пустой остров", "Long-press empty Dynamic Island", "Tahan lama pulau kosong"),
                subtitle = siriTr(
                    "Удерживайте пустую капсулу, чтобы мгновенно вызвать Siri AI",
                    "Hold the idle capsule to launch Siri AI instantly",
                    "Tahan kapsul kosong untuk memanggil Siri AI langsung",
                ),
                checked = s.siriIdleLongPress,
                color = Tile.Purple,
            ) { value -> SettingsRepo.update { copy(siriIdleLongPress = value) } }

            GroupItem(
                pos = Pos.Last,
                icon = if (micGranted) Icons.Rounded.CheckCircle else Icons.Rounded.Mic,
                title = siriTr("Разрешение микрофона", "Microphone permission", "Izin Mikrofon"),
                subtitle = if (micGranted) {
                    siriTr("Разрешено — голосовой ввод готов", "Granted — voice input is ready", "Diizinkan — input suara siap dipakai")
                } else {
                    siriTr("Нажмите, чтобы разрешить запись голоса", "Tap to grant voice input permission", "Ketuk untuk mengizinkan rekam suara")
                },
                color = if (micGranted) Tile.Green else Tile.Orange,
                onClick = {
                    if (micGranted) {
                        Perms.openAppDetails(context)
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
            ) { Arrow() }
        }

        SectionHeader(siriTr("Кнопка One-Tap AI и ассистент", "One-Tap AI Button & Assistant", "Tombol One-Tap AI & Asisten"))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ui.Card)
                .border(1.dp, Ui.CardBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = siriTr(
                    "• Infinix Hot 60 Pro / XOS: откройте настройки кнопки One-Tap AI → «Открыть приложение» → выберите «Siri Island».\n• Системный ассистент Android: выберите Dynamic Island как цифровой помощник по умолчанию.",
                    "• Infinix Hot 60 Pro / XOS: open One-Tap AI Button settings → Open App → pick \"Siri Island\".\n• Android Assistant: set Dynamic Island as your Default Digital Assistant.",
                    "• Infinix Hot 60 Pro / XOS: buka pengaturan tombol One-Tap AI → Buka Aplikasi → pilih \"Siri Island\".\n• Asisten Default Android: atur Dynamic Island sebagai Asisten Digital Default.",
                ),
                color = Ui.Sub,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 19.sp,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ui.IconBg)
                    .clickable(role = Role.Button) {
                        val opened = runCatching {
                            context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                        }.isSuccess
                        if (!opened) {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("siri_open_assistant_settings"),
            ) {
                Text(
                    text = siriTr("Открыть настройки ассистента Android", "Open Android Assistant settings", "Buka Pengaturan Asisten Android"),
                    color = Ui.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        SectionHeader(siriTr("Проверка", "Test", "Uji Coba"))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFC084FC), Color(0xFFF472B6)),
                    ),
                )
                .clickable(role = Role.Button) {
                    if (hasUnsavedChanges) saveKey()
                    if (!serviceRunning) {
                        Toast.makeText(
                            context,
                            siriTr(
                                "Сначала включите службу Dynamic Island на главном экране.",
                                "Turn on the Dynamic Island service on Home first.",
                                "Aktifkan layanan Dynamic Island di Beranda terlebih dahulu.",
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        IslandBus.openSiriAi()
                    }
                }
                .padding(vertical = 14.dp, horizontal = 14.dp)
                .testTag("test_siri_island_button"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = siriTr("Тест Siri Island", "Test Siri Island", "Tes Siri Island"),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (modelDialog) {
        ChoiceDialog(
            title = siriTr("Модель Gemini", "Gemini model", "Model Gemini"),
            options = SiriConfig.ALLOWED_MODELS,
            selected = SiriConfig.sanitizeModel(s.geminiModel),
            label = ::modelLabel,
            onPick = { model -> SettingsRepo.update { copy(geminiModel = SiriConfig.sanitizeModel(model)) } },
            onDismiss = { modelDialog = false },
        )
    }
}

private fun modelLabel(model: String): String = when (model) {
    "gemini-2.5-pro" -> "gemini-2.5-pro — ${siriTr("Глубокий анализ", "Higher reasoning", "Analisis lebih mendalam")}"
    else -> "gemini-2.5-flash — ${siriTr("Быстрый (рекомендуется)", "Fast (recommended)", "Cepat (disarankan)")}"
}
