package com.airdeck.remote.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdeck.remote.ui.theme.AirDeckColors

private const val CREATOR_NAME = "KarthikCool"
private const val GITHUB_HANDLE = "@Karthikcoolb"
private const val GITHUB_PROFILE_URL = "https://github.com/Karthikcoolb"
private const val GITHUB_REPO_URL = "https://github.com/Karthikcoolb/AirDeck"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.1.0"
        } catch (_: Exception) {
            "1.1.0"
        }
    }

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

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
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // App badge + name
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(AirDeckColors.PrimaryContainer)
                    .border(1.5.dp, AirDeckColors.Primary, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ScreenRotation,
                    contentDescription = "AirDeck",
                    tint = AirDeckColors.Primary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "AirDeck",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Version $versionName",
                    color = AirDeckColors.Primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Zero-software Bluetooth HID keyboard, trackpad & gyro air mouse for Windows, macOS, and Android TV.",
                    color = AirDeckColors.TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Creator card
            AboutLinkCard(
                icon = Icons.Rounded.Person,
                title = "Created by $CREATOR_NAME",
                subtitle = GITHUB_HANDLE,
                trailingIcon = Icons.Rounded.OpenInNew,
                onClick = { openUrl(GITHUB_PROFILE_URL) }
            )

            // GitHub repository card
            AboutLinkCard(
                icon = Icons.Rounded.Code,
                title = "GitHub Repository",
                subtitle = "github.com/Karthikcoolb/AirDeck",
                trailingIcon = Icons.Rounded.OpenInNew,
                onClick = { openUrl(GITHUB_REPO_URL) }
            )

            // Compact feature highlights
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AirDeckColors.SurfaceElevated)
                    .border(1.dp, AirDeckColors.Border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AboutHighlightRow(
                    icon = Icons.Rounded.Bluetooth,
                    text = "Native Bluetooth HID — no PC or TV software required"
                )
                AboutHighlightRow(
                    icon = Icons.Rounded.ScreenRotation,
                    text = "Gravity-projected gyroscope Air Mouse with calibration"
                )
                AboutHighlightRow(
                    icon = Icons.Rounded.Tv,
                    text = "Built-in profiles for Windows, macOS & Android TV"
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Made with Kotlin & Jetpack Compose • Android 9+",
                color = AirDeckColors.TextMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun AboutLinkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AirDeckColors.SurfaceElevated)
            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(AirDeckColors.PrimaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AirDeckColors.Primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = AirDeckColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = AirDeckColors.TextSecondary,
                fontSize = 12.sp
            )
        }
        Icon(
            imageVector = trailingIcon,
            contentDescription = "Open link",
            tint = AirDeckColors.TextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AboutHighlightRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AirDeckColors.Primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            color = AirDeckColors.TextSecondary,
            fontSize = 12.sp
        )
    }
}
