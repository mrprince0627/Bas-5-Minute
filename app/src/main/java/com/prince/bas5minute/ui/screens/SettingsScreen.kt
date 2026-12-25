package com.prince.bas5minute.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.prince.bas5minute.BuildConfig
import com.prince.bas5minute.helpers.BackupCryptoHelper
import com.prince.bas5minute.helpers.BackupReadResult
import com.prince.bas5minute.helpers.DndHelper
import com.prince.bas5minute.ui.theme.AccentPresets

const val DEVELOPER_NAME = "BOT"
const val APP_VERSION = BuildConfig.VERSION_NAME

@Composable
fun SettingsScreen(
    isDarkMode: Boolean,
    selectedAccentIndex: Int,
    useMaterialYou: Boolean,
    isHinglish: Boolean,
    enableBreathingIntro: Boolean,
    autoDndEnabled: Boolean = false,
    isFastTestMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectAccentIndex: (Int) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onToggleBreathingIntro: (Boolean) -> Unit,
    onToggleAutoDnd: (Boolean) -> Unit = {},
    onToggleFastTestMode: (Boolean) -> Unit,
    onExportBackupJson: () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onReplayAppTour: () -> Unit,
    isCheckingForUpdate: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val softSurface = colors.surfaceVariant.copy(alpha = 0.35f)
    val hairline = colors.outline.copy(alpha = 0.45f)
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = useMaterialYou && supportsDynamicColor

    var showExportDialog by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var pendingExportPassword by remember { mutableStateOf("") }

    var pendingEncryptedImportContent by remember { mutableStateOf<String?>(null) }
    var importPassword by remember { mutableStateOf("") }

    var showDndPermissionDialog by remember { mutableStateOf(false) }
    var waitingForDndPermission by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, autoDndEnabled, waitingForDndPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = DndHelper.hasDndAccess(context)
                if (waitingForDndPermission) {
                    waitingForDndPermission = false
                    if (granted) {
                        onToggleAutoDnd(true)
                        Toast.makeText(
                            context,
                            if (isHinglish) "Auto DND chalu ho gaya" else "Auto Do Not Disturb enabled",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else if (autoDndEnabled && !granted) {
                    onToggleAutoDnd(false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val rawData = onExportBackupJson()
            val payload = BackupCryptoHelper.wrapBackup(rawData, pendingExportPassword)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(payload.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            val msg = if (pendingExportPassword.isNotBlank()) {
                "Encrypted backup saved"
            } else {
                "Backup saved"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Could not save backup", Toast.LENGTH_SHORT).show()
        }
        pendingExportPassword = ""
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val fileContent = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()

        if (fileContent.isNullOrBlank()) {
            Toast.makeText(context, "Could not read backup file", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }

        when (val result = BackupCryptoHelper.unwrapBackup(fileContent)) {
            is BackupReadResult.PlainData -> {
                runCatching {
                    onRestoreBackupJson(result.dataJson)
                    Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Invalid backup data", Toast.LENGTH_SHORT).show()
                }
            }
            is BackupReadResult.NeedsPassword -> {
                importPassword = ""
                pendingEncryptedImportContent = fileContent
            }
            is BackupReadResult.Error -> {
                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Minimal Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onSurfaceVariant
                )
            }

            Text(
                text = "Settings",
                color = colors.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.size(48.dp))
        }

        // Preferences Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Preferences",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        title = "Dark mode",
                        subtitle = if (isDarkMode) {
                            "AMOLED pitch black (#000000)"
                        } else {
                            "Clean light mode (#F8F9FA)"
                        },
                        checked = isDarkMode,
                        onCheckedChange = onToggleDarkMode
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    SettingsToggleRow(
                        title = "Hinglish",
                        subtitle = if (isHinglish) "Hinglish text enabled" else "English text enabled",
                        checked = isHinglish,
                        onCheckedChange = onToggleLanguage
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    SettingsToggleRow(
                        title = "5-second calming breath",
                        subtitle = "Brief pause before the timer starts",
                        checked = enableBreathingIntro,
                        onCheckedChange = onToggleBreathingIntro
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    SettingsToggleRow(
                        title = if (isHinglish) "Auto DND Mode" else "Auto Do Not Disturb",
                        subtitle = if (isHinglish) {
                            "Task ke dauran notifications band (sirf calls aayengi)"
                        } else {
                            "Silence notifications during tasks (calls allowed)"
                        },
                        checked = autoDndEnabled && DndHelper.hasDndAccess(context),
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled) {
                                if (DndHelper.hasDndAccess(context)) {
                                    onToggleAutoDnd(true)
                                } else {
                                    showDndPermissionDialog = true
                                }
                            } else {
                                onToggleAutoDnd(false)
                            }
                        }
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    SettingsToggleRow(
                        title = "10-second test",
                        subtitle = "Use a 10s timer instead of 5 mins",
                        checked = isFastTestMode,
                        onCheckedChange = onToggleFastTestMode
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onReplayAppTour)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Replay App Tour",
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Show the quick 4-step guide on Home",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // App Color Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "App color",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        title = "Material You",
                        subtitle = if (supportsDynamicColor) {
                            "Match phone wallpaper"
                        } else {
                            "Requires Android 12+"
                        },
                        checked = dynamicActive,
                        enabled = supportsDynamicColor,
                        onCheckedChange = onToggleMaterialYou
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                            .alpha(if (dynamicActive) 0.35f else 1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val activePreset = AccentPresets[selectedAccentIndex.coerceIn(0, AccentPresets.lastIndex)]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Accent color",
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (dynamicActive) "Wallpaper" else activePreset.name,
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccentPresets.forEachIndexed { index, preset ->
                                val isSelected = !dynamicActive && index == selectedAccentIndex
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 2.dp,
                                                    color = colors.onSurface,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(if (isSelected) 4.dp else 2.dp)
                                        .clip(CircleShape)
                                        .background(preset.color)
                                        .clickable(enabled = !dynamicActive) {
                                            onSelectAccentIndex(index)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = preset.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Offline Encrypted Backup & Restore Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Backup",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                exportPassword = ""
                                showExportDialog = true
                            }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Export backup (.b5m)",
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Optional AES-256 password encryption",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = hairline,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                            }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Restore backup",
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Import a .b5m or .json backup file",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Updates Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Updates",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Surface(
                color = softSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isCheckingForUpdate, onClick = onCheckForUpdates)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Check for Updates",
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (isCheckingForUpdate) {
                                    "Checking GitHub Releases..."
                                } else {
                                    "Current version v$APP_VERSION"
                                },
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (isCheckingForUpdate) {
                        CircularProgressIndicator(
                            color = colors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // About Section (Clean flat layout)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "About",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bas 5 Minute",
                        color = colors.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v$APP_VERSION",
                        color = colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = if (isHinglish) {
                        "Kisi bhi mushkil kaam ko sirf 5 minute do. Shuruat hi sabse bada hurdle hota hai — uske baad aage badhna aasan ho jaata hai."
                    } else {
                        "Commit to just 5 minutes on a task you keep postponing. Starting is the main hurdle; continuing usually feels much easier."
                    },
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                HorizontalDivider(thickness = 1.dp, color = hairline)

                AboutInfoRow(label = "App", value = "Bas 5 Minute")
                AboutInfoRow(label = "Version", value = APP_VERSION)
                AboutInfoRow(label = "Developer", value = DEVELOPER_NAME)
            }
        }
    }

    // Do Not Disturb Access Permission Explanation Dialog
    if (showDndPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showDndPermissionDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = if (isHinglish) "DND Access Chahiye" else "Allow Do Not Disturb Access",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = if (isHinglish) {
                        "Focus task ke dauran app notifications band rakhne aur sirf phone calls allow karne ke liye Do Not Disturb access grant karein."
                    } else {
                        "To silence app notifications during focus tasks while still letting phone calls through, grant Do Not Disturb access to Bas 5 Minute."
                    },
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDndPermissionDialog = false
                        waitingForDndPermission = true
                        runCatching {
                            context.startActivity(DndHelper.buildDndAccessSettingsIntent())
                        }.onFailure {
                            waitingForDndPermission = false
                            Toast.makeText(
                                context,
                                if (isHinglish) "Settings nahi khul saki" else "Could not open DND settings",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        text = if (isHinglish) "Settings Kholein" else "Open Settings",
                        color = colors.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDndPermissionDialog = false }) {
                    Text(
                        text = if (isHinglish) "Abhi Nahi" else "Not Now",
                        color = colors.onSurfaceVariant
                    )
                }
            }
        )
    }

    // Export Backup Password Dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = "Export backup",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Add a password/PIN to encrypt with AES-256, or leave blank for plain JSON.",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant
                    )
                    TextField(
                        value = exportPassword,
                        onValueChange = { exportPassword = it },
                        placeholder = { Text("Optional password or PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingExportPassword = exportPassword.trim()
                        showExportDialog = false
                        exportLauncher.launch("bas5minute_backup.b5m")
                    }
                ) {
                    Text(
                        text = "Save",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(text = "Cancel", color = colors.onSurfaceVariant)
                }
            }
        )
    }

    // Encrypted Restore Password Dialog
    if (pendingEncryptedImportContent != null) {
        val rawEncrypted = pendingEncryptedImportContent!!
        AlertDialog(
            onDismissRequest = { pendingEncryptedImportContent = null },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurfaceVariant,
            title = {
                Text(
                    text = "Decrypt backup",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the password or PIN used to encrypt this file.",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant
                    )
                    TextField(
                        value = importPassword,
                        onValueChange = { importPassword = it },
                        placeholder = { Text("Password or PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (val result = BackupCryptoHelper.unwrapBackup(rawEncrypted, importPassword)) {
                            is BackupReadResult.PlainData -> {
                                runCatching {
                                    onRestoreBackupJson(result.dataJson)
                                    Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show()
                                    pendingEncryptedImportContent = null
                                }.onFailure {
                                    Toast.makeText(context, "Invalid backup data", Toast.LENGTH_SHORT).show()
                                }
                            }
                            is BackupReadResult.Error -> {
                                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            }
                            is BackupReadResult.NeedsPassword -> {
                                Toast.makeText(context, "Please enter a password", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text(
                        text = "Restore",
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingEncryptedImportContent = null }) {
                    Text(text = "Cancel", color = colors.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.onSurfaceVariant,
                fontSize = 12.sp
            )
        }

        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceVariant,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colors.onSurfaceVariant,
            fontSize = 14.sp
        )
        Text(
            text = value,
            color = colors.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
