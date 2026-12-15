package com.petalo.ciclo.wear.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import com.petalo.ciclo.wear.R
import com.petalo.ciclo.wear.data.WatchRepository
import com.petalo.ciclo.wear.data.WatchText
import com.petalo.ciclo.wear.watchRepository
import com.petalo.core.model.Catalog
import com.petalo.core.sync.WearProtocol.ActionType
import com.petalo.core.sync.WearProtocol.WatchAction
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class WatchScreen { HOME, MOOD, PAIN, FLOW }

class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = watchRepository
        setContent {
            PetaloWearTheme { WatchApp(repository) }
        }
    }
}

@Composable
private fun WatchApp(repository: WatchRepository) {
    val snapshot by repository.snapshot.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(WatchScreen.HOME) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val savedText = stringResource(R.string.saved)
    val noPhoneText = stringResource(R.string.no_phone)
    val listState = rememberScalingLazyListState()

    LaunchedEffect(Unit) { repository.pull() }

    fun send(type: ActionType, value: String? = null) {
        scope.launch {
            val ok = repository.send(WatchAction(type, LocalDate.now().toString(), value))
            Toast.makeText(context, if (ok) savedText else noPhoneText, Toast.LENGTH_SHORT).show()
            screen = WatchScreen.HOME
        }
    }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
    ) {
        val prediction = snapshot?.let { repository.predict() }
        AnimatedContent(targetState = screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "reloj") { current ->
            ScalingLazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when {
                    snapshot == null -> item {
                        Text(
                            stringResource(R.string.no_data),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    current == WatchScreen.HOME -> {
                        if (prediction != null) {
                            item { CycleBadge(day = prediction.cycleDay, progress = WatchText.progress(prediction)) }
                            item {
                                Text(
                                    WatchText.headline(context, prediction),
                                    style = MaterialTheme.typography.caption1,
                                    color = MaterialTheme.colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            val open = prediction.inPeriod && snapshot?.periods?.maxByOrNull { it.start }?.end == null
                            item {
                                if (open) PinkChip("✔️ " + stringResource(R.string.ended)) { send(ActionType.END_PERIOD) }
                                else if (!prediction.inPeriod) PinkChip("🌸 " + stringResource(R.string.started)) { send(ActionType.START_PERIOD) }
                            }
                        } else {
                            item { PinkChip("🌸 " + stringResource(R.string.started)) { send(ActionType.START_PERIOD) } }
                        }
                        if (snapshot?.pillReminder == true) item {
                            if (snapshot?.pillToday == true) SoftChip("💊 " + stringResource(R.string.pill_done)) {}
                            else PinkChip("💊 " + stringResource(R.string.pill)) { send(ActionType.PILL_TAKEN) }
                        }
                        item { SoftChip("💖 " + stringResource(R.string.mood)) { screen = WatchScreen.MOOD } }
                        item { SoftChip("🩹 " + stringResource(R.string.pain)) { screen = WatchScreen.PAIN } }
                        item { SoftChip("💧 " + stringResource(R.string.flow)) { screen = WatchScreen.FLOW } }
                    }
                    current == WatchScreen.MOOD -> {
                        item { ListHeader { Text(stringResource(R.string.mood)) } }
                        Catalog.moods.forEach { mood ->
                            item { SoftChip("${mood.emoji} ${mood.label}") { send(ActionType.MOOD, mood.id) } }
                        }
                        item { BackChip { screen = WatchScreen.HOME } }
                    }
                    current == WatchScreen.PAIN -> {
                        item { ListHeader { Text(stringResource(R.string.pain)) } }
                        Catalog.painLevels.forEachIndexed { i, label ->
                            item { SoftChip(label) { send(ActionType.PAIN, i.toString()) } }
                        }
                        item { BackChip { screen = WatchScreen.HOME } }
                    }
                    else -> {
                        item { ListHeader { Text(stringResource(R.string.flow)) } }
                        Catalog.flowLevels.forEachIndexed { i, label ->
                            item { SoftChip(label) { send(ActionType.FLOW, i.toString()) } }
                        }
                        item { BackChip { screen = WatchScreen.HOME } }
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleBadge(day: Int, progress: Float) {
    Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = progress,
            modifier = Modifier.fillMaxSize(),
            indicatorColor = WearPink,
            trackColor = WearTrack,
            strokeWidth = 8.dp,
        )
        Text(
            stringResource(R.string.day, day),
            style = MaterialTheme.typography.title2,
            color = WearBlush,
        )
    }
}

@Composable
private fun PinkChip(label: String, onClick: () -> Unit) {
    Chip(
        onClick = onClick,
        label = { Text(label, maxLines = 2) },
        colors = ChipDefaults.gradientBackgroundChipColors(startBackgroundColor = WearPink, endBackgroundColor = WearBubblegum),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SoftChip(label: String, onClick: () -> Unit) {
    Chip(
        onClick = onClick,
        label = { Text(label, maxLines = 2) },
        colors = ChipDefaults.secondaryChipColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BackChip(onClick: () -> Unit) {
    Chip(
        onClick = onClick,
        label = { Text(stringResource(R.string.back)) },
        colors = ChipDefaults.childChipColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}
