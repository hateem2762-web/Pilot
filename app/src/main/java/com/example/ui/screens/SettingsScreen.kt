package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ConfirmationLevel
import com.example.core.PilotConfig
import com.example.core.PilotPreferences
import com.example.core.ThemeMode
import com.example.core.WorkMode
import com.example.data.AppProfileEntity
import com.example.data.ContextMemoryEntity
import com.example.data.MacroEntity
import com.example.data.SafetyLogEntity
import com.example.ui.theme.PilotAmber
import com.example.ui.theme.PilotCoral
import com.example.ui.theme.PilotCyan
import com.example.ui.theme.PilotEmerald

@Composable
fun SettingsScreen(
    prefs: PilotPreferences,
    macros: List<MacroEntity>,
    safetyLogs: List<SafetyLogEntity>,
    appProfiles: List<AppProfileEntity>,
    contextMemory: List<ContextMemoryEntity>,
    onSetWorkMode: (WorkMode) -> Unit,
    onSetWakeWord: (String) -> Unit,
    onToggleWakeListening: (Boolean) -> Unit,
    onSetConfirmationLevel: (ConfirmationLevel) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetVoiceOutput: (Boolean) -> Unit,
    onSetVisualFeedback: (Boolean) -> Unit,
    onSetCursorColor: (Long) -> Unit,
    onSetCursorSize: (Float) -> Unit,
    onSetAnimationSpeed: (Int) -> Unit,
    onSetLogging: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetScreenReaderMode: (Boolean) -> Unit,
    onSetBatterySaver: (Boolean) -> Unit,
    onSetCarVoiceOnly: (Boolean) -> Unit,
    onToggleTrustedApp: (String) -> Unit,
    onAddMacro: (String, String, String) -> Unit,
    onDeleteMacro: (Long) -> Unit,
    onClearLogs: () -> Unit,
    onAddMemory: (String, String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    userEmail: String? = null,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var wakeWordDraft by remember(prefs.wakeWord) { mutableStateOf(prefs.wakeWord) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showLogsDialog by remember { mutableStateOf(false) }
    var showAddMacroDialog by remember { mutableStateOf(false) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var showProfilesDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Section 1: Working Mode & Wake Word
        item {
            SettingsCard(title = stringResource(R.string.section_general)) {
                Text("Çalışma Modu", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.workMode == WorkMode.ON_SCREEN,
                        onClick = { onSetWorkMode(WorkMode.ON_SCREEN) },
                        label = { Text(stringResource(R.string.mode_on_screen)) }
                    )
                    FilterChip(
                        selected = prefs.workMode == WorkMode.BACKGROUND,
                        onClick = { onSetWorkMode(WorkMode.BACKGROUND) },
                        label = { Text(stringResource(R.string.mode_background)) }
                    )
                }
                Text(
                    text = if (prefs.workMode == WorkMode.ON_SCREEN) {
                        stringResource(R.string.mode_on_screen_desc)
                    } else {
                        stringResource(R.string.mode_background_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text("Uyandırma Kelimesi (Cihaz üstü)", style = MaterialTheme.typography.titleSmall)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = wakeWordDraft,
                        onValueChange = { wakeWordDraft = it },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wake_word_input")
                    )
                    Button(onClick = { onSetWakeWord(wakeWordDraft) }) {
                        Text(stringResource(R.string.save_button))
                    }
                }

                SettingsSwitchRow(
                    title = "Uyandırma Dinleyicisi",
                    subtitle = "Oturum açılana kadar ses buluta gitmez.",
                    checked = prefs.wakeWordListeningEnabled,
                    onCheckedChange = onToggleWakeListening
                )
            }
        }

        // Section 2: Safety & Approvals
        item {
            SettingsCard(title = stringResource(R.string.section_safety)) {
                Text("Onay Seviyesi", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ConfirmationLevel.entries.forEach { level ->
                        val label = when (level) {
                            ConfirmationLevel.ALWAYS_ASK -> stringResource(R.string.confirm_always)
                            ConfirmationLevel.CRITICAL_ONLY -> stringResource(R.string.confirm_critical)
                            ConfirmationLevel.TRUSTED_APPS_SKIP -> stringResource(R.string.confirm_trusted)
                        }
                        FilterChip(
                            selected = prefs.confirmationLevel == level,
                            onClick = { onSetConfirmationLevel(level) },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Güvenilir Uygulamalar", style = MaterialTheme.typography.titleSmall)
                appProfiles.forEach { profile ->
                    val trusted = profile.packageName in prefs.trustedApps
                    SettingsSwitchRow(
                        title = profile.displayName,
                        subtitle = profile.packageName,
                        checked = trusted,
                        onCheckedChange = { onToggleTrustedApp(profile.packageName) }
                    )
                }
            }
        }

        // Section 3: Visual Feedback (Cursor & Drawing)
        item {
            SettingsCard(title = stringResource(R.string.section_visual)) {
                SettingsSwitchRow(
                    title = "Görsel Geri Bildirim",
                    subtitle = "Sanal imleç, dokunma halkası ve vurgu kutularını göster.",
                    checked = prefs.visualFeedbackEnabled,
                    onCheckedChange = onSetVisualFeedback
                )
                Text("İmleç Rengi", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PilotConfig.CURSOR_COLORS.forEach { argb ->
                        val selected = prefs.cursorColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onSetCursorColor(argb) }
                        )
                    }
                }
                Text("İmleç Boyutu: ${prefs.cursorSizeDp.toInt()} dp", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = prefs.cursorSizeDp,
                    onValueChange = onSetCursorSize,
                    valueRange = 18f..42f
                )
                Text("Animasyon Hızı: ${prefs.animationSpeedMs} ms", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = prefs.animationSpeedMs.toFloat(),
                    onValueChange = { onSetAnimationSpeed(it.toInt()) },
                    valueRange = 180f..550f
                )
            }
        }

        // Section 4: Intelligence, Macros, App Profiles & Context Memory
        item {
            SettingsCard(title = stringResource(R.string.section_intelligence)) {
                SettingsActionRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Makrolar (${macros.size})",
                    subtitle = "Sık kullanılan çok adımlı komutları yönet.",
                    actionLabel = stringResource(R.string.add_button),
                    onClick = { showAddMacroDialog = true }
                )
                macros.forEach { macro ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(macro.name, style = MaterialTheme.typography.bodyMedium)
                            Text("\"${macro.triggerPhrase}\"", style = MaterialTheme.typography.labelSmall, color = PilotCyan)
                        }
                        IconButton(onClick = { onDeleteMacro(macro.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Makro sil", tint = PilotCoral, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsActionRow(
                    icon = Icons.Rounded.Memory,
                    title = "Bağlam Hafızası (${contextMemory.size})",
                    subtitle = "Cihaz üstü kişi takma adları ve kişisel tercihler.",
                    actionLabel = stringResource(R.string.add_button),
                    onClick = { showAddMemoryDialog = true }
                )
                contextMemory.forEach { mem ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${mem.keyLabel}: ${mem.valueText}", style = MaterialTheme.typography.bodySmall)
                            Text(mem.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteMemory(mem.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hafıza kaydını sil", tint = PilotCoral, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsActionRow(
                    icon = Icons.Rounded.Apps,
                    title = "Uygulama Profilleri (${appProfiles.size})",
                    subtitle = "WhatsApp, Chrome, Spotify davranış ipuçları.",
                    actionLabel = "Gör",
                    onClick = { showProfilesDialog = true }
                )
            }
        }

        // Section 5: Voice, Language, Theme & Accessibility Extras
        item {
            SettingsCard(title = stringResource(R.string.section_appearance)) {
                Text(stringResource(R.string.theme_label), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.DARK -> stringResource(R.string.theme_dark)
                            ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                            ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                        }
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }

                Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.language == "tr",
                        onClick = { onSetLanguage("tr") },
                        label = { Text("Türkçe") }
                    )
                    FilterChip(
                        selected = prefs.language == "en",
                        onClick = { onSetLanguage("en") },
                        label = { Text("English") }
                    )
                }

                SettingsSwitchRow(
                    title = "Sesli Yanıt (TTS)",
                    subtitle = "Barge-in destekli sesli özetler.",
                    checked = prefs.voiceOutputEnabled,
                    onCheckedChange = onSetVoiceOutput
                )
                SettingsSwitchRow(
                    title = "Pil ve Veri Tasarrufu",
                    subtitle = "Ekran değişmiyorsa akışı kıs, boşta oturumu uyut.",
                    checked = prefs.batterySaverEnabled,
                    onCheckedChange = onSetBatterySaver
                )
                SettingsSwitchRow(
                    title = "Ekran Okuyucu Modu",
                    subtitle = "Görme engelliler için detaylı sesli bildirimler.",
                    checked = prefs.screenReaderMode,
                    onCheckedChange = onSetScreenReaderMode
                )
                SettingsSwitchRow(
                    title = "Araç / Kilit Ekranı Ses Modu",
                    subtitle = "Sadece sesli kullanım önceliği (Android Auto).",
                    checked = prefs.carVoiceOnlyMode,
                    onCheckedChange = onSetCarVoiceOnly
                )
            }
        }

        // Section 6: Privacy, Logs & Play Policy Disclosure
        item {
            SettingsCard(title = stringResource(R.string.section_privacy)) {
                SettingsSwitchRow(
                    title = "Güvenlik ve Araç Logları",
                    subtitle = "Her araç çağrısını ve onayı yerel olarak kaydet.",
                    checked = prefs.loggingEnabled,
                    onCheckedChange = onSetLogging
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showLogsDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Logları Gör (${safetyLogs.size})")
                    }
                    OutlinedButton(
                        onClick = { showPolicyDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Play Beyanı")
                    }
                }
            }
        }

        // Section 7: Firebase Account & Cloud Sync
        item {
            SettingsCard(title = stringResource(R.string.account_section)) {
                Text(
                    text = stringResource(R.string.cloud_connected),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PilotEmerald
                )
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Text(stringResource(R.string.sign_out_button), color = PilotCoral)
                }
            }
        }
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            icon = { Icon(Icons.Rounded.Policy, contentDescription = null, tint = PilotCyan) },
            title = { Text(stringResource(R.string.play_policy_title)) },
            text = {
                Text(
                    text = PilotConfig.PLAY_ACCESSIBILITY_JUSTIFICATION + "\n\n" + stringResource(R.string.flag_secure_notice),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = false }) { Text("Tamam") }
            }
        )
    }

    if (showLogsDialog) {
        AlertDialog(
            onDismissRequest = { showLogsDialog = false },
            title = { Text("Güvenlik ve Araç Logları") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (safetyLogs.isEmpty()) {
                        Text("Henüz kayıt yok.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        safetyLogs.take(12).forEach { log ->
                            Text(
                                text = "[${log.decision}] ${log.toolName}: ${log.detail}",
                                style = MaterialTheme.typography.labelSmall,
                                color = when (log.decision) {
                                    "APPROVED", "ALLOWED" -> PilotEmerald
                                    "BLOCKED_SENSITIVE" -> PilotAmber
                                    else -> PilotCoral
                                }
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { onClearLogs() }) {
                    Text(stringResource(R.string.clear_logs), color = PilotCoral)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLogsDialog = false }) { Text("Kapat") }
            }
        )
    }

    if (showProfilesDialog) {
        AlertDialog(
            onDismissRequest = { showProfilesDialog = false },
            title = { Text("Uygulama Profilleri") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    appProfiles.forEach { p ->
                        Column {
                            Text(p.displayName, style = MaterialTheme.typography.titleSmall, color = PilotCyan)
                            Text(p.behaviorHint, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProfilesDialog = false }) { Text("Kapat") }
            }
        )
    }

    if (showAddMacroDialog) {
        var name by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf("") }
        var cmd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMacroDialog = false },
            title = { Text("Yeni Makro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Makro adı") }, singleLine = true)
                    OutlinedTextField(trigger, { trigger = it }, label = { Text("Kısayol kelimesi") }, singleLine = true)
                    OutlinedTextField(cmd, { cmd = it }, label = { Text("Çok adımlı komut") })
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMacroDialog = false }) { Text(stringResource(R.string.cancel_action)) }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && cmd.isNotBlank()) {
                        onAddMacro(name, trigger.ifBlank { name }, cmd)
                        showAddMacroDialog = false
                    }
                }) { Text(stringResource(R.string.save_button)) }
            }
        )
    }

    if (showAddMemoryDialog) {
        var key by remember { mutableStateOf("") }
        var value by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            title = { Text("Bağlam Hafızasına Ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(key, { key = it }, label = { Text("Takma ad / Başlık (örn: Annem)") }, singleLine = true)
                    OutlinedTextField(value, { value = it }, label = { Text("Bilgi / Tercih") })
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) { Text(stringResource(R.string.cancel_action)) }
            },
            confirmButton = {
                Button(onClick = {
                    if (key.isNotBlank() && value.isNotBlank()) {
                        onAddMemory(key, value, "Kişi")
                        showAddMemoryDialog = false
                    }
                }) { Text(stringResource(R.string.save_button)) }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PilotCyan)
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = PilotCyan, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onClick) {
            Text(actionLabel)
        }
    }
}
