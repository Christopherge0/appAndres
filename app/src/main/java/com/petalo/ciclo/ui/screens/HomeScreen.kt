package com.petalo.ciclo.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.CycleRing
import com.petalo.ciclo.ui.components.Disclaimer
import com.petalo.ciclo.ui.components.GradientButton
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.RingCenterText
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.components.SoftButton
import com.petalo.ciclo.ui.components.popIn
import com.petalo.ciclo.ui.components.HeartBurst
import com.petalo.ciclo.ui.components.MascotReservedSpace
import com.petalo.ciclo.ui.components.UluletteMascot
import com.petalo.core.content.Mascot
import com.petalo.ciclo.ui.theme.HotPink
import com.petalo.ciclo.ui.theme.Bubblegum
import com.petalo.ciclo.ui.theme.Lilac
import com.petalo.ciclo.ui.theme.CottonCandy
import com.petalo.ciclo.ui.theme.Peach
import com.petalo.ciclo.ui.components.rememberShimmerBrush
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.theme.ScriptStyle
import com.petalo.ciclo.ui.viewmodel.HomeState
import com.petalo.ciclo.ui.viewmodel.HomeViewModel
import com.petalo.ciclo.ui.viewmodel.PetaloViewModelFactory
import com.petalo.core.calendar.DayKind
import com.petalo.core.content.TipFactory
import com.petalo.core.util.Dates
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun HomeScreen(
    factory: PetaloViewModelFactory,
    onOpenLog: (LocalDate) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenHealth: () -> Unit = {},
) {
    val viewModel: HomeViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshDay() }
    var pickStart by rememberSaveable { mutableStateOf(false) }

    val s = state ?: return
    var burst by rememberSaveable { mutableStateOf(0) }
    val scroll = rememberScrollState()
    val showMascot = s.data.settings.showMascot
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Greeting(s)
        var mailboxOpen by rememberSaveable { mutableStateOf(false) }
        s.loveNote?.let { LoveNoteCard(it, onOpenMailbox = { mailboxOpen = true }) }
        if (mailboxOpen) {
            val box = remember(s.data, s.today) { viewModel.mailbox(s.data, s.today) }
            box?.let { LoveMailboxSheet(it, onDismiss = { mailboxOpen = false }) }
        }
        if (s.toReview > 0) ReviewChip(s.toReview, onOpenHealth)
        if (s.prediction == null) {
            EmptyHome(onAdd = { pickStart = true })
        } else {
            RingSection(s)
            NextPeriodCard(s)
            QuickActions(
                s,
                onStart = { viewModel.startPeriod(); burst++ },
                onEnd = { viewModel.endPeriod(); burst++ },
                onOtherDay = { pickStart = true },
                onLog = { onOpenLog(s.today) },
            )
            TipCards(s)
            SoftButton(stringResource(R.string.tab_calendar), onClick = onOpenCalendar)
        }
        Disclaimer()
        Spacer(Modifier.height(if (showMascot) MascotReservedSpace else 8.dp))
    }
    if (showMascot) {
        val mood = remember(s.data, s.today, s.prediction) {
            Mascot.moodFor(s.data.logs[s.today.toString()], s.prediction?.inPeriod == true, LocalTime.now().hour)
        }
        UluletteMascot(
            mood = mood,
            scrolling = scroll.isScrollInProgress,
            onTapWhenCurious = { onOpenLog(s.today) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 8.dp),
        )
    }
    HeartBurst(
        trigger = burst,
        colors = listOf(HotPink, Bubblegum, Lilac, CottonCandy, Peach),
        modifier = Modifier.fillMaxSize(),
    )
    }

    if (pickStart) {
        PastDatePicker(
            onPicked = { date -> viewModel.startPeriod(date); pickStart = false },
            onDismiss = { pickStart = false },
        )
    }
}

