package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AssistantState
import com.example.core.DrawStroke
import com.example.core.OverlayUiState
import com.example.core.PilotConfig
import com.example.core.PilotPreferences
import com.example.core.WorkMode
import com.example.data.MacroEntity
import com.example.data.TaskHistoryEntity
import com.example.ui.components.ConfirmationBanner
import com.example.ui.components.PilotStatusOrb
import com.example.ui.components.StepPlanList
import com.example.ui.components.VisualFeedbackStage
import com.example.ui.components.stateColor
import com.example.ui.components.stateLabel
import com.example.ui.theme.PilotAmber
import com.example.ui.theme.PilotCoral
import com.example.ui.theme.PilotCyan
import com.example.ui.theme.PilotEmerald

@Composable
fun HomeScreen(
    prefs: PilotPreferences,
    overlayState: OverlayUiState,
    macros: List<MacroEntity>,
    recentTasks: List<TaskHistoryEntity>,
    onStartVoice: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onCancelResume: () -> Unit,
    onApproveConfirmation: (String) -> Unit,
    onRejectConfirmation: (String) -> Unit,
    onToggleMode: () -> Unit,
    onToggleDrawMode: () -> Unit,
    onStrokeAdded: (DrawStroke) -> Unit,
    onClearStrokes: () -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var commandInput by remember { mutableStateOf("") }
    val isBusy = overlayState.assistantState == AssistantState.LISTENING ||
        overlayState.assistantState == AssistantState.THINKING ||
        overlayState.assistantState == AssistantState.ACTING
    val accent = stateColor(overlayState.assistantState)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = PilotConfig.APP_NAME,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (prefs.language.startsWith("en")) PilotConfig.SLOGAN_EN else PilotConfig.SLOGAN_TR,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clickable(onClick = onToggleMode)
                        .testTag("mode_chip_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Mod değiştir",
                            tint = PilotCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (prefs.workMode == WorkMode.ON_SCREEN) {
                                stringResource(R.string.mode_on_screen)
                            } else {
                                stringResource(R.string.mode_background)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Hero Status Cockpit Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                                radius = 520f
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PilotStatusOrb(state = overlayState.assistantState, size = 96.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stateLabel(overlayState.assistantState),
                            style = MaterialTheme.typography.headlineSmall,
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = overlayState.spokenReply.ifBlank {
                                "Uyandırma kelimesi: \"${prefs.wakeWord}\""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { if (isBusy) onStop() else onStartVoice() },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isBusy) PilotCoral else MaterialTheme.colorScheme.primary,
                                    contentColor = if (isBusy) Color.White else MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("start_stop_pilot_button")
                            ) {
                                Icon(
                                    imageVector = if (isBusy) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBusy) stringResource(R.string.stop_pilot) else stringResource(R.string.start_pilot),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            FilledTonalButton(
                                onClick = onToggleSystemOverlay,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("system_overlay_toggle_button")
                            ) {
                                Icon(Icons.Rounded.Layers, contentDescription = "Kayan baloncuk", modifier = Modifier.size(20.dp))
                            }
                        }

                        // Compact service status pills
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusMiniPill(
                                label = "Erişilebilirlik",
                                active = overlayState.isAccessibilityConnected
                            )
                            StatusMiniPill(
                                label = "Baloncuk",
                                active = overlayState.isSystemOverlayRunning
                            )
                            StatusMiniPill(
                                label = "Ekran Akışı",
                                active = overlayState.isScreenCaptureActive
                            )
                        }
                    }
                }
            }
        }

        // Critical action confirmation banner (if pending)
        overlayState.pendingConfirmation?.let { req ->
            item {
                ConfirmationBanner(
                    request = req,
                    onApprove = { onApproveConfirmation(req.id) },
                    onReject = { onRejectConfirmation(req.id) }
                )
            }
        }

        // Instant touch-stop resume prompt
        if (overlayState.showResumePrompt) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, PilotCoral.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.resume_prompt),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Ekrana dokunduğun için otomasyon durduruldu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onCancelResume) {
                                Text(stringResource(R.string.cancel_action))
                            }
                            Button(onClick = onResume) {
                                Text(stringResource(R.string.resume_action))
                            }
                        }
                    }
                }
            }
        }

        // Sensitive field user-input notice
        overlayState.sensitiveInputNotice?.let { notice ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    border = BorderStroke(1.dp, PilotAmber)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = PilotAmber)
                        Text(notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }

        // Error message (transparent Firebase / runtime error propagation)
        overlayState.errorMessage?.let { err ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        // Direct command input row
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    placeholder = { Text(stringResource(R.string.command_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PilotCyan,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input_field")
                )
                FilledIconButton(
                    onClick = {
                        if (commandInput.isNotBlank()) {
                            onSubmitCommand(commandInput)
                            commandInput = ""
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("send_command_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.send_command))
                }
            }
        }

        // Visual feedback cursor & freehand drawing stage
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.visual_preview_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (overlayState.userStrokes.isNotEmpty()) {
                            IconButton(onClick = onClearStrokes) {
                                Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.clear_drawing), modifier = Modifier.size(18.dp))
                            }
                        }
                        FilledTonalButton(
                            onClick = onToggleDrawMode,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (overlayState.drawModeEnabled) PilotAmber.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (overlayState.drawModeEnabled) PilotAmber else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("draw_mode_toggle_button")
                        ) {
                            Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (overlayState.drawModeEnabled) stringResource(R.string.draw_mode_on) else stringResource(R.string.draw_mode_off),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
                VisualFeedbackStage(
                    overlayState = overlayState,
                    prefs = prefs,
                    onStrokeAdded = onStrokeAdded
                )
            }
        }

        // Active Multi-Step Task Plan
        item {
            AnimatedVisibility(visible = overlayState.steps.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, PilotCyan.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.active_plan),
                            style = MaterialTheme.typography.titleMedium,
                            color = PilotCyan
                        )
                        if (overlayState.activeCommand.isNotBlank()) {
                            Text(
                                text = "\"${overlayState.activeCommand}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        StepPlanList(steps = overlayState.steps)
                    }
                }
            }
        }

        // Quick Macros row
        item {
            Text(
                text = stringResource(R.string.quick_macros),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(macros, key = { it.id }) { macro ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .width(172.dp)
                            .clickable { onSubmitCommand(macro.commandPrompt) }
                            .testTag("macro_card_${macro.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = PilotCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = macro.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = macro.commandPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recent Tasks
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recent_tasks),
                    style = MaterialTheme.typography.titleMedium
                )
                if (recentTasks.isNotEmpty()) {
                    Text(
                        text = "Tümünü gör",
                        style = MaterialTheme.typography.labelLarge,
                        color = PilotCyan,
                        modifier = Modifier.clickable(onClick = onOpenHistory)
                    )
                }
            }
        }

        if (recentTasks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(stringResource(R.string.empty_tasks_title), style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.empty_tasks_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recentTasks.take(3), key = { it.id }) { task ->
                TaskCompactRow(task = task, onRun = { onSubmitCommand(task.command) })
            }
        }
    }
}

@Composable
private fun StatusMiniPill(label: String, active: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (active) PilotEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (active) PilotEmerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) PilotEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TaskCompactRow(task: TaskHistoryEntity, onRun: () -> Unit) {
    val badgeColor = when (task.status) {
        "SUCCESS" -> PilotEmerald
        "CANCELLED" -> PilotAmber
        "FAILED" -> PilotCoral
        else -> PilotCyan
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (task.status == "SUCCESS") Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.command,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = task.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRun) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Tekrar çalıştır", tint = PilotCyan)
            }
        }
    }
}
