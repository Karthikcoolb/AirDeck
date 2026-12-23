package com.airdeck.remote.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdeck.remote.hid.HidKeyCodes
import com.airdeck.remote.model.AppSettings
import com.airdeck.remote.ui.theme.AirDeckColors

@Composable
fun AirMouseScreen(
    settings: AppSettings,
    isConnected: Boolean,
    gyroSupported: Boolean,
    isAirMouseActive: Boolean,
    isCalibrating: Boolean,
    onSetAirMouseActive: (Boolean) -> Unit,
    onCalibrate: () -> Unit,
    onClickLeft: () -> Unit,
    onClickRight: () -> Unit,
    onScroll: (vertical: Int) -> Unit,
    onPressKey: (Int) -> Unit,
    onSendMediaKey: (Int) -> Unit,
    onOpenConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var holdMode by remember { mutableStateOf(true) }

    fun haptic(strong: Boolean = false) {
        if (!settings.hapticFeedback) return
        view.performHapticFeedback(
            if (strong) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Air Mouse (LG Magic Remote style) Hero Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AirDeckColors.Surface)
                .border(
                    width = 1.dp,
                    color = if (isAirMouseActive) AirDeckColors.Primary else AirDeckColors.Border,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !gyroSupported -> AirDeckColors.Danger
                                    isCalibrating -> AirDeckColors.Warning
                                    isAirMouseActive -> AirDeckColors.Primary
                                    else -> AirDeckColors.TextMuted
                                }
                            )
                    )
                    Text(
                        text = when {
                            !gyroSupported -> "NO GYRO"
                            isCalibrating -> "CALIBRATING…"
                            isAirMouseActive -> "GYRO ACTIVE"
                            else -> "AIR MOUSE"
                        },
                        color = if (isAirMouseActive) AirDeckColors.Primary else AirDeckColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                }

                // Hold vs Toggle switch
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AirDeckColors.Background)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AirModePill("Hold", selected = holdMode) {
                        holdMode = true
                        onSetAirMouseActive(false)
                    }
                    AirModePill("Toggle", selected = !holdMode) {
                        holdMode = false
                    }
                }
            }

            if (!gyroSupported) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AirDeckColors.SurfaceElevated)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "No gyroscope sensor detected",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "You can still use the TV D-Pad, Back, Home, and Volume controls below, or switch to the Trackpad tab.",
                        color = AirDeckColors.TextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Big ergonomic air-pointer trigger ring
                val ringBg by animateColorAsState(
                    targetValue = if (isAirMouseActive) AirDeckColors.PrimaryContainer else AirDeckColors.SurfaceElevated,
                    label = "airRingBg"
                )
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .clip(CircleShape)
                        .background(
                            brush = if (isAirMouseActive) {
                                Brush.radialGradient(
                                    colors = listOf(
                                        AirDeckColors.Primary.copy(alpha = 0.34f),
                                        ringBg
                                    )
                                )
                            } else {
                                Brush.radialGradient(colors = listOf(ringBg, ringBg))
                            }
                        )
                        .border(
                            width = if (isAirMouseActive) 2.5.dp else 1.5.dp,
                            color = if (isAirMouseActive) AirDeckColors.Primary else AirDeckColors.Border,
                            shape = CircleShape
                        )
                        .pointerInput(holdMode, isConnected, isAirMouseActive) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downTime = down.uptimeMillis
                                if (!isConnected) {
                                    do {
                                        val ev = awaitPointerEvent()
                                    } while (ev.changes.any { it.pressed })
                                    onOpenConnect()
                                    return@awaitEachGesture
                                }
                                if (holdMode) {
                                    haptic(strong = true)
                                    onSetAirMouseActive(true)
                                    do {
                                        val ev = awaitPointerEvent()
                                    } while (ev.changes.any { it.pressed })
                                    onSetAirMouseActive(false)
                                    val elapsed = android.os.SystemClock.uptimeMillis() - downTime
                                    if (elapsed < 180L) {
                                        onClickLeft()
                                        haptic()
                                    }
                                } else {
                                    do {
                                        val ev = awaitPointerEvent()
                                    } while (ev.changes.any { it.pressed })
                                    haptic(strong = true)
                                    onSetAirMouseActive(!isAirMouseActive)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "Air Mouse Trigger",
                            tint = if (isAirMouseActive) AirDeckColors.Primary else AirDeckColors.TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = when {
                                !isConnected -> "CONNECT"
                                holdMode && isAirMouseActive -> "MOVING…"
                                holdMode -> "HOLD TO POINT"
                                isAirMouseActive -> "TAP TO STOP"
                                else -> "TAP TO START"
                            },
                            color = if (isAirMouseActive) AirDeckColors.Primary else AirDeckColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                // Air Mouse action row: Left / Right / Calibrate
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AirActionButton("Left Click", Modifier.weight(1f)) {
                        haptic(strong = true)
                        onClickLeft()
                    }
                    AirActionButton("Right Click", Modifier.weight(1f)) {
                        haptic(strong = true)
                        onClickRight()
                    }
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AirDeckColors.SurfaceElevated)
                            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(12.dp))
                            .clickable {
                                haptic()
                                onCalibrate()
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Calibrate gyro",
                                tint = if (isCalibrating) AirDeckColors.Warning else AirDeckColors.Primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Zero",
                                color = AirDeckColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Quick Scroll Up / Down row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AirActionButton("Scroll Up ▲", Modifier.weight(1f)) {
                        haptic()
                        onScroll(3)
                    }
                    AirActionButton("Scroll Down ▼", Modifier.weight(1f)) {
                        haptic()
                        onScroll(-3)
                    }
                }
            }
        }

        // TV D-Pad & Android TV Navigation Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AirDeckColors.Surface)
                .border(1.dp, AirDeckColors.Border, RoundedCornerShape(24.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "TV & NAVIGATION",
                color = AirDeckColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.fillMaxWidth()
            )

            // Back / Home / Search row (standard Consumer Control usages — works on Android TV!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvIconTile(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.weight(1f)) {
                    haptic(strong = true)
                    onSendMediaKey(HidKeyCodes.AC_BACK)
                }
                TvIconTile(Icons.Rounded.Home, "Home", Modifier.weight(1f)) {
                    haptic(strong = true)
                    onSendMediaKey(HidKeyCodes.AC_HOME)
                }
                TvIconTile(Icons.Rounded.Search, "Search", Modifier.weight(1f)) {
                    haptic()
                    onSendMediaKey(HidKeyCodes.AC_SEARCH)
                }
            }

            // Centered remote D-Pad ring
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DPadButton(Icons.Rounded.KeyboardArrowUp, "Up") {
                    haptic(); onPressKey(HidKeyCodes.KEY_UP)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DPadButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Left") {
                        haptic(); onPressKey(HidKeyCodes.KEY_LEFT)
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(AirDeckColors.PrimaryContainer)
                            .border(1.5.dp, AirDeckColors.Primary, CircleShape)
                            .clickable {
                                haptic(strong = true)
                                onPressKey(HidKeyCodes.KEY_ENTER)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "OK",
                            color = AirDeckColors.Primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DPadButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Right") {
                        haptic(); onPressKey(HidKeyCodes.KEY_RIGHT)
                    }
                }
                DPadButton(Icons.Rounded.KeyboardArrowDown, "Down") {
                    haptic(); onPressKey(HidKeyCodes.KEY_DOWN)
                }
            }

            // Volume & Playback row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvIconTile(Icons.AutoMirrored.Rounded.VolumeDown, "Vol −", Modifier.weight(1f)) {
                    haptic(); onSendMediaKey(HidKeyCodes.MEDIA_VOLUME_DOWN)
                }
                TvIconTile(Icons.AutoMirrored.Rounded.VolumeOff, "Mute", Modifier.weight(1f)) {
                    haptic(strong = true); onSendMediaKey(HidKeyCodes.MEDIA_MUTE)
                }
                TvIconTile(Icons.Rounded.PlayArrow, "Play", Modifier.weight(1f)) {
                    haptic(strong = true); onSendMediaKey(HidKeyCodes.MEDIA_PLAY_PAUSE)
                }
                TvIconTile(Icons.AutoMirrored.Rounded.VolumeUp, "Vol +", Modifier.weight(1f)) {
                    haptic(); onSendMediaKey(HidKeyCodes.MEDIA_VOLUME_UP)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun AirModePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) AirDeckColors.PrimaryContainer else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) AirDeckColors.Primary else AirDeckColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AirActionButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AirDeckColors.SurfaceElevated)
            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = AirDeckColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TvIconTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AirDeckColors.SurfaceElevated)
            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AirDeckColors.TextPrimary,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = AirDeckColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DPadButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(AirDeckColors.SurfaceElevated)
            .border(1.dp, AirDeckColors.Border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AirDeckColors.TextPrimary,
            modifier = Modifier.size(28.dp)
        )
    }
}
