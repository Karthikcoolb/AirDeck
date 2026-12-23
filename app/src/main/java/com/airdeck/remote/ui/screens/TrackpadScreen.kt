package com.airdeck.remote.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdeck.remote.hid.HidDescriptor
import com.airdeck.remote.hid.PointerProcessor
import com.airdeck.remote.model.AppSettings
import com.airdeck.remote.ui.theme.AirDeckColors
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun TrackpadScreen(
    settings: AppSettings,
    isConnected: Boolean,
    isDragLocked: Boolean,
    onMoveCursor: (dx: Int, dy: Int) -> Unit,
    onScroll: (vertical: Int, horizontal: Int) -> Unit,
    onClickLeft: () -> Unit,
    onClickRight: () -> Unit,
    onClickMiddle: () -> Unit,
    onSetButtonPressed: (buttonMask: Int, pressed: Boolean) -> Unit,
    onToggleDragLock: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onPressEsc: () -> Unit,
    onOpenConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val currentSettings by rememberUpdatedState(settings)
    var precisionMode by remember { mutableStateOf(false) }
    val currentPrecision by rememberUpdatedState(precisionMode)
    val pointerProcessor = remember { PointerProcessor() }
    var touchPoint by remember { mutableStateOf<Offset?>(null) }
    var secondTouchPoint by remember { mutableStateOf<Offset?>(null) }
    var lastTapTimeMs by remember { mutableStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }

    fun haptic(strong: Boolean = false) {
        if (!currentSettings.hapticFeedback) return
        val code = if (strong) {
            HapticFeedbackConstants.CONTEXT_CLICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(code)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick action strip above trackpad
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickChip(
                label = if (isDragLocked) "Dragging" else "Drag",
                icon = if (isDragLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                active = isDragLocked,
                onClick = {
                    haptic(strong = true)
                    onToggleDragLock()
                },
                modifier = Modifier.weight(1f)
            )
            QuickChip(
                label = if (precisionMode) "Fine" else "Normal",
                icon = Icons.Rounded.CenterFocusWeak,
                active = precisionMode,
                onClick = {
                    haptic()
                    precisionMode = !precisionMode
                },
                modifier = Modifier.weight(1f)
            )
            QuickChip(
                label = "Type",
                icon = Icons.Rounded.Keyboard,
                active = false,
                onClick = {
                    haptic()
                    onOpenKeyboard()
                },
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AirDeckColors.SurfaceElevated)
                    .border(1.dp, AirDeckColors.Border, RoundedCornerShape(12.dp))
                    .clickable {
                        haptic()
                        onPressEsc()
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Esc",
                    color = AirDeckColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Main Trackpad surface + right-edge scroll bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(AirDeckColors.Surface)
                    .border(
                        width = 1.dp,
                        color = if (touchPoint != null) AirDeckColors.Primary.copy(alpha = 0.55f) else AirDeckColors.Border,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val downTime = firstDown.uptimeMillis
                            val startPos = firstDown.position
                            var maxPointers = 1
                            var totalTravel = 0f
                            var doubleTapDragActive = false
                            var lastTwoFingerCentroid: Offset? = null

                            val sinceLastTap = downTime - lastTapTimeMs
                            val distFromLastTap = hypot(
                                startPos.x - lastTapPos.x,
                                startPos.y - lastTapPos.y
                            )
                            if (currentSettings.tapToClick && sinceLastTap in 40L..260L && distFromLastTap < 60f) {
                                doubleTapDragActive = true
                                onSetButtonPressed(HidDescriptor.BUTTON_LEFT, true)
                                haptic(strong = true)
                            }

                            pointerProcessor.reset()
                            touchPoint = startPos
                            secondTouchPoint = null

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break

                                if (pressed.size > maxPointers) {
                                    maxPointers = pressed.size
                                    if (maxPointers >= 2 && doubleTapDragActive) {
                                        doubleTapDragActive = false
                                        onSetButtonPressed(HidDescriptor.BUTTON_LEFT, false)
                                    }
                                }

                                if (pressed.size == 1 && maxPointers == 1) {
                                    val p = pressed[0]
                                    val delta = p.positionChange()
                                    touchPoint = p.position
                                    secondTouchPoint = null

                                    val dist = hypot(delta.x, delta.y)
                                    totalTravel += dist
                                    if (dist > 0.01f && (totalTravel > 4f || doubleTapDragActive)) {
                                        val (sendX, sendY) = pointerProcessor.processMove(
                                            rawDx = delta.x,
                                            rawDy = delta.y,
                                            sensitivity = currentSettings.pointerSensitivity,
                                            precisionMode = currentPrecision
                                        )
                                        if (sendX != 0 || sendY != 0) {
                                            onMoveCursor(sendX, sendY)
                                        }
                                    }
                                    p.consume()
                                } else if (pressed.size >= 2) {
                                    val p0 = pressed[0]
                                    val p1 = pressed[1]
                                    touchPoint = p0.position
                                    secondTouchPoint = p1.position

                                    val centroid = Offset(
                                        (p0.position.x + p1.position.x) / 2f,
                                        (p0.position.y + p1.position.y) / 2f
                                    )
                                    val prev = lastTwoFingerCentroid
                                    if (prev != null) {
                                        val dx = centroid.x - prev.x
                                        val dy = centroid.y - prev.y
                                        totalTravel += hypot(dx, dy)
                                        val (stepV, stepH) = pointerProcessor.processScroll(
                                            rawDx = dx,
                                            rawDy = dy,
                                            scrollSpeed = currentSettings.scrollSpeed
                                        )
                                        if (stepV != 0 || stepH != 0) {
                                            onScroll(stepV, stepH)
                                        }
                                    }
                                    lastTwoFingerCentroid = centroid
                                    p0.consume()
                                    p1.consume()
                                }

                                if (event.type == PointerEventType.Release && pressed.size == 1) {
                                    lastTwoFingerCentroid = null
                                }
                            }

                            val elapsed = android.os.SystemClock.uptimeMillis() - downTime
                            touchPoint = null
                            secondTouchPoint = null

                            if (doubleTapDragActive) {
                                onSetButtonPressed(HidDescriptor.BUTTON_LEFT, false)
                                lastTapTimeMs = 0L
                            } else if (totalTravel < 18f && elapsed < 350L) {
                                if (maxPointers == 1 && currentSettings.tapToClick) {
                                    onClickLeft()
                                    haptic()
                                    lastTapTimeMs = android.os.SystemClock.uptimeMillis()
                                    lastTapPos = startPos
                                } else if (maxPointers == 2 && currentSettings.twoFingerRightClick) {
                                    onClickRight()
                                    haptic(strong = true)
                                    lastTapTimeMs = 0L
                                }
                            }
                        }
                    }
            ) {
                // Subtle hardware dot-grid texture + active glow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val spacing = 34.dp.toPx()
                    val dotRadius = 1.3.dp.toPx()
                    val dotColor = AirDeckColors.TextMuted.copy(alpha = 0.22f)
                    var y = spacing * 0.6f
                    while (y < size.height - spacing * 0.3f) {
                        var x = spacing * 0.6f
                        while (x < size.width - spacing * 0.3f) {
                            drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
                            x += spacing
                        }
                        y += spacing
                    }

                    touchPoint?.let { pos ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AirDeckColors.Primary.copy(alpha = 0.26f),
                                    Color.Transparent
                                ),
                                center = pos,
                                radius = 78.dp.toPx()
                            ),
                            center = pos,
                            radius = 78.dp.toPx()
                        )
                        drawCircle(
                            color = AirDeckColors.Primary.copy(alpha = 0.65f),
                            radius = 6.dp.toPx(),
                            center = pos
                        )
                    }
                    secondTouchPoint?.let { pos ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AirDeckColors.Primary.copy(alpha = 0.20f),
                                    Color.Transparent
                                ),
                                center = pos,
                                radius = 64.dp.toPx()
                            ),
                            center = pos,
                            radius = 64.dp.toPx()
                        )
                        drawCircle(
                            color = AirDeckColors.Primary.copy(alpha = 0.55f),
                            radius = 5.dp.toPx(),
                            center = pos
                        )
                    }
                }

                // Helpful centered overlay when disconnected or gentle gesture legend when connected
                if (!isConnected) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(18.dp))
                            .background(AirDeckColors.SurfaceElevated.copy(alpha = 0.92f))
                            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(18.dp))
                            .clickable { onOpenConnect() }
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No PC connected",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap to pair or connect via Bluetooth",
                            color = AirDeckColors.Primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Text(
                        text = "1-finger move • Tap click • 2-finger scroll & right-click",
                        color = AirDeckColors.TextMuted.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp, start = 12.dp, end = 12.dp)
                    )
                }
            }

            // Dedicated right-edge vertical scroll strip for effortless 1-thumb scrolling
            ScrollStrip(
                scrollSpeed = settings.scrollSpeed,
                onScroll = { v -> onScroll(v, 0) },
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
            )
        }

        // Physical tactile mouse button bar (Left / Middle / Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MouseButton(
                label = "LEFT",
                isActive = isDragLocked,
                onPressChanged = { pressed ->
                    haptic(strong = pressed)
                    onSetButtonPressed(HidDescriptor.BUTTON_LEFT, pressed)
                },
                modifier = Modifier.weight(1.35f)
            )
            MouseButton(
                label = "MID",
                isActive = false,
                onPressChanged = { pressed ->
                    haptic()
                    if (pressed) {
                        onClickMiddle()
                    }
                },
                modifier = Modifier.weight(0.65f)
            )
            MouseButton(
                label = "RIGHT",
                isActive = false,
                onPressChanged = { pressed ->
                    haptic(strong = pressed)
                    onSetButtonPressed(HidDescriptor.BUTTON_RIGHT, pressed)
                },
                modifier = Modifier.weight(1.35f)
            )
        }
    }
}

