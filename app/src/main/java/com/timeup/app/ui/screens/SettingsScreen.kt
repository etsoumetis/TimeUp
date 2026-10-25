package com.timeup.app.ui.screens

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.timeup.app.i18n.AppLanguage
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.Strings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.components.CheckCircle
import com.timeup.app.ui.components.Chip
import com.timeup.app.ui.components.Dot
import com.timeup.app.ui.components.Field
import com.timeup.app.ui.components.FieldLabel
import com.timeup.app.ui.components.PillButton
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.SectionHeader
import com.timeup.app.ui.components.Segmented
import com.timeup.app.ui.components.Stepper
import com.timeup.app.ui.components.Tile
import com.timeup.app.ui.components.squishClick
import com.timeup.app.ui.theme.T
import com.timeup.app.ui.theme.ThemeMode
import com.timeup.app.viewmodel.UiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    ui: UiState,
    onSaveProfile: (name: String, email: String) -> Unit,
    onDisconnectGoogle: () -> Unit,
    onAutoSyncCalendar: (Boolean) -> Unit,
    onExportToDrive: (Uri) -> Unit,
    onSyncNowToDrive: (onNeedFilePicker: () -> Unit) -> Unit,
    onImportFromDrive: (Uri) -> Unit,
    onClearSyncMessage: () -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetDefaultEventReminders: (offsetMinutes: Int, repeatIntervalMinutes: Int) -> Unit,
    onUpdateStudyReminders: (
        enabled: Boolean,
        daysMask: Int,
        hour: Int,
        minute: Int,
        timesPerDay: Int,
        customMsg: String
    ) -> Unit,
    onTestStudyNotification: () -> Unit,
    onSyncStudyReminderToCalendar: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onDefaultSubjectTarget: (Int) -> Unit,
    onApplyDefaultToAll: () -> Unit,
    onUpdateTargets: (daily: Int, weekly: Int, monthly: Int) -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors
    val context = LocalContext.current

    var nameInput by remember(ui.profileName) { mutableStateOf(ui.profileName) }
    var emailInput by remember(ui.googleEmail) { mutableStateOf(ui.googleEmail) }
    var customMsgInput by remember(ui.studyRemCustomMsg) { mutableStateOf(ui.studyRemCustomMsg) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val ensureNotifPermission = {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Native Android Google Account picker (Zero-Server, no Firebase / no external backend)
    val googleAccountPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedEmail = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME).orEmpty()
            if (pickedEmail.isNotBlank()) {
                emailInput = pickedEmail
                if (nameInput.isBlank()) {
                    nameInput = pickedEmail.substringBefore("@")
                        .replace('.', ' ')
                        .replace('_', ' ')
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                }
                onSaveProfile(nameInput, emailInput)
            }
        }
    }

    // Google Drive / SAF Create JSON Backup file
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            onExportToDrive(uri)
        }
    }

    // Google Drive / SAF Open JSON Backup file to Restore
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportFromDrive(uri)
        }
    }

    LaunchedEffect(nameInput, emailInput) {
        if (nameInput != ui.profileName || emailInput != ui.googleEmail) {
            onSaveProfile(nameInput, emailInput)
        }
    }

    LaunchedEffect(customMsgInput) {
        if (customMsgInput != ui.studyRemCustomMsg) {
            onUpdateStudyReminders(
                ui.studyRemEnabled,
                ui.studyRemDaysMask,
                ui.studyRemHour,
                ui.studyRemMinute,
                ui.studyRemTimesPerDay,
                customMsgInput
            )
        }
    }

    val isConnected = ui.googleEmail.isNotBlank()
    val lastSyncFormatted = remember(ui.lastSyncMillis, ui.language) {
        if (ui.lastSyncMillis <= 0L) {
            s.neverSynced
        } else {
            val dt = Instant.ofEpochMilli(ui.lastSyncMillis).atZone(ZoneId.systemDefault())
            dt.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", s.locale))
        }
    }

    val reminderOptions = listOf(
        -1 to s.remNone,
        0 to s.remOnTime,
        15 to s.rem15m,
        60 to s.rem1h,
        1440 to s.rem1d,
        2880 to s.rem2d
    )

    val repeatOptions = listOf(
        0 to s.repOnce,
        60 to s.rep1h,
        180 to s.rep3h,
        1440 to s.repDaily
    )

    // Preview of daily study reminder trigger times (spaced every 3h)
    val dailyTimeSlotsPreview = remember(ui.studyRemHour, ui.studyRemMinute, ui.studyRemTimesPerDay) {
        (0 until ui.studyRemTimesPerDay).mapNotNull { slot ->
            val totalMin = ui.studyRemHour * 60 + ui.studyRemMinute + slot * 180
            if (totalMin >= 24 * 60) null
            else "%02d:%02d".format(totalMin / 60, totalMin % 60)
        }.joinToString(" · ")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(s.profileTitle, style = T.type.headline, color = c.ink)
        }

        // 1. User Profile & Google Account Card
        item {
            SectionHeader(text = s.googleAccountTitle)
            Tile(padding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (isConnected) c.accent.copy(alpha = 0.14f) else c.surfaceAlt)
                            .border(
                                1.5.dp,
                                if (isConnected) c.accent else c.line,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = nameInput.trim().firstOrNull()?.uppercaseChar()
                            ?: emailInput.trim().firstOrNull()?.uppercaseChar()
                        if (initial != null) {
                            Text(
                                text = initial.toString(),
                                style = T.type.headline,
                                color = if (isConnected) c.accent else c.ink
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = c.ink,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = nameInput.ifBlank { s.navSettings },
                            style = T.type.title,
                            color = c.ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Dot(
                                color = if (isConnected) c.success else c.muted,
                                size = 8.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isConnected) ui.googleEmail else s.googleAccountSubtitle,
                                style = T.type.caption,
                                color = if (isConnected) c.success else c.muted
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(s.googleAccountSubtitle, style = T.type.caption, color = c.muted)

                Spacer(Modifier.height(14.dp))
                FieldLabel(s.profileNameHint)
                Field(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = s.profileNameHint
                )

                Spacer(Modifier.height(10.dp))
                FieldLabel(s.googleEmailHint)
                Field(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    placeholder = s.googleEmailHint,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        keyboardType = KeyboardType.Email
                    )
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PillButton(
                        text = s.connectGoogleBtn,
                        icon = Icons.Rounded.Person,
                        style = PillStyle.Accent,
                        onClick = {
                            runCatching {
                                @Suppress("DEPRECATION")
                                val intent = AccountManager.newChooseAccountIntent(
                                    null,
                                    null,
                                    arrayOf("com.google"),
                                    null,
                                    null,
                                    null,
                                    null
                                )
                                googleAccountPicker.launch(intent)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                    if (isConnected) {
                        PillButton(
                            text = s.disconnectGoogleBtn,
                            style = PillStyle.Outline,
                            onClick = {
                                emailInput = ""
                                onDisconnectGoogle()
                            },
                            height = 46.dp
                        )
                    }
                }
            }
        }

        // 2. Google Drive & Calendar Serverless Sync Card
        item {
            SectionHeader(text = s.driveSyncTitle)
            Tile(padding = 20.dp) {
                Text(s.driveSyncDesc, style = T.type.caption, color = c.muted)

                Spacer(Modifier.height(14.dp))

                // Last synced indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surfaceAlt)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Dot(
                        color = if (ui.lastSyncMillis > 0L) c.success else c.accent,
                        size = 8.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.lastSyncedLabel, style = T.type.caption, color = c.muted)
                        Text(lastSyncFormatted, style = T.type.bodyStrong, color = c.ink)
                    }
                }

                if (ui.syncMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.success.copy(alpha = 0.12f))
                            .squishClick { onClearSyncMessage() }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = c.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ui.syncMessage,
                            style = T.type.label,
                            color = c.success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (ui.linkedDriveUri.isNotBlank()) {
                    PillButton(
                        text = s.syncNowBtn,
                        icon = Icons.Rounded.Sync,
                        style = PillStyle.Accent,
                        onClick = {
                            onSyncNowToDrive {
                                createBackupLauncher.launch("timeup_backup.json")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp
                    )
                    Spacer(Modifier.height(10.dp))
                }

                PillButton(
                    text = s.saveToDriveBtn,
                    icon = Icons.Rounded.CloudUpload,
                    style = if (ui.linkedDriveUri.isBlank()) PillStyle.Accent else PillStyle.Soft,
                    onClick = { createBackupLauncher.launch("timeup_backup.json") },
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp
                )

                Spacer(Modifier.height(10.dp))

                PillButton(
                    text = s.restoreFromDriveBtn,
                    icon = Icons.Rounded.CloudDownload,
                    style = PillStyle.Outline,
                    onClick = { openBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp
                )

                Spacer(Modifier.height(18.dp))

                // Auto-sync with Google Calendar toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surfaceAlt)
                        .squishClick { onAutoSyncCalendar(!ui.autoSyncCalendar) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.autoSyncCalLabel, style = T.type.bodyStrong, color = c.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(s.autoSyncCalDesc, style = T.type.caption, color = c.muted)
                    }
                    Spacer(Modifier.width(12.dp))
                    CheckCircle(
                        checked = ui.autoSyncCalendar,
                        onToggle = { onAutoSyncCalendar(!ui.autoSyncCalendar) },
                        color = c.success
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Zero-Server Privacy Note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surfaceAlt.copy(alpha = 0.65f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = c.inkSoft,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = s.privacyZeroServerNote,
                        style = T.type.caption,
                        color = c.inkSoft
                    )
                }
            }
        }

        // 3. Notifications & Scheduled Study Reminders Card (Local Push + Sound + Custom Message)
        item {
            SectionHeader(text = s.notifSectionTitle)
            Tile(padding = 20.dp) {
                // Master Push Notifications Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surfaceAlt)
                        .squishClick {
                            val next = !ui.notificationsEnabled
                            if (next) ensureNotifPermission()
                            onSetNotificationsEnabled(next)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.notifMasterLabel, style = T.type.bodyStrong, color = c.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(s.notifMasterDesc, style = T.type.caption, color = c.muted)
                    }
                    Spacer(Modifier.width(12.dp))
                    CheckCircle(
                        checked = ui.notificationsEnabled,
                        onToggle = {
                            val next = !ui.notificationsEnabled
                            if (next) ensureNotifPermission()
                            onSetNotificationsEnabled(next)
                        },
                        color = c.success
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Default Event Reminder Settings
                Text(s.defaultEventRemTitle, style = T.type.title, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text(s.defaultEventRemDesc, style = T.type.caption, color = c.muted)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reminderOptions.forEach { (mins, label) ->
                        Chip(
                            text = label,
                            selected = ui.defaultEventRemOffset == mins,
                            onClick = { onSetDefaultEventReminders(mins, ui.defaultEventRepInterval) }
                        )
                    }
                }

                if (ui.defaultEventRemOffset >= 0) {
                    Spacer(Modifier.height(14.dp))
                    FieldLabel(s.repeatLabel)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeatOptions.forEach { (mins, label) ->
                            Chip(
                                text = label,
                                selected = ui.defaultEventRepInterval == mins,
                                onClick = { onSetDefaultEventReminders(ui.defaultEventRemOffset, mins) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Scheduled Study Reminders (Days of week, time, times/day, custom message)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surfaceAlt)
                        .squishClick {
                            val next = !ui.studyRemEnabled
                            if (next) ensureNotifPermission()
                            onUpdateStudyReminders(
                                next,
                                ui.studyRemDaysMask,
                                ui.studyRemHour,
                                ui.studyRemMinute,
                                ui.studyRemTimesPerDay,
                                customMsgInput
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.studyRemTitle, style = T.type.bodyStrong, color = c.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(s.studyRemDesc, style = T.type.caption, color = c.muted)
                    }
                    Spacer(Modifier.width(12.dp))
                    CheckCircle(
                        checked = ui.studyRemEnabled,
                        onToggle = {
                            val next = !ui.studyRemEnabled
                            if (next) ensureNotifPermission()
                            onUpdateStudyReminders(
                                next,
                                ui.studyRemDaysMask,
                                ui.studyRemHour,
                                ui.studyRemMinute,
                                ui.studyRemTimesPerDay,
                                customMsgInput
                            )
                        },
                        color = c.accent
                    )
                }

                Spacer(Modifier.height(16.dp))

                // 7 Days of the Week Selector Pills (Δ, Τ, Τ, Π, Π, Σ, Κ)
                FieldLabel(s.studyRemDaysLabel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    s.dayLetters.forEachIndexed { idx, letter ->
                        val bit = 1 shl idx
                        val isDaySelected = (ui.studyRemDaysMask and bit) != 0
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .squishClick(pressedScale = 0.9f) {
                                    val nextMask = ui.studyRemDaysMask xor bit
                                    onUpdateStudyReminders(
                                        ui.studyRemEnabled,
                                        nextMask,
                                        ui.studyRemHour,
                                        ui.studyRemMinute,
                                        ui.studyRemTimesPerDay,
                                        customMsgInput
                                    )
                                }
                                .clip(CircleShape)
                                .background(if (isDaySelected) c.accent else c.surfaceAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = T.type.bodyStrong,
                                color = if (isDaySelected) c.onAccent else c.inkSoft
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // First Reminder Time (Hour : Minute)
                FieldLabel(s.studyRemTimeLabel)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stepper(
                        value = "%02d".format(ui.studyRemHour),
                        caption = s.hoursWord,
                        onMinus = {
                            onUpdateStudyReminders(
                                ui.studyRemEnabled,
                                ui.studyRemDaysMask,
                                (ui.studyRemHour + 23) % 24,
                                ui.studyRemMinute,
                                ui.studyRemTimesPerDay,
                                customMsgInput
                            )
                        },
                        onPlus = {
                            onUpdateStudyReminders(
                                ui.studyRemEnabled,
                                ui.studyRemDaysMask,
                                (ui.studyRemHour + 1) % 24,
                                ui.studyRemMinute,
                                ui.studyRemTimesPerDay,
                                customMsgInput
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Stepper(
                        value = "%02d".format(ui.studyRemMinute),
                        caption = s.minutesWord,
                        onMinus = {
                            onUpdateStudyReminders(
                                ui.studyRemEnabled,
                                ui.studyRemDaysMask,
                                ui.studyRemHour,
                                (ui.studyRemMinute + 45) % 60,
                                ui.studyRemTimesPerDay,
                                customMsgInput
                            )
                        },
                        onPlus = {
                            onUpdateStudyReminders(
                                ui.studyRemEnabled,
                                ui.studyRemDaysMask,
                                ui.studyRemHour,
                                (ui.studyRemMinute + 15) % 60,
                                ui.studyRemTimesPerDay,
                                customMsgInput
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Times per day (1..4 times/day, spaced every 3h)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.studyRemTimesPerDayLabel, style = T.type.body, color = c.ink)
                        if (dailyTimeSlotsPreview.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(dailyTimeSlotsPreview, style = T.type.caption, color = c.accent)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Stepper(
                        value = "${ui.studyRemTimesPerDay}×",
                        caption = s.timesPerDaySuffix,
                        onMinus = {
                            onUpdateStudyReminders(
                                ui.studyRemEnabled,
                                ui.studyRemDaysMask,
                                ui.studyRemHour,
                                ui.studyRemMinute,
                                (ui.studyRemTimesPerDay - 1).coerceAtLeast(1),
                                customMsgInput
                            )
                        },
                        onPlus = {
                            onUpdateStudyReminders(
                                ui.studyRemEnabled,
                                ui.studyRemDaysMask,
                                ui.studyRemHour,
                                ui.studyRemMinute,
                                (ui.studyRemTimesPerDay + 1).coerceAtMost(4),
                                customMsgInput
                            )
                        },
                        modifier = Modifier.width(165.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Custom Notification Message Input
                FieldLabel(s.studyRemCustomMsgLabel)
                Field(
                    value = customMsgInput,
                    onValueChange = { customMsgInput = it },
                    placeholder = s.studyRemCustomMsgHint,
                    singleLine = false,
                    minLines = 2
                )

                Spacer(Modifier.height(16.dp))

                // Test Push Notification Now (Local with sound)
                PillButton(
                    text = s.testNotifBtn,
                    icon = Icons.Rounded.NotificationsActive,
                    style = PillStyle.Soft,
                    onClick = {
                        ensureNotifPermission()
                        onTestStudyNotification()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )

                Spacer(Modifier.height(10.dp))

                // Add recurring reminder to Google Calendar (for cross-device push notifications)
                PillButton(
                    text = s.syncStudyRemToCalBtn,
                    icon = Icons.Rounded.CalendarToday,
                    style = PillStyle.Outline,
                    onClick = onSyncStudyReminderToCalendar,
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp
                )
            }
        }

        // 4. Appearance (Light / Dark / System) & Language
        item {
            SectionHeader(text = s.settings)
            Tile(padding = 20.dp) {
                Text(s.themeLabel, style = T.type.title, color = c.ink)
                Spacer(Modifier.height(12.dp))
                Segmented(
                    options = listOf(s.themeLight, s.themeDark, s.themeSystem),
                    selected = ui.themeMode.ordinal,
                    onSelect = { onThemeMode(ThemeMode.entries[it]) }
                )

                Spacer(Modifier.height(22.dp))

                Text(s.language, style = T.type.title, color = c.ink)
                Spacer(Modifier.height(12.dp))
                Segmented(
                    options = AppLanguage.entries.map { it.label },
                    selected = ui.language.ordinal,
                    onSelect = { onLanguage(AppLanguage.entries[it]) }
                )
            }
        }

        // 5. Global Default Goal per Subject (e.g. 2h/week) + Apply to all subjects
        item {
            SectionHeader(text = s.defaultSubjectTarget)
            Tile(padding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.weeklyGoal,
                        style = T.type.body,
                        color = c.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Stepper(
                        value = formatMinutes(ui.defaultSubjectTarget, s),
                        onMinus = { onDefaultSubjectTarget((ui.defaultSubjectTarget - 30).coerceAtLeast(30)) },
                        onPlus = { onDefaultSubjectTarget(ui.defaultSubjectTarget + 30) },
                        modifier = Modifier.width(185.dp)
                    )
                }
                if (ui.subjects.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    PillButton(
                        text = "${s.applyToAllSubjects} (${formatMinutes(ui.defaultSubjectTarget, s)})",
                        icon = Icons.Rounded.Check,
                        style = PillStyle.Soft,
                        onClick = onApplyDefaultToAll,
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    )
                }
            }
        }

        // 6. Overall Study Goals (Daily / Weekly / Monthly)
        item {
            SectionHeader(text = s.studyTargets)
            Tile(padding = 20.dp) {
                SettingGoalRow(
                    label = s.dailyTarget,
                    value = ui.dailyTarget,
                    s = s,
                    onMinus = { onUpdateTargets((ui.dailyTarget - 15).coerceAtLeast(15), ui.weeklyTarget, ui.monthlyTarget) },
                    onPlus = { onUpdateTargets(ui.dailyTarget + 15, ui.weeklyTarget, ui.monthlyTarget) }
                )
                Spacer(Modifier.height(12.dp))
                SettingGoalRow(
                    label = s.weeklyTarget,
                    value = ui.weeklyTarget,
                    s = s,
                    onMinus = { onUpdateTargets(ui.dailyTarget, (ui.weeklyTarget - 60).coerceAtLeast(60), ui.monthlyTarget) },
                    onPlus = { onUpdateTargets(ui.dailyTarget, ui.weeklyTarget + 60, ui.monthlyTarget) }
                )
                Spacer(Modifier.height(12.dp))
                SettingGoalRow(
                    label = s.monthlyTarget,
                    value = ui.monthlyTarget,
                    s = s,
                    onMinus = { onUpdateTargets(ui.dailyTarget, ui.weeklyTarget, (ui.monthlyTarget - 180).coerceAtLeast(180)) },
                    onPlus = { onUpdateTargets(ui.dailyTarget, ui.weeklyTarget, ui.monthlyTarget + 180) }
                )
            }
        }
    }
}

@Composable
private fun SettingGoalRow(
    label: String,
    value: Int,
    s: Strings,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = T.type.body, color = T.colors.ink, modifier = Modifier.weight(1f))
        Stepper(formatMinutes(value, s), onMinus, onPlus, modifier = Modifier.width(185.dp))
    }
}
