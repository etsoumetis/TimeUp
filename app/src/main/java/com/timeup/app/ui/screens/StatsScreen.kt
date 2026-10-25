package com.timeup.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.timeup.app.i18n.LocalAppStrings
import com.timeup.app.i18n.formatMinutes
import com.timeup.app.ui.components.Dot
import com.timeup.app.ui.components.EmptyNote
import com.timeup.app.ui.components.PillStyle
import com.timeup.app.ui.components.ProgressLine
import com.timeup.app.ui.components.RoundIconButton
import com.timeup.app.ui.components.SectionHeader
import com.timeup.app.ui.components.Segmented
import com.timeup.app.ui.components.Tile
import com.timeup.app.ui.theme.T
import com.timeup.app.viewmodel.Bar
import com.timeup.app.viewmodel.OutcomeStatus
import com.timeup.app.viewmodel.StatsRange
import com.timeup.app.viewmodel.StatsUi

@Composable
fun StatsScreen(
    stats: StatsUi,
    onSelectRange: (StatsRange) -> Unit,
    onShiftPeriod: (Long) -> Unit
) {
    val s = LocalAppStrings.current
    val c = T.colors

    val diff = stats.total - stats.prevTotal
    val pct = if (stats.prevTotal > 0) ((diff.toFloat() / stats.prevTotal) * 100).toInt() else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Range Segmented Switcher (Week / Month / Year)
        item {
            Text(s.navStats, style = T.type.headline, color = c.ink)
            Spacer(Modifier.height(14.dp))
            Segmented(
                options = listOf(s.week, s.month, s.year),
                selected = stats.range.ordinal,
                onSelect = { onSelectRange(StatsRange.entries[it]) }
            )
        }

        // Period Navigator & Hero Total + Comparison vs Previous Period + Bar Chart
        item {
            Tile(padding = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundIconButton(
                        icon = Icons.Rounded.ChevronLeft,
                        onClick = { onShiftPeriod(-1L) },
                        style = PillStyle.Soft,
                        size = 38.dp
                    )
                    Text(
                        text = stats.title,
                        style = T.type.title,
                        color = c.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    RoundIconButton(
                        icon = Icons.Rounded.ChevronRight,
                        onClick = { if (stats.canGoForward) onShiftPeriod(1L) },
                        style = PillStyle.Soft,
                        size = 38.dp
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(s.total.uppercase(s.locale), style = T.type.overline, color = c.muted)
                Spacer(Modifier.height(4.dp))
                Text(formatMinutes(stats.total, s), style = T.type.display, color = c.ink)
                Spacer(Modifier.height(6.dp))

                val deltaText = when {
                    stats.prevTotal == 0 && stats.total == 0 -> s.noPrevious
                    stats.prevTotal == 0 -> "+${formatMinutes(stats.total, s)} ${s.vsPrevious}"
                    diff > 0 -> "+${formatMinutes(diff, s)} (${if (pct != null) "+$pct%" else ""}) ${s.vsPrevious}"
                    diff < 0 -> "-${formatMinutes(-diff, s)} (${pct ?: 0}%) ${s.vsPrevious}"
                    else -> "0${s.m} ${s.vsPrevious}"
                }
                val deltaColor = when {
                    diff > 0 -> c.success
                    diff < 0 -> c.danger
                    else -> c.muted
                }
                Text(deltaText, style = T.type.label, color = deltaColor)

                Spacer(Modifier.height(24.dp))

                BarChart(bars = stats.bars)
            }
        }

        // Frequency & Goal Success / Failure Card (Daily Goal, Subject Weekly Goals, Events)
        item {
            SectionHeader(text = s.frequencyTitle)
            Tile(padding = 20.dp) {
                FrequencyRow(
                    title = s.dailyGoalSuccessRate,
                    successes = stats.dailyGoalSuccesses,
                    failures = stats.dailyGoalFailures
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = c.line)
                FrequencyRow(
                    title = s.bySubject,
                    successes = stats.subjectWeeksSuccesses,
                    failures = stats.subjectWeeksFailures
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = c.line)
                FrequencyRow(
                    title = s.eventsCompletedRate,
                    successes = stats.eventsSuccesses,
                    failures = stats.eventsFailures,
                    inProgress = stats.eventsInProgress
                )
            }
        }

        // 4 Metric Tiles (Daily Avg, Best Day, Sessions, Streak)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    label = s.dailyAvg,
                    value = formatMinutes(stats.dailyAvg, s),
                    sub = null,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = s.bestDay,
                    value = if (stats.bestDayMinutes > 0) formatMinutes(stats.bestDayMinutes, s) else "–",
                    sub = stats.bestDayLabel,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    label = s.sessions,
                    value = stats.sessions.toString(),
                    sub = null,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = s.streak,
                    value = "${stats.goalStreak}",
                    sub = "${s.goal} (${stats.streak} ${s.streakDays})",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Period-over-Period Trend (Last 6 Weeks / Months / Years)
        item {
            SectionHeader(text = s.comparison)
            Tile(padding = 20.dp) {
                val maxHist = stats.history.maxOfOrNull { it.minutes }?.coerceAtLeast(60) ?: 60
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    stats.history.forEach { p ->
                        val frac = (p.minutes.toFloat() / maxHist).coerceIn(0f, 1f)
                        val pColor = when (p.status) {
                            OutcomeStatus.SUCCESS -> c.success
                            OutcomeStatus.FAILED -> c.danger
                            OutcomeStatus.IN_PROGRESS -> c.activeBlue
                            OutcomeStatus.FUTURE -> c.muted
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = p.label,
                                style = if (p.isCurrent) T.type.bodyStrong else T.type.label,
                                color = if (p.isCurrent) c.ink else c.inkSoft,
                                modifier = Modifier.width(68.dp)
                            )
                            Box(Modifier.weight(1f)) {
                                ProgressLine(
                                    fraction = frac.coerceAtLeast(if (p.minutes > 0) 0.06f else 0.02f),
                                    color = pColor,
                                    track = c.surfaceAlt,
                                    height = 8.dp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = formatMinutes(p.minutes, s),
                                style = if (p.isCurrent) T.type.bodyStrong else T.type.label,
                                color = pColor,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(64.dp)
                            )
                        }
                    }
                }
            }
        }

        // Breakdown by Subject (with comparison vs previous period & success/failure counts)
        item {
            SectionHeader(text = s.bySubject)
        }

        if (stats.shares.isEmpty()) {
            item { EmptyNote(s.noData) }
        } else {
            val maxSub = stats.shares.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
            items(stats.shares, key = { "share_${it.subject.id}" }) { share ->
                val subDiff = share.minutes - share.prevMinutes
                val barColor = when {
                    share.periodFailures == 0 && share.periodSuccesses > 0 -> c.success
                    share.periodFailures > 0 && share.periodSuccesses == 0 -> c.danger
                    else -> c.activeBlue
                }
                Tile(padding = 18.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(barColor, 10.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            share.subject.name,
                            style = T.type.title,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            formatMinutes(share.minutes, s),
                            style = T.type.title,
                            color = c.ink
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val diffStr = when {
                            share.prevMinutes == 0 -> "${s.vsPrevious}: —"
                            subDiff > 0 -> "+${formatMinutes(subDiff, s)} ${s.vsPrevious}"
                            subDiff < 0 -> "-${formatMinutes(-subDiff, s)} ${s.vsPrevious}"
                            else -> "0${s.m} ${s.vsPrevious}"
                        }
                        Text(
                            diffStr,
                            style = T.type.caption,
                            color = when {
                                subDiff > 0 && share.prevMinutes > 0 -> c.success
                                subDiff < 0 -> c.danger
                                else -> c.muted
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "✓ ${share.periodSuccesses} ${s.successesWord}",
                                style = T.type.caption,
                                color = c.success
                            )
                            Text(
                                text = "✗ ${share.periodFailures} ${s.failuresWord}",
                                style = T.type.caption,
                                color = if (share.periodFailures > 0) c.danger else c.muted
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ProgressLine(
                        fraction = (share.minutes.toFloat() / maxSub).coerceIn(0f, 1f).coerceAtLeast(0.06f),
                        color = barColor,
                        track = c.surfaceAlt,
                        height = 6.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun FrequencyRow(
    title: String,
    successes: Int,
    failures: Int,
    inProgress: Int = 0
) {
    val s = LocalAppStrings.current
    val c = T.colors
    val total = successes + failures
    val rate = if (total > 0) (successes.toFloat() / total).coerceIn(0f, 1f) else 0f
    val barColor = when {
        total == 0 -> c.activeBlue
        failures == 0 -> c.success
        successes >= failures -> c.activeBlue
        else -> c.danger
    }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = T.type.bodyStrong, color = c.ink)
            if (total > 0) {
                Text(
                    text = "${(rate * 100).toInt()}%",
                    style = T.type.bodyStrong,
                    color = barColor
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "✓ $successes ${s.successesWord}",
                style = T.type.caption,
                color = c.success
            )
            Text(
                text = "✗ $failures ${s.failuresWord}",
                style = T.type.caption,
                color = if (failures > 0) c.danger else c.muted
            )
            if (inProgress > 0) {
                Text(
                    text = "• $inProgress ${s.inProgressLabel}",
                    style = T.type.caption,
                    color = c.activeBlue
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        ProgressLine(
            fraction = if (total > 0) rate.coerceAtLeast(0.06f) else if (inProgress > 0) 0.15f else 0f,
            color = barColor,
            track = if (failures > 0) c.danger.copy(alpha = 0.15f) else c.surfaceAlt,
            height = 6.dp
        )
    }
}

@Composable
private fun BarChart(bars: List<Bar>) {
    val c = T.colors
    val maxVal = (bars.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(60)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp),
        horizontalArrangement = Arrangement.spacedBy(if (bars.size > 14) 3.dp else 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { bar ->
            val targetFrac = (bar.minutes.toFloat() / maxVal).coerceIn(0f, 1f)
            val animFrac by animateFloatAsState(targetFrac, tween(600), label = "bar")
            val barColor = when (bar.status) {
                OutcomeStatus.SUCCESS -> c.success
                OutcomeStatus.FAILED -> if (bar.minutes > 0) c.danger else c.danger.copy(alpha = 0.35f)
                OutcomeStatus.IN_PROGRESS -> c.activeBlue
                OutcomeStatus.FUTURE -> c.surfaceAlt
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val barHeightFraction = when {
                        bar.minutes > 0 -> animFrac.coerceAtLeast(0.08f)
                        bar.status == OutcomeStatus.FAILED -> 0.06f
                        else -> 0.04f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(barHeightFraction)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(barColor)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = bar.label,
                    style = T.type.caption,
                    color = when (bar.status) {
                        OutcomeStatus.SUCCESS -> c.success
                        OutcomeStatus.FAILED -> c.danger
                        OutcomeStatus.IN_PROGRESS -> c.activeBlue
                        OutcomeStatus.FUTURE -> c.muted
                    },
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    sub: String?,
    modifier: Modifier = Modifier
) {
    val c = T.colors
    Tile(modifier = modifier, padding = 18.dp) {
        Text(label.uppercase(), style = T.type.overline, color = c.muted)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = T.type.headline, color = c.ink, modifier = Modifier.alignByBaseline())
            if (sub != null) {
                Spacer(Modifier.width(6.dp))
                Text(sub, style = T.type.caption, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alignByBaseline())
            }
        }
    }
}
