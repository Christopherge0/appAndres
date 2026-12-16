package com.petalo.ciclo.ui

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.petalo.ciclo.ui.screens.LockScreen
import com.petalo.ciclo.ui.screens.OnboardingScreen
import com.petalo.ciclo.ui.screens.PetaloRoot
import com.petalo.ciclo.ui.screens.PrivacyScreen
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.theme.PetaloTheme
import com.petalo.ciclo.ui.viewmodel.AppUiState
import com.petalo.ciclo.ui.viewmodel.MainViewModel
import com.petalo.ciclo.ui.viewmodel.PetaloViewModelFactory
import com.petalo.core.model.ThemeMode

/**
 * Única actividad. Es FragmentActivity para poder usar la huella.
 * Si hay PIN, la app se bloquea al salir y oculta su contenido en "Recientes".
 */
class MainActivity : FragmentActivity() {
    private val mainViewModel: MainViewModel by viewModels { PetaloViewModelFactory() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            val state by mainViewModel.state.collectAsStateWithLifecycle()
            val theme = (state as? AppUiState.Ready)?.data?.settings?.theme ?: ThemeMode.SYSTEM
            val secure = when (val s = state) {
                is AppUiState.Locked -> true
                is AppUiState.Ready -> s.data.settings.hasPin
                else -> false
            }
            LaunchedEffect(secure) { setSecure(secure) }
            PetaloTheme(theme) { AppContent(state) }
        }
    }

    @Composable
    private fun AppContent(state: AppUiState) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Petalo.cycle.background),
        ) {
            AnimatedContent(
                targetState = state::class,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "raiz",
            ) { kind ->
                when (kind) {
                    AppUiState.Loading::class -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    AppUiState.Onboarding::class -> OnboardingScreen(onDone = mainViewModel::completeOnboarding)
                    AppUiState.Privacy::class -> PrivacyScreen(
                        onAccept = { mainViewModel.acceptPrivacy() },
                        onDecline = { mainViewModel.declinePrivacy() },
                    )
                    AppUiState.Locked::class -> (state as? AppUiState.Locked)?.let { locked ->
                        LockScreen(
                            settings = locked.settings,
                            onPin = { pin -> mainViewModel.tryUnlock(locked.settings, pin) },
                            onBiometricSuccess = mainViewModel::unlockWithBiometric,
                        )
                    }
                    else -> (state as? AppUiState.Ready)?.let { ready ->
                        PetaloRoot(data = ready.data, onPinSet = mainViewModel::keepUnlocked)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Un aviso tipo «¿Cómo te sientes?» abre directo el Diario (después del PIN si hay). */
    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_LOG, false) == true) {
            DeepLink.openLog.value = true
            intent.removeExtra(EXTRA_OPEN_LOG)
        }
    }

    companion object {
        const val EXTRA_OPEN_LOG = "abrir_diario"
    }

    private fun setSecure(secure: Boolean) {
        if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    override fun onStop() {
        super.onStop()
        if (LockGuard.consumeSkip()) return
        if (!isChangingConfigurations) mainViewModel.lock()
    }
}

/** Pedidos de navegación que llegan desde una notificación. */
object DeepLink {
    val openLog = kotlinx.coroutines.flow.MutableStateFlow(false)
}

/** Evita bloquear la app cuando se abre el selector de archivos o el menú Compartir. */
object LockGuard {
    @Volatile private var skip = false
    fun skipNextLock() { skip = true }
    fun consumeSkip(): Boolean = skip.also { skip = false }
}
