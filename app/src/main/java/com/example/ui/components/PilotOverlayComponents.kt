package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AssistantState
import com.example.core.ConfirmationRequest
import com.example.core.DrawStroke
import com.example.core.DrawStrokePoint
import com.example.core.OverlayUiState
import com.example.core.PilotConfig
import com.example.core.PilotPreferences
import com.example.core.StepStatus
import com.example.core.TaskStep
import com.example.core.WorkMode
import com.example.ui.theme.PilotAmber
import com.example.ui.theme.PilotCoral
import com.example.ui.theme.PilotCyan
import com.example.ui.theme.PilotEmerald
import com.example.ui.theme.PilotSky

@Composable
fun stateColor(state: AssistantState): Color = when (state) {
    AssistantState.IDLE -> PilotSky
    AssistantState.LISTENING -> PilotCyan
    AssistantState.THINKING -> Color(0xFF06B6D4)
    AssistantState.ACTING -> PilotEmerald
    AssistantState.WAITING_CONFIRMATION -> PilotAmber
    AssistantState.STOPPED, AssistantState.ERROR -> PilotCoral
}

@Composable
fun stateLabel(state: AssistantState): String = when (state) {
    AssistantState.IDLE -> stringResource(R.string.state_idle)
    AssistantState.LISTENING -> stringResource(R.string.state_listening)
    AssistantState.THINKING -> stringResource(R.string.state_thinking)
    AssistantState.ACTING -> stringResource(R.string.state_acting)
    AssistantState.WAITING_CONFIRMATION -> stringResource(R.string.state_waiting_confirmation)
    AssistantState.STOPPED -> stringResource(R.string.state_stopped)
    AssistantState.ERROR -> stringResource(R.string.state_error)
}

/**
 * Animated Pilot status orb reflecting live engine state:
 * - Listening: breathing cyan ring
 * - Thinking: spinning arc
 * - Waiting confirmation: amber pulse
 * - Acting: active emerald glow
 */
