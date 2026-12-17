package com.petalo.ciclo.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.LocalMascotInset
import com.petalo.ciclo.ui.components.ChipFlow
import com.petalo.ciclo.ui.components.LegendDot
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.components.popIn
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.viewmodel.CalendarState
import com.petalo.ciclo.ui.viewmodel.CalendarViewModel
import com.petalo.ciclo.ui.viewmodel.PetaloViewModelFactory
import com.petalo.core.calendar.CalendarDay
import com.petalo.core.calendar.DayKind
import com.petalo.core.util.Dates
import java.time.LocalDate

private val WEEKDAYS = listOf("L", "M", "M", "J", "V", "S", "D")

@Composable
fun CalendarScreen(factory: PetaloViewModelFactory, onOpenDay: (LocalDate) -> Unit) {
    val viewModel: CalendarViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = state ?: return

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = LocalMascotInset.current)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PetaloCard {
            MonthHeader(s, viewModel::previous, viewModel::next, viewModel::goToday)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                WEEKDAYS.forEach {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            AnimatedContent(
                targetState = s,
                contentKey = { it.month },
                transitionSpec = {
                    val dir = targetState.direction
                    if (dir == 0) fadeIn() togetherWith fadeOut()
                    else (slideInHorizontally(tween(280)) { it * dir } + fadeIn()) togetherWith
                        (slideOutHorizontally(tween(280)) { -it * dir } + fadeOut())
                },
                label = "mes",
            ) { current ->
                MonthGrid(current.days, onOpenDay)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.calendar_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Legend(s.showFertility)
        if (s.upcoming.isNotEmpty()) {
            PetaloCard {
                SectionTitle(stringResource(R.string.upcoming_title), emoji = "🗓️")
                s.upcoming.forEach {
                    Text(
                        "🌸  ${Dates.span(it.periodStart, it.periodEnd)}",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(s: CalendarState, onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous))
        }
        Text(
            Dates.month(s.month.atDay(1)),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next))
        }
    }
    TextButton(onClick = onToday, modifier = Modifier.fillMaxWidth()) { Text("Hoy") }
}

@Composable
private fun MonthGrid(days: List<CalendarDay>, onOpenDay: (LocalDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        days.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEachIndexed { i, day -> DayCell(day, Modifier.weight(1f).popIn(order = i), onOpenDay) }
            }
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay, modifier: Modifier, onOpenDay: (LocalDate) -> Unit) {
    val colors = Petalo.cycle
    val bg = colors.of(day.kind)
    val strong = day.kind == DayKind.PERIOD || day.kind == DayKind.OVULATION
    val textColor = when {
        !day.inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        strong -> colors.onPeriod
        else -> MaterialTheme.colorScheme.onSurface
    }
    val label = buildString {
        append(Dates.long(day.date))
        kindLabel(day.kind)?.let { append(". ").append(it) }
        if (day.hasLog) append(". Con registro")
    }
    val future = day.date.isAfter(LocalDate.now())
    Box(
        modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(if (day.inMonth) bg else bg.copy(alpha = bg.alpha * 0.4f), CircleShape)
            .then(
                if (day.isToday) Modifier.border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), CircleShape)
                else Modifier,
            )
            .then(if (!future) Modifier.clickable { onOpenDay(day.date) } else Modifier)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            day.date.dayOfMonth.toString(),
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (day.isToday) FontWeight.ExtraBold else FontWeight.Normal,
        )
        if (day.hasLog) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(5.dp)
                    .background(if (strong) Color.White else MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}

@Composable
private fun kindLabel(kind: DayKind): String? = when (kind) {
    DayKind.PERIOD -> stringResource(R.string.legend_period)
    DayKind.PERIOD_PREDICTED -> stringResource(R.string.legend_predicted)
    DayKind.FERTILE -> stringResource(R.string.legend_fertile)
    DayKind.OVULATION -> stringResource(R.string.legend_ovulation)
    DayKind.PMS -> stringResource(R.string.legend_pms)
    DayKind.NONE -> null
}

@Composable
private fun Legend(showFertility: Boolean) {
    val c = Petalo.cycle
    PetaloCard {
        ChipFlow {
            LegendDot(c.period, stringResource(R.string.legend_period))
            LegendDot(c.periodPredicted, stringResource(R.string.legend_predicted))
            if (showFertility) {
                LegendDot(c.fertile, stringResource(R.string.legend_fertile))
                LegendDot(c.ovulation, stringResource(R.string.legend_ovulation))
            }
            LegendDot(c.pms, stringResource(R.string.legend_pms))
        }
    }
}
