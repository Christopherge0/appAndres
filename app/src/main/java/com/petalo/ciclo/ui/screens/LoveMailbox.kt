package com.petalo.ciclo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.R
import com.petalo.ciclo.domain.LoveMailbox
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.theme.ScriptStyle
import com.petalo.core.content.NoteMoment
import com.petalo.core.util.Dates

/** Buzon de mensajes especiales. Solo se abre dentro de la app, nunca en la pantalla bloqueada. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoveMailboxSheet(box: LoveMailbox, onDismiss: () -> Unit) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val title = if (box.from.isNotBlank()) {
                    stringResource(R.string.love_mailbox_title_from, box.from)
                } else {
                    stringResource(R.string.love_mailbox_title)
                }
                SectionTitle(title, emoji = "💌")
            }
            box.today?.let { text ->
                item { NoteCard(stringResource(R.string.love_mailbox_today), text, box.from, highlight = true) }
            }
            item {
                Text(
                    stringResource(R.string.love_mailbox_earlier),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (box.past.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.love_mailbox_none_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(box.past, key = { it.date.toString() }) { note ->
                    NoteCard(Dates.short(note.date), note.text, box.from, highlight = false)
                }
            }
            item {
                TextButton(onClick = { showAll = !showAll }) {
                    Text(stringResource(if (showAll) R.string.love_mailbox_hide_all else R.string.love_mailbox_all))
                }
            }
            if (showAll) {
                NoteMoment.entries.forEach { moment ->
                    val notes = box.all[moment].orEmpty()
                    if (notes.isNotEmpty()) {
                        item(key = "title_${moment.key}") {
                            Text(
                                stringResource(sectionTitle(moment)),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(notes.size, key = { "${moment.key}_$it" }) { i ->
                            NoteCard(null, notes[i], box.from, highlight = false)
                        }
                    }
                }
            }
            item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 24.dp)) }
        }
    }
}

@Composable
private fun NoteCard(label: String?, text: String, from: String, highlight: Boolean) {
    PetaloCard(
        container = if (highlight) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
    ) {
        label?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(text, style = MaterialTheme.typography.bodyLarge)
        if (highlight && from.isNotBlank()) {
            Text(
                stringResource(R.string.love_from, from),
                style = ScriptStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        }
    }
}

private fun sectionTitle(moment: NoteMoment): Int = when (moment) {
    NoteMoment.PERIOD -> R.string.love_section_period
    NoteMoment.PAIN -> R.string.love_section_pain
    NoteMoment.SYMPTOMS -> R.string.love_section_symptoms
    NoteMoment.LOW -> R.string.love_section_low
    NoteMoment.GOOD -> R.string.love_section_good
    NoteMoment.ANY -> R.string.love_section_any
}
