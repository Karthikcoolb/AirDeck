package com.airdeck.remote.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdeck.remote.model.AppSettings
import com.airdeck.remote.model.TargetOs
import com.airdeck.remote.ui.theme.AirDeckColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    onSelectOs: (TargetOs) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenAbout: () -> Unit = {},
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AirDeckColors.Surface,
        contentColor = AirDeckColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Settings", style = MaterialTheme.typography.titleLarge)

            // Target device selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TARGET DEVICE",
                    color = AirDeckColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TargetOs.entries.forEach { os ->
                        val selected = settings.targetOs == os
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) AirDeckColors.PrimaryContainer else AirDeckColors.SurfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (selected) AirDeckColors.Primary else AirDeckColors.Border,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectOs(os) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (os) {
                                    TargetOs.WINDOWS -> "Windows"
                                    TargetOs.MACOS -> "macOS"
                                    TargetOs.ANDROID_TV -> "TV"
                                },
                                color = if (selected) AirDeckColors.Primary else AirDeckColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Sensitivity sliders
            SliderRow(
                label = "Cursor Sensitivity",
                valueText = "${((settings.pointerSensitivity * 10).roundToInt() / 10f)}x",
                value = settings.pointerSensitivity,
                range = 0.5f..3.5f,
                onChange = { v -> onUpdateSettings { it.copy(pointerSensitivity = v) } }
            )

            SliderRow(
                label = "Air Mouse (Gyro) Speed",
                valueText = "${((settings.airMouseSensitivity * 10).roundToInt() / 10f)}x",
                value = settings.airMouseSensitivity,
                range = 0.5f..3.5f,
                onChange = { v -> onUpdateSettings { it.copy(airMouseSensitivity = v) } }
            )

            SliderRow(
                label = "Scroll Speed",
                valueText = "${((settings.scrollSpeed * 10).roundToInt() / 10f)}x",
                value = settings.scrollSpeed,
                range = 0.5f..3.0f,
                onChange = { v -> onUpdateSettings { it.copy(scrollSpeed = v) } }
            )

            ToggleRow(
                title = "Invert Air Mouse Y",
                subtitle = "Flip up/down tilt direction for gyro air pointer",
                checked = settings.airMouseInvertY,
                onCheckedChange = { c -> onUpdateSettings { it.copy(airMouseInvertY = c) } }
            )
            ToggleRow(
                title = "Natural Scrolling",
                subtitle = "Content moves in the same direction as your fingers",
                checked = settings.naturalScroll,
                onCheckedChange = { c -> onUpdateSettings { it.copy(naturalScroll = c) } }
            )
            ToggleRow(
                title = "Tap to Click",
                subtitle = "Single tap on trackpad performs a left click",
                checked = settings.tapToClick,
                onCheckedChange = { c -> onUpdateSettings { it.copy(tapToClick = c) } }
            )
            ToggleRow(
                title = "Two-Finger Right Click",
                subtitle = "Tap with two fingers to open context menus",
                checked = settings.twoFingerRightClick,
                onCheckedChange = { c -> onUpdateSettings { it.copy(twoFingerRightClick = c) } }
            )
            ToggleRow(
                title = "Haptic Feedback",
                subtitle = "Subtle vibration on clicks, keys, and drags",
                checked = settings.hapticFeedback,
                onCheckedChange = { c -> onUpdateSettings { it.copy(hapticFeedback = c) } }
            )
            ToggleRow(
                title = "Keep Screen Awake",
                subtitle = "Prevent sleep while connected to a PC or TV",
                checked = settings.keepScreenAwake,
                onCheckedChange = { c -> onUpdateSettings { it.copy(keepScreenAwake = c) } }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AirDeckColors.SurfaceElevated)
                    .border(1.dp, AirDeckColors.Border, RoundedCornerShape(14.dp))
                    .clickable { onOpenAbout() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "About AirDeck",
                            color = AirDeckColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Created by KarthikCool • GitHub",
                            color = AirDeckColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "›",
                        color = AirDeckColors.Primary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = AirDeckColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = valueText, color = AirDeckColors.Primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AirDeckColors.Primary,
                activeTrackColor = AirDeckColors.Primary,
                inactiveTrackColor = AirDeckColors.SurfaceHighlight
            )
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = AirDeckColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = AirDeckColors.TextMuted, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AirDeckColors.OnPrimary,
                checkedTrackColor = AirDeckColors.Primary,
                uncheckedThumbColor = AirDeckColors.TextSecondary,
                uncheckedTrackColor = AirDeckColors.SurfaceHighlight
            )
        )
    }
}
