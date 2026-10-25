package com.timeup.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.timeup.app.i18n.AppLanguage
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.Strings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.components.PillButton
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.SectionHeader
import com.timeup.app.ui.components.Segmented
import com.timeup.app.ui.components.Stepper
import com.timeup.app.ui.components.Tile
import com.timeup.app.ui.theme.T
import com.timeup.app.ui.theme.ThemeMode
import com.timeup.app.viewmodel.UiState

@Composable
fun SettingsScreen(
    ui: UiState,
    onThemeMode: (ThemeMode) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onDefaultSubjectTarget: (Int) -> Unit,
    onApplyDefaultToAll: () -> Unit,
    onUpdateTargets: (daily: Int, weekly: Int, monthly: Int) -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(s.settings, style = T.type.headline, color = c.ink)
        }

        // 1. Appearance (Light / Dark / System) & Language
        item {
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

        // 2. Global Default Goal per Subject (e.g. 2h/week) + Apply to all subjects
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

        // 3. Overall Study Goals (Daily / Weekly / Monthly)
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
