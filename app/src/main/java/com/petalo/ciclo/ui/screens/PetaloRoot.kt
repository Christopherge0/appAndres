package com.petalo.ciclo.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.PetaloApp
import com.petalo.ciclo.ui.components.LocalMascotInset
import com.petalo.ciclo.ui.components.MascotReservedSpace
import com.petalo.ciclo.ui.components.UluletteMascot
import com.petalo.core.content.Mascot
import java.time.LocalTime
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.FallingHearts
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.viewmodel.LogViewModel
import com.petalo.ciclo.ui.viewmodel.PetaloViewModelFactory
import com.petalo.core.model.AppData
import java.time.LocalDate

enum class Tab(val label: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, Icons.Filled.Favorite),
    CALENDAR(R.string.tab_calendar, Icons.Filled.DateRange),
    LOG(R.string.tab_log, Icons.Filled.Edit),
    STATS(R.string.tab_stats, Icons.Filled.Info),
    SETTINGS(R.string.tab_settings, Icons.Filled.Settings),
}

/** Contenedor con la barra inferior y las transiciones entre pestañas. */
@Composable
fun PetaloRoot(data: AppData, onPinSet: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    val factory = PetaloViewModelFactory()
    val logViewModel: LogViewModel = viewModel(factory = factory)

    fun openLog(date: LocalDate) {
        logViewModel.open(date)
        tab = Tab.LOG
    }

    BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }

    // La gatita se vuelve casi transparente mientras cualquier pantalla se desplaza.
    var scrolling by remember { mutableStateOf(false) }
    var lastScroll by remember { mutableLongStateOf(0L) }
    val scrollWatcher = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                lastScroll = SystemClock.uptimeMillis()
                scrolling = true
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(lastScroll) {
        if (scrolling) {
            delay(700)
            scrolling = false
        }
    }
    val showMascot = data.settings.showMascot

    // Desde una notificación de ánimo: abre el Diario de hoy.
    val openLogRequest by com.petalo.ciclo.ui.DeepLink.openLog.collectAsState()
    LaunchedEffect(openLogRequest) {
        if (openLogRequest) {
            openLog(LocalDate.now())
            com.petalo.ciclo.ui.DeepLink.openLog.value = false
        }
    }

    // Los avisos lindos vienen activados: pide el permiso de notificaciones una sola vez.
    val context = androidx.compose.ui.platform.LocalContext.current
    val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        val memory = com.petalo.ciclo.reminders.NotificationMemory(context)
        val s = data.settings
        val wantsAny = s.cheerDaily || s.phaseTips || s.remindPeriod || s.remindLog || s.remindPill || s.moodSupport
        if (android.os.Build.VERSION.SDK_INT >= 33 && wantsAny && !memory.askedPermission &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            memory.askedPermission = true
            com.petalo.ciclo.ui.LockGuard.skipNextLock()
            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(Modifier.fillMaxSize()) {
        FallingHearts(Modifier.fillMaxSize(), color = Petalo.cycle.sparkle)
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Tab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = {
                                if (item == Tab.LOG && tab != Tab.LOG) logViewModel.open(LocalDate.now())
                                tab = item
                            },
                            icon = {
                                // El ícono elegido da un saltito rosa.
                                val selected = tab == item
                                val bump by animateFloatAsState(
                                    if (selected) 1.18f else 1f,
                                    spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow),
                                    label = "saltito",
                                )
                                Icon(item.icon, contentDescription = null, modifier = Modifier.graphicsLayer { scaleX = bump; scaleY = bump })
                            },
                            label = {
                                Text(
                                    stringResource(item.label),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
          Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally(tween(320)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(320))) togetherWith
                        (slideOutHorizontally(tween(320)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200)))
                },
                modifier = Modifier.padding(padding).nestedScroll(scrollWatcher),
                label = "pestanas",
            ) { current ->
              CompositionLocalProvider(LocalMascotInset provides if (showMascot) MascotReservedSpace else 0.dp) {
                when (current) {
                    Tab.HOME -> HomeScreen(
                        factory = factory,
                        onOpenLog = ::openLog,
                        onOpenCalendar = { tab = Tab.CALENDAR },
                        onOpenHealth = { tab = Tab.STATS },
                    )
                    Tab.CALENDAR -> CalendarScreen(factory = factory, onOpenDay = ::openLog)
                    Tab.LOG -> LogScreen(viewModel = logViewModel)
                    Tab.STATS -> StatsScreen(factory = factory)
                    Tab.SETTINGS -> SettingsScreen(factory = factory, data = data, onPinSet = onPinSet)
                }
              }
            }
            if (showMascot) {
                val today = LocalDate.now()
                val mood = remember(data, today) {
                    val facade = (context.applicationContext as PetaloApp).container.facade
                    Mascot.moodFor(data.logs[today.toString()], facade.predict(data, today)?.inPeriod == true, LocalTime.now().hour)
                }
                UluletteMascot(
                    mood = mood,
                    scrolling = scrolling,
                    onTapWhenCurious = { openLog(today) },
                    modifier = Modifier
                        .padding(padding)
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 8.dp),
                )
            }
          }
        }
    }
}