@Composable
private fun ScrollStrip(
    scrollSpeed: Float,
    onScroll: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSpeed by rememberUpdatedState(scrollSpeed)
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) AirDeckColors.PrimaryContainer else AirDeckColors.Surface)
            .border(
                1.dp,
                if (active) AirDeckColors.Primary.copy(alpha = 0.6f) else AirDeckColors.Border,
                RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                var accum: Float
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    accum = 0f
                    var lastY = down.position.y
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.pressed } ?: break
                        val dy = change.position.y - lastY
                        lastY = change.position.y
                        accum += dy * currentSpeed * 0.085f
                        val steps = accum.roundToInt()
                        if (steps != 0) {
                            accum -= steps
                            onScroll(steps)
                        }
                        change.consume()
                    }
                    active = false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.SwapVert,
            contentDescription = "Scroll strip",
            tint = if (active) AirDeckColors.Primary else AirDeckColors.TextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun QuickChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (active) AirDeckColors.PrimaryContainer else AirDeckColors.SurfaceElevated,
        label = "chipBg"
    )
    val border by animateColorAsState(
        targetValue = if (active) AirDeckColors.Primary else AirDeckColors.Border,
        label = "chipBorder"
    )
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) AirDeckColors.Primary else AirDeckColors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (active) AirDeckColors.Primary else AirDeckColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun MouseButton(
    label: String,
    isActive: Boolean,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val highlighted = pressed || isActive

    val bg by animateColorAsState(
        targetValue = if (highlighted) AirDeckColors.PrimaryContainer else AirDeckColors.SurfaceElevated,
        label = "mouseBtnBg"
    )
    val border by animateColorAsState(
        targetValue = if (highlighted) AirDeckColors.Primary else AirDeckColors.Border,
        label = "mouseBtnBorder"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(AirDeckColors.Primary)
                )
            }
            Text(
                text = label,
                color = if (highlighted) AirDeckColors.Primary else AirDeckColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
        }
    }
}