@Composable
private fun Greeting(s: HomeState) {
    val name = s.data.settings.name
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (name.isBlank()) stringResource(R.string.greeting_anon) else stringResource(R.string.greeting, name),
            style = ScriptStyle.copy(
                fontSize = MaterialTheme.typography.headlineLarge.fontSize,
                brush = rememberShimmerBrush(MaterialTheme.colorScheme.primary, Color.White),
            ),
            modifier = Modifier.popIn(),
        )
        Text(
            Dates.long(s.today),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RingSection(s: HomeState) {
    val p = s.prediction ?: return
    val colors = Petalo.cycle
    val neutral = MaterialTheme.colorScheme.primaryContainer
    val dayColors = s.ringKinds.map { if (it == DayKind.NONE) neutral else colors.of(it) }
    val phase = TipFactory.phaseName(s.tip?.phase ?: p.phase)
    val headline = when {
        p.inPeriod -> stringResource(R.string.period_day, p.cycleDay)
        p.daysLate > 0 -> stringResource(R.string.late_days, p.daysLate)
        p.daysUntilNext == 0 -> stringResource(R.string.next_today)
        p.daysUntilNext == 1 -> stringResource(R.string.next_tomorrow)
        else -> stringResource(R.string.next_in_days, p.daysUntilNext)
    }
    CycleRing(
        dayColors = dayColors,
        todayIndex = p.cycleDay - 1,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        markerColor = MaterialTheme.colorScheme.primary,
        description = stringResource(R.string.ring_description, p.cycleDay, p.avgCycle, phase) + ". " + headline,
    ) {
        RingCenterText(
            top = "${s.tip?.emoji ?: "🌸"} ${stringResource(R.string.cycle_day, p.cycleDay).substringBefore(' ')}",
            big = p.cycleDay.toString(),
            bottom = phase,
        )
    }
    Text(
        headline,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun NextPeriodCard(s: HomeState) {
    val p = s.prediction ?: return
    PetaloCard {
        // Misma fecha que el calendario: el día estimado y, aparte, cuánto puede moverse.
        Text(
            stringResource(R.string.next_around, Dates.dayMonth(p.nextStart)),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        if (p.nextRangeStart != p.nextRangeEnd) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.next_window, Dates.range(p.nextRangeStart, p.nextRangeEnd)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (p.stats.usingDefaults) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.estimate_defaults),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuickActions(
    s: HomeState,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onOtherDay: () -> Unit,
    onLog: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (s.openPeriod) {
            GradientButton(stringResource(R.string.btn_period_ended), onEnd, Modifier.fillMaxWidth(), Icons.Filled.Check)
        } else if (s.prediction?.inPeriod != true) {
            GradientButton(stringResource(R.string.btn_period_started), onStart, Modifier.fillMaxWidth(), Icons.Filled.Add)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftButton(stringResource(R.string.btn_log_today), onLog, Modifier.weight(1f), Icons.Filled.Edit)
            SoftButton(stringResource(R.string.btn_other_day), onOtherDay, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TipCards(s: HomeState) {
    val tip = s.tip ?: return
    AnimatedVisibility(visible = true, enter = fadeIn() + expandVertically()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PetaloCard(container = MaterialTheme.colorScheme.primaryContainer) {
                SectionTitle(stringResource(R.string.for_her), emoji = tip.emoji)
                Text(tip.summary, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                tip.selfCare.forEach { Text("💗  $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp)) }
            }
            if (s.data.settings.partnerMode) {
                PetaloCard(container = MaterialTheme.colorScheme.secondaryContainer) {
                    SectionTitle(stringResource(R.string.for_partner), emoji = "🎀")
                    tip.partner.forEach { Text("✨  $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp)) }
                }
            }
        }
    }
}

@Composable
private fun EmptyHome(onAdd: () -> Unit) {
    PetaloCard {
        Text("🌸", style = MaterialTheme.typography.displaySmall, modifier = Modifier.align(Alignment.CenterHorizontally))
        SectionTitle(stringResource(R.string.empty_title))
        Text(stringResource(R.string.empty_text), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(14.dp))
        GradientButton(stringResource(R.string.empty_button), onAdd, Modifier.fillMaxWidth(), Icons.Filled.Add)
    }
}

/** Selector de fecha que no deja elegir días futuros. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastDatePicker(onPicked: (LocalDate) -> Unit, onDismiss: () -> Unit, initial: LocalDate = LocalDate.now()) {
    val todayMillis = remember { LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onPicked(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                } ?: onDismiss()
            }) { Text(stringResource(R.string.accept)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state = state) }
}


/** Mensaje especial de su pareja. Solo se ve con la app abierta. */
@Composable
private fun LoveNoteCard(note: com.petalo.ciclo.domain.LoveNote, onOpenMailbox: () -> Unit) {
    PetaloCard(container = MaterialTheme.colorScheme.secondaryContainer) {
        SectionTitle(stringResource(R.string.love_title), emoji = "💌")
        Text(note.text, style = MaterialTheme.typography.bodyLarge)
        if (note.from.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.love_from, note.from),
                style = ScriptStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        }
        TextButton(onClick = onOpenMailbox, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.love_mailbox_open))
        }
    }
}

/** Aviso discreto cuando Mi salud tiene algo para revisar. */
@Composable
private fun ReviewChip(count: Int, onClick: () -> Unit) {
    com.petalo.ciclo.ui.components.EmojiChip(
        label = androidx.compose.ui.res.pluralStringResource(R.plurals.home_review, count, count),
        emoji = "💗",
        selected = false,
        single = true,
        onClick = onClick,
    )
}
