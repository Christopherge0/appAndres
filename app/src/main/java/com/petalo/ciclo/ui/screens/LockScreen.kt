package com.petalo.ciclo.ui.screens

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.FallingHearts
import com.petalo.ciclo.ui.components.GradientButton
import com.petalo.ciclo.ui.components.SoftButton
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.theme.ScriptStyle
import com.petalo.core.model.Settings

/** Ayudante para la huella (BiometricPrompt). */
object BiometricHelper {
    fun canUse(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

    fun prompt(activity: FragmentActivity, onSuccess: () -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.biometric_title))
            .setNegativeButtonText(activity.getString(R.string.biometric_negative))
            .setAllowedAuthenticators(BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }
}

@Composable
fun PinField(value: String, onChange: (String) -> Unit, label: String, onDone: () -> Unit = {}) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(8)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun LockScreen(settings: Settings, onPin: (String) -> Boolean, onBiometricSuccess: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var attempts by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }
    val biometric = settings.useBiometric && activity != null && BiometricHelper.canUse(context)

    LaunchedEffect(Unit) { if (biometric) BiometricHelper.prompt(activity!!, onBiometricSuccess) }
    LaunchedEffect(attempts) {
        if (attempts > 0) {
            for (x in listOf(24f, -20f, 14f, -8f, 0f)) shake.animateTo(x, spring(stiffness = Spring.StiffnessHigh))
        }
    }

    fun submit() {
        if (!onPin(pin)) {
            wrong = true
            pin = ""
            attempts++
        }
    }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        FallingHearts(Modifier.fillMaxSize(), color = Petalo.cycle.sparkle, count = 12)
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.app_name),
                style = ScriptStyle.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(24.dp))
            Column(Modifier.offset { IntOffset(shake.value.toInt(), 0) }) {
                PinField(pin, { pin = it; wrong = false }, stringResource(R.string.lock_enter), onDone = ::submit)
            }
            if (wrong) {
                Text(stringResource(R.string.lock_wrong), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(16.dp))
            GradientButton(stringResource(R.string.lock_unlock), onClick = ::submit, modifier = Modifier.fillMaxWidth(), enabled = pin.length >= 4)
            if (biometric) {
                Spacer(Modifier.height(10.dp))
                SoftButton(stringResource(R.string.lock_biometric), onClick = { BiometricHelper.prompt(activity!!, onBiometricSuccess) })
            }
        }
    }
}
