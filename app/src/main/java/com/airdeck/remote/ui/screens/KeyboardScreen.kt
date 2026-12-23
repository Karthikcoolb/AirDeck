package com.airdeck.remote.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdeck.remote.hid.HidKeyCodes
import com.airdeck.remote.hid.TextRelayDiff
import com.airdeck.remote.model.AppSettings
import com.airdeck.remote.model.HidLedState
import com.airdeck.remote.model.ModifierState
import com.airdeck.remote.model.ShortcutPreset
import com.airdeck.remote.model.ShortcutPresets
import com.airdeck.remote.ui.ActiveModifiers
import com.airdeck.remote.ui.theme.AirDeckColors

@Composable
fun KeyboardScreen(
    settings: AppSettings,
    modifiers: ActiveModifiers,
    ledState: HidLedState,
    onCycleModifier: (String) -> Unit,
    onClearModifiers: () -> Unit,
    onPressKey: (Int) -> Unit,
    onPressShortcut: (ShortcutPreset) -> Unit,
    onSendLiveChar: (Char) -> Unit,
    onSendTextBatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var liveMode by remember { mutableStateOf(true) }
    var showFunctionKeys by remember { mutableStateOf(false) }
    var liveField by remember { mutableStateOf(TextFieldValue("")) }
    var syncedText by remember { mutableStateOf("") }
    var batchText by remember { mutableStateOf("") }

    fun haptic() {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Typing card (Live keystrokes OR Paste & Send)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AirDeckColors.Surface)
                .border(1.dp, AirDeckColors.Border, RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AirDeckColors.Background)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeTogglePill("Live Type", selected = liveMode) { liveMode = true }
                    ModeTogglePill("Paste & Send", selected = !liveMode) { liveMode = false }
                }

                // Live host LED indicators from Windows/macOS Output Report
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LedIndicator("CAPS", ledState.capsLock)
                    LedIndicator("NUM", ledState.numLock)
                }
            }

            if (liveMode) {
                OutlinedTextField(
                    value = liveField,
                    onValueChange = { next ->
                        val plan = TextRelayDiff.compute(syncedText, next.text)
                        repeat(plan.backspaces) {
                            onPressKey(HidKeyCodes.KEY_BACKSPACE)
                        }
                        for (ch in plan.insert) {
                            if (ch == '\n') {
                                onPressKey(HidKeyCodes.KEY_ENTER)
                            } else {
                                onSendLiveChar(ch)
                            }
                        }
                        if (next.text.endsWith("\n")) {
                            syncedText = ""
                            liveField = TextFieldValue("")
                        } else {
                            syncedText = next.text
                            liveField = next
                        }
                    },
                    placeholder = {
                        Text(
                            "Type or swipe here — mirrors live to PC…",
                            color = AirDeckColors.TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    trailingIcon = {
                        if (liveField.text.isNotEmpty()) {
                            Text(
                                text = "Clear",
                                color = AirDeckColors.Primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .clickable {
                                        syncedText = ""
                                        liveField = TextFieldValue("")
                                    }
                            )
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            haptic()
                            onPressKey(HidKeyCodes.KEY_ENTER)
                            syncedText = ""
                            liveField = TextFieldValue("")
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AirDeckColors.Primary,
                        unfocusedBorderColor = AirDeckColors.Border,
                        focusedContainerColor = AirDeckColors.SurfaceElevated,
                        unfocusedContainerColor = AirDeckColors.SurfaceElevated,
                        focusedTextColor = AirDeckColors.TextPrimary,
                        unfocusedTextColor = AirDeckColors.TextPrimary,
                        cursorColor = AirDeckColors.Primary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = batchText,
                    onValueChange = { batchText = it },
                    placeholder = {
                        Text(
                            "Paste text, commands, or passwords to type out…",
                            color = AirDeckColors.TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AirDeckColors.Primary,
                        unfocusedBorderColor = AirDeckColors.Border,
                        focusedContainerColor = AirDeckColors.SurfaceElevated,
                        unfocusedContainerColor = AirDeckColors.SurfaceElevated,
                        focusedTextColor = AirDeckColors.TextPrimary,
                        unfocusedTextColor = AirDeckColors.TextPrimary,
                        cursorColor = AirDeckColors.Primary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tip: ASCII characters only over HID",
                        color = AirDeckColors.TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (batchText.isNotEmpty()) {
                                haptic()
                                onSendTextBatch(batchText)
                                batchText = ""
                            }
                        },
                        enabled = batchText.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AirDeckColors.Primary,
                            contentColor = AirDeckColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Latching modifier bar (Tap once = latch next key, tap twice = lock)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MODIFIERS",
                    color = AirDeckColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                if (modifiers.toBitmask() != 0) {
                    Text(
                        text = "Clear all",
                        color = AirDeckColors.Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { onClearModifiers() }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModifierKey(settings.targetOs.ctrlLabel, modifiers.ctrl, Modifier.weight(1f)) {
                    haptic(); onCycleModifier("ctrl")
                }
                ModifierKey(settings.targetOs.altLabel, modifiers.alt, Modifier.weight(1f)) {
                    haptic(); onCycleModifier("alt")
                }
                ModifierKey(settings.targetOs.superLabel, modifiers.gui, Modifier.weight(1f)) {
                    haptic(); onCycleModifier("gui")
                }
                ModifierKey("Shift", modifiers.shift, Modifier.weight(1f)) {
                    haptic(); onCycleModifier("shift")
                }
            }
        }

        // Special keys & editing row
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyCap("Esc", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_ESC) }
                KeyCap("Tab", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_TAB) }
                KeyCap("Del", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_DELETE) }
                IconKeyCap(Icons.AutoMirrored.Rounded.Backspace, "Backspace", Modifier.weight(1f)) {
                    haptic(); onPressKey(HidKeyCodes.KEY_BACKSPACE)
                }
                IconKeyCap(Icons.AutoMirrored.Rounded.KeyboardReturn, "Enter", Modifier.weight(1.2f), accent = true) {
                    haptic(); onPressKey(HidKeyCodes.KEY_ENTER)
                }
            }

            // Navigation cluster + Arrow D-Pad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KeyCap("Home", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_HOME) }
                        KeyCap("PgUp", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_PAGE_UP) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KeyCap("End", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_END) }
                        KeyCap("PgDn", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_PAGE_DOWN) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KeyCap("Space", Modifier.weight(1f)) { haptic(); onPressKey(HidKeyCodes.KEY_SPACE) }
                        KeyCap(if (showFunctionKeys) "Hide F" else "F1–F12", Modifier.weight(1f)) {
                            haptic()
                            showFunctionKeys = !showFunctionKeys
                        }
                    }
                }

                // Compact Arrow D-Pad
                Column(
                    modifier = Modifier.width(156.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconKeyCap(
                        icon = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Up",
                        modifier = Modifier
                            .width(50.dp)
                            .height(44.dp)
                    ) { haptic(); onPressKey(HidKeyCodes.KEY_UP) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconKeyCap(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Left",
                            modifier = Modifier
                                .width(48.dp)
                                .height(44.dp)
                        ) { haptic(); onPressKey(HidKeyCodes.KEY_LEFT) }
                        IconKeyCap(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Down",
                            modifier = Modifier
                                .width(48.dp)
                                .height(44.dp)
                        ) { haptic(); onPressKey(HidKeyCodes.KEY_DOWN) }
                        IconKeyCap(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Right",
                            modifier = Modifier
                                .width(48.dp)
                                .height(44.dp)
                        ) { haptic(); onPressKey(HidKeyCodes.KEY_RIGHT) }
                    }
                }
            }

            // Expandable F1 - F12 row
            AnimatedVisibility(visible = showFunctionKeys) {
                val fKeys = (0..11).map { idx -> "F${idx + 1}" to (HidKeyCodes.KEY_F1 + idx) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fKeys.take(6).forEach { (label, code) ->
                            KeyCap(label, Modifier.weight(1f), heightDp = 38) {
                                haptic(); onPressKey(code)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fKeys.drop(6).forEach { (label, code) ->
                            KeyCap(label, Modifier.weight(1f), heightDp = 38) {
                                haptic(); onPressKey(code)
                            }
                        }
                    }
                }
            }
        }

        // OS-aware shortcuts grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${settings.targetOs.displayName.uppercase()} SHORTCUTS",
                color = AirDeckColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            val presets = remember(settings.targetOs) { ShortcutPresets.forOs(settings.targetOs) }
            presets.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { preset ->
                        ShortcutTile(
                            preset = preset,
                            onClick = {
                                haptic()
                                onPressShortcut(preset)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun ModeTogglePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) AirDeckColors.PrimaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) AirDeckColors.Primary else AirDeckColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LedIndicator(label: String, on: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (on) AirDeckColors.Success else AirDeckColors.Border)
        )
        Text(
            text = label,
            color = if (on) AirDeckColors.Success else AirDeckColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ModifierKey(
    label: String,
    state: ModifierState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val active = state != ModifierState.OFF
    val locked = state == ModifierState.LOCKED
    val bg by animateColorAsState(
        targetValue = when {
            locked -> AirDeckColors.Primary
            active -> AirDeckColors.PrimaryContainer
            else -> AirDeckColors.SurfaceElevated
        },
        label = "modBg"
    )
    val textColor = when {
        locked -> AirDeckColors.OnPrimary
        active -> AirDeckColors.Primary
        else -> AirDeckColors.TextPrimary
    }
    Column(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, if (active) AirDeckColors.Primary else AirDeckColors.Border, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (locked) {
            Text(
                text = "LOCKED",
                color = AirDeckColors.OnPrimary.copy(alpha = 0.8f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun KeyCap(
    label: String,
    modifier: Modifier = Modifier,
    heightDp: Int = 44,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AirDeckColors.SurfaceElevated)
            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = AirDeckColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun IconKeyCap(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (accent) AirDeckColors.PrimaryContainer else AirDeckColors.SurfaceElevated)
            .border(
                1.dp,
                if (accent) AirDeckColors.Primary.copy(alpha = 0.7f) else AirDeckColors.Border,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (accent) AirDeckColors.Primary else AirDeckColors.TextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ShortcutTile(
    preset: ShortcutPreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AirDeckColors.Surface)
            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = preset.label,
            color = AirDeckColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = preset.subtitle,
            color = AirDeckColors.TextMuted,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}
