package com.prince.bas5minute.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.prince.bas5minute.ui.theme.EnergeticOrange
import com.prince.bas5minute.updater.AppUpdateManager
import com.prince.bas5minute.updater.ReleaseInfo
import java.io.File

sealed interface UpdateDialogState {
    data object Available : UpdateDialogState
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val percent: Int
    ) : UpdateDialogState
    data class NeedsInstallPermission(val apkFile: File) : UpdateDialogState
    data class ReadyToInstall(val apkFile: File) : UpdateDialogState
    data class Error(val message: String) : UpdateDialogState
}

@Composable
fun UpdateDialog(
    release: ReleaseInfo,
    currentVersion: String,
    state: UpdateDialogState,
    onUpdateNow: () -> Unit,
    onInstallClick: (File) -> Unit,
    onGrantPermissionClick: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val accent = EnergeticOrange
    val cardBg = if (isDark) Color(0xFF141414) else colors.surface
    val cardBorder = if (isDark) Color(0xFF282828) else colors.outline.copy(alpha = 0.6f)
    val notesBg = if (isDark) Color(0xFF0A0A0A) else colors.surfaceVariant.copy(alpha = 0.5f)
    val trackColor = if (isDark) Color(0xFF262626) else colors.surfaceVariant

    val isDownloading = state is UpdateDialogState.Downloading

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading
        )
    ) {
        Surface(
            color = cardBg,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val headerIcon = when (state) {
                        is UpdateDialogState.ReadyToInstall -> Icons.Rounded.CheckCircle
                        is UpdateDialogState.NeedsInstallPermission -> Icons.Rounded.Security
                        is UpdateDialogState.Error -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.SystemUpdate
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (state) {
                                is UpdateDialogState.Downloading -> "Downloading Update"
                                is UpdateDialogState.ReadyToInstall -> "Ready to Install"
                                is UpdateDialogState.NeedsInstallPermission -> "Permission Needed"
                                is UpdateDialogState.Error -> "Update Failed"
                                UpdateDialogState.Available -> "Update Available"
                            },
                            color = colors.onSurface,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(accent.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = release.tagName.ifBlank { "v${release.versionName}" },
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Current: v${AppUpdateManager.normalizeVersion(currentVersion)}",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // State-specific Body
                when (state) {
                    UpdateDialogState.Available -> {
                        val notes = release.releaseNotes.ifBlank {
                            "Performance improvements, stability fixes, and refinements."
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp, max = 200.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(notesBg)
                                .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "What's new",
                                color = colors.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = notes,
                                color = colors.onSurface.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }

                        if (release.apkSizeBytes > 0L) {
                            Text(
                                text = "Download size: ${AppUpdateManager.formatMb(release.apkSizeBytes)}",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }

                    is UpdateDialogState.Downloading -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (state.percent in 0..100 && state.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { (state.percent / 100f).coerceIn(0f, 1f) },
                                    color = accent,
                                    trackColor = trackColor,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = accent,
                                    trackColor = trackColor,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (state.totalBytes > 0L) {
                                        "${AppUpdateManager.formatMb(state.downloadedBytes)} / ${AppUpdateManager.formatMb(state.totalBytes)}"
                                    } else {
                                        AppUpdateManager.formatMb(state.downloadedBytes)
                                    },
                                    color = colors.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = if (state.percent >= 0) "${state.percent}%" else "...",
                                    color = accent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }

                            Text(
                                text = "Keep this dialog open while the APK downloads.",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }

                    is UpdateDialogState.NeedsInstallPermission -> {
                        Text(
                            text = "The update is downloaded. Allow \"Install unknown apps\" for Bas 5 Minute in Android Settings to complete installation.",
                            color = colors.onSurface.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }

                    is UpdateDialogState.ReadyToInstall -> {
                        Text(
                            text = "Download complete (${AppUpdateManager.formatMb(state.apkFile.length())}). Tap below to install ${release.tagName}.",
                            color = colors.onSurface.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }

                    is UpdateDialogState.Error -> {
                        Text(
                            text = state.message,
                            color = colors.onSurface.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Actions
                when (state) {
                    UpdateDialogState.Available -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(0.8f)
                            ) {
                                Text(
                                    text = "Later",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Button(
                                onClick = onUpdateNow,
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Update Now",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is UpdateDialogState.Downloading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onDismiss) {
                                Text(
                                    text = "Cancel",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    is UpdateDialogState.NeedsInstallPermission -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(0.8f)
                            ) {
                                Text(
                                    text = "Later",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Button(
                                onClick = { onGrantPermissionClick(state.apkFile) },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Allow & Install",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is UpdateDialogState.ReadyToInstall -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(0.8f)
                            ) {
                                Text(
                                    text = "Later",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Button(
                                onClick = { onInstallClick(state.apkFile) },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Install Now",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is UpdateDialogState.Error -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(0.8f)
                            ) {
                                Text(
                                    text = "Close",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Button(
                                onClick = onUpdateNow,
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(46.dp)
                            ) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "Retry",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
