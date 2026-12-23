package com.airdeck.remote.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdeck.remote.hid.HidKeyCodes
import com.airdeck.remote.model.AppSettings
import com.airdeck.remote.ui.theme.AirDeckColors

@Composable
fun MediaScreen(
    settings: AppSettings,
    onSendMediaKey: (Int) -> Unit,
    onPressKey: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Playback Control Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AirDeckColors.Surface)
                .border(1.dp, AirDeckColors.Border, RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "MEDIA PLAYBACK",
                color = AirDeckColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundMediaButton(
                    icon = Icons.Rounded.SkipPrevious,
                    label = "Previous",
                    sizeDp = 62
                ) {
                    haptic()
                    onSendMediaKey(HidKeyCodes.MEDIA_PREVIOUS)
                }

                // Hero Play / Pause button
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(AirDeckColors.Primary)
                        .clickable {
                            haptic(strong = true)
                            onSendMediaKey(HidKeyCodes.MEDIA_PLAY_PAUSE)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = AirDeckColors.OnPrimary,
                        modifier = Modifier.size(42.dp)
                    )
                }

                RoundMediaButton(
                    icon = Icons.Rounded.SkipNext,
                    label = "Next",
                    sizeDp = 62
                ) {
                    haptic()
                    onSendMediaKey(HidKeyCodes.MEDIA_NEXT)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MediaTile(
                    icon = Icons.AutoMirrored.Rounded.VolumeDown,
                    label = "Vol −",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic()
                    onSendMediaKey(HidKeyCodes.MEDIA_VOLUME_DOWN)
                }
                MediaTile(
                    icon = Icons.AutoMirrored.Rounded.VolumeOff,
                    label = "Mute",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic(strong = true)
                    onSendMediaKey(HidKeyCodes.MEDIA_MUTE)
                }
                MediaTile(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    label = "Vol +",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic()
                    onSendMediaKey(HidKeyCodes.MEDIA_VOLUME_UP)
                }
            }

            MediaTile(
                icon = Icons.Rounded.Stop,
                label = "Stop Playback",
                modifier = Modifier.fillMaxWidth()
            ) {
                haptic()
                onSendMediaKey(HidKeyCodes.MEDIA_STOP)
            }
        }

        // Presentation / Slideshow Remote Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AirDeckColors.Surface)
                .border(1.dp, AirDeckColors.Border, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "PRESENTATION REMOTE",
                color = AirDeckColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SlideButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    label = "Prev Slide",
                    highlighted = false,
                    modifier = Modifier.weight(1f)
                ) {
                    haptic(strong = true)
                    onPressKey(HidKeyCodes.KEY_LEFT)
                }
                SlideButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    label = "Next Slide",
                    highlighted = true,
                    modifier = Modifier.weight(1.25f)
                ) {
                    haptic(strong = true)
                    onPressKey(HidKeyCodes.KEY_RIGHT)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MediaTile(
                    icon = Icons.Rounded.Slideshow,
                    label = "Start (F5)",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic()
                    onPressKey(HidKeyCodes.KEY_F5)
                }
                MediaTile(
                    icon = Icons.Rounded.DarkMode,
                    label = "Blank (B)",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic()
                    onPressKey(HidKeyCodes.KEY_B)
                }
                MediaTile(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    label = "Exit (Esc)",
                    modifier = Modifier.weight(1f)
                ) {
                    haptic()
                    onPressKey(HidKeyCodes.KEY_ESC)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun RoundMediaButton(
    icon: ImageVector,
    label: String,
    sizeDp: Int,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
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

@Composable
private fun MediaTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AirDeckColors.SurfaceElevated)
            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AirDeckColors.TextPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = AirDeckColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SlideButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(if (highlighted) AirDeckColors.PrimaryContainer else AirDeckColors.SurfaceElevated)
            .border(
                1.dp,
                if (highlighted) AirDeckColors.Primary else AirDeckColors.Border,
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) AirDeckColors.Primary else AirDeckColors.TextPrimary,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (highlighted) AirDeckColors.Primary else AirDeckColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