@Composable
fun PilotStatusOrb(
    state: AssistantState,
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val accent = stateColor(state)
    val transition = rememberInfiniteTransition(label = "pilot_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (state == AssistantState.WAITING_CONFIRMATION) 650 else 1200,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            val glowFactor = when (state) {
                AssistantState.LISTENING,
                AssistantState.WAITING_CONFIRMATION,
                AssistantState.ACTING -> pulse
                else -> 0.55f
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.36f * glowFactor), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            drawCircle(
                color = accent.copy(alpha = 0.25f),
                radius = radius * 0.78f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            if (state == AssistantState.THINKING || state == AssistantState.ACTING) {
                drawArc(
                    color = accent,
                    startAngle = spin,
                    sweepAngle = if (state == AssistantState.THINKING) 110f else 220f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.78f, center.y - radius * 0.78f),
                    size = Size(radius * 1.56f, radius * 1.56f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                drawCircle(
                    color = accent.copy(alpha = if (state == AssistantState.IDLE) 0.55f else pulse),
                    radius = radius * 0.68f * (if (state == AssistantState.LISTENING) 0.92f + 0.1f * pulse else 1f),
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.size(size * 0.54f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                val icon = when (state) {
                    AssistantState.LISTENING -> Icons.Rounded.Mic
                    AssistantState.THINKING -> Icons.Rounded.AutoAwesome
                    AssistantState.ACTING -> Icons.Rounded.TouchApp
                    AssistantState.WAITING_CONFIRMATION -> Icons.Rounded.Shield
                    AssistantState.STOPPED -> Icons.Rounded.Stop
                    AssistantState.ERROR -> Icons.Rounded.ErrorOutline
                    AssistantState.IDLE -> Icons.Rounded.PlayArrow
                }
                Icon(
                    imageVector = icon,
                    contentDescription = stateLabel(state),
                    tint = accent,
                    modifier = Modifier.size(size * 0.28f)
                )
            }
        }
    }
}

/**
 * Interactive visual feedback & freehand drawing stage mirroring the real transparent overlay.
 * Renders smooth gliding cursor, tap ripple, highlight bounding box with label, swipe trail,
 * typing indicator, and user freehand strokes.
 */
@Composable
fun VisualFeedbackStage(
    overlayState: OverlayUiState,
    prefs: PilotPreferences,
    onStrokeAdded: (DrawStroke) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStroke = remember { mutableStateListOf<DrawStrokePoint>() }
    val cursorColor = Color(prefs.cursorColorArgb)
    val animCursorX by animateFloatAsState(
        targetValue = overlayState.cursorX,
        animationSpec = tween(durationMillis = prefs.animationSpeedMs, easing = FastOutSlowInEasing),
        label = "cursor_x"
    )
    val animCursorY by animateFloatAsState(
        targetValue = overlayState.cursorY,
        animationSpec = tween(durationMillis = prefs.animationSpeedMs, easing = FastOutSlowInEasing),
        label = "cursor_y"
    )

    val rippleTransition = rememberInfiniteTransition(label = "ripple")
    val rippleScale by rippleTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Restart),
        label = "ripple_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (overlayState.drawModeEnabled) cursorColor else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(22.dp)
            )
            .pointerInput(overlayState.drawModeEnabled) {
                if (overlayState.drawModeEnabled) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            activeStroke.clear()
                            activeStroke.add(
                                DrawStrokePoint(
                                    (offset.x / size.width).coerceIn(0f, 1f),
                                    (offset.y / size.height).coerceIn(0f, 1f)
                                )
                            )
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            activeStroke.add(
                                DrawStrokePoint(
                                    (change.position.x / size.width).coerceIn(0f, 1f),
                                    (change.position.y / size.height).coerceIn(0f, 1f)
                                )
                            )
                        },
                        onDragEnd = {
                            if (activeStroke.size >= 2) {
                                onStrokeAdded(DrawStroke(activeStroke.toList()))
                            }
                            activeStroke.clear()
                        }
                    )
                }
            }
    ) {
        // Subtle simulated phone wireframe backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridColor = Color.White.copy(alpha = 0.04f)
            val stepX = w / 8f
            val stepY = h / 5f
            for (i in 1 until 8) {
                drawLine(gridColor, Offset(i * stepX, 0f), Offset(i * stepX, h), strokeWidth = 1f)
            }
            for (j in 1 until 5) {
                drawLine(gridColor, Offset(0f, j * stepY), Offset(w, j * stepY), strokeWidth = 1f)
            }

            // Mock app card skeleton hint
            drawRoundRect(
                color = Color.White.copy(alpha = 0.05f),
                topLeft = Offset(w * 0.14f, h * 0.2f),
                size = Size(w * 0.72f, h * 0.26f),
                cornerRadius = CornerRadius(14.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.04f),
                topLeft = Offset(w * 0.14f, h * 0.54f),
                size = Size(w * 0.5f, h * 0.14f),
                cornerRadius = CornerRadius(10.dp.toPx())
            )

            // Draw highlight bounding box
            overlayState.activeHighlight?.let { hl ->
                val rectLeft = hl.boundsNormalized.left * w
                val rectTop = hl.boundsNormalized.top * h
                val rectW = hl.boundsNormalized.width() * w
                val rectH = hl.boundsNormalized.height() * h
                drawRoundRect(
                    color = cursorColor.copy(alpha = 0.14f),
                    topLeft = Offset(rectLeft, rectTop),
                    size = Size(rectW.coerceAtLeast(36f), rectH.coerceAtLeast(28f)),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )
                drawRoundRect(
                    color = cursorColor,
                    topLeft = Offset(rectLeft, rectTop),
                    size = Size(rectW.coerceAtLeast(36f), rectH.coerceAtLeast(28f)),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // Draw swipe trail arrow
            overlayState.activeSwipe?.let { sw ->
                val p1 = Offset(sw.fromNormalizedX * w, sw.fromNormalizedY * h)
                val p2 = Offset(sw.toNormalizedX * w, sw.toNormalizedY * h)
                drawLine(
                    brush = Brush.linearGradient(listOf(cursorColor.copy(alpha = 0.15f), cursorColor), p1, p2),
                    start = p1,
                    end = p2,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(cursorColor, radius = 6.dp.toPx(), center = p2)
            }

            // Draw saved freehand strokes
            val drawColor = PilotAmber
            overlayState.userStrokes.forEach { stroke ->
                if (stroke.points.size >= 2) {
                    val path = Path().apply {
                        moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
                        stroke.points.drop(1).forEach { pt ->
                            lineTo(pt.x * w, pt.y * h)
                        }
                    }
                    drawPath(
                        path = path,
                        color = drawColor,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // Active finger stroke
            if (activeStroke.size >= 2) {
                val path = Path().apply {
                    moveTo(activeStroke.first().x * w, activeStroke.first().y * h)
                    activeStroke.drop(1).forEach { pt -> lineTo(pt.x * w, pt.y * h) }
                }
                drawPath(
                    path = path,
                    color = drawColor.copy(alpha = 0.85f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Draw gliding virtual cursor & ripple
            if (prefs.visualFeedbackEnabled && (overlayState.cursorVisible || overlayState.assistantState == AssistantState.ACTING)) {
                val cx = animCursorX * w
                val cy = animCursorY * h
                val baseR = (prefs.cursorSizeDp / 2f).dp.toPx() * 0.65f
                if (overlayState.activeRipple != null) {
                    drawCircle(
                        color = cursorColor.copy(alpha = (1.6f - rippleScale).coerceIn(0f, 0.7f)),
                        radius = baseR * 1.4f * rippleScale,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                drawCircle(color = cursorColor.copy(alpha = 0.28f), radius = baseR * 1.4f, center = Offset(cx, cy))
                drawCircle(color = cursorColor, radius = baseR * 0.85f, center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = baseR * 0.32f, center = Offset(cx, cy))
            }
        }

        // Top overlay status label
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (overlayState.drawModeEnabled) Icons.Rounded.Brush else Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (overlayState.drawModeEnabled) PilotAmber else cursorColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = overlayState.activeHighlight?.label?.takeIf { it.isNotBlank() }
                            ?: if (overlayState.drawModeEnabled) "Parmağınla hedefi çiz…" else stringResource(R.string.visual_preview_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Typing live preview pill
        if (overlayState.isTypingActive && overlayState.typingPreviewText.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PilotCyan.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, PilotCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Yazılıyor: \"${overlayState.typingPreviewText}\"",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Screenshot thumbnail preview if taken via take_screenshot tool
        overlayState.lastScreenshotBitmap?.let { bmp ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PilotCyan),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(46.dp)
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Alınan ekran görüntüsü önizlemesi",
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
fun StepPlanList(
    steps: List<TaskStep>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEach { step ->
            val (icon, tint) = when (step.status) {
                StepStatus.COMPLETED -> Icons.Rounded.CheckCircle to PilotEmerald
                StepStatus.RUNNING -> Icons.Rounded.AutoAwesome to PilotCyan
                StepStatus.FAILED -> Icons.Rounded.ErrorOutline to PilotCoral
                else -> Icons.Rounded.RadioButtonUnchecked to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = step.status.name,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${step.index}. ${step.title}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (step.status == StepStatus.RUNNING) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (step.status == StepStatus.PENDING) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

/**
 * In-app Skydive floating bubble & expandable mini panel so users can always interact
 * with the live transcript, step plan, mode toggle, and stop control.
 */
@Composable
fun InAppSkydiveBubble(
    overlayState: OverlayUiState,
    onToggleExpand: () -> Unit,
    onStop: () -> Unit,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = stateColor(overlayState.assistantState)
    val isBackgroundMode = overlayState.workMode == WorkMode.BACKGROUND

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        AnimatedVisibility(
            visible = overlayState.isBubbleExpanded && !isBackgroundMode,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
                ),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.width(276.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = "${PilotConfig.APP_NAME} • ${stateLabel(overlayState.assistantState)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = accent
                            )
                        }
                        IconButton(
                            onClick = onToggleExpand,
                            modifier = Modifier.testTag("bubble_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Paneli kapat",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = overlayState.transcript.ifBlank {
                            overlayState.spokenReply.ifBlank { "Komut bekleniyor…" }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (overlayState.steps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        StepPlanList(steps = overlayState.steps.take(4))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = onStop,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = PilotCoral.copy(alpha = 0.2f),
                                contentColor = PilotCoral
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bubble_stop_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.stop_pilot), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onToggleMode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bubble_mode_button")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mod", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Draggable-style compact bubble button (full 48dp+ touch target)
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(if (isBackgroundMode) 1.dp else 2.dp, accent),
            shadowElevation = 8.dp,
            modifier = Modifier
                .size(if (isBackgroundMode) 48.dp else 56.dp)
                .clickable(onClick = onToggleExpand)
                .testTag("floating_pilot_bubble")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isBackgroundMode) Icons.Rounded.VisibilityOff else Icons.Rounded.AutoAwesome,
                    contentDescription = PilotConfig.APP_NAME,
                    tint = accent,
                    modifier = Modifier.size(if (isBackgroundMode) 18.dp else 24.dp)
                )
            }
        }
    }
}

/**
 * Mandatory explicit user confirmation card for critical actions
 * (messages, payments, deletions, account/settings changes, calls, sharing).
 */
@Composable
fun ConfirmationBanner(
    request: ConfirmationRequest,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        border = BorderStroke(1.5.dp, PilotAmber),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = PilotAmber,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Onay Gerekiyor • ${request.actionTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = request.summaryText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = request.riskReason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_reject_button")
                ) {
                    Text(stringResource(R.string.reject_action))
                }
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PilotAmber,
                        contentColor = Color(0xFF2B1700)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_approve_button")
                ) {
                    Text(stringResource(R.string.approve_action))
                }
            }
        }
    }
}
