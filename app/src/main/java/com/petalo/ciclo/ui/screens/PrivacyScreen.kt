package com.petalo.ciclo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.ConfirmDialog
import com.petalo.ciclo.ui.components.FallingHearts
import com.petalo.ciclo.ui.components.GradientButton
import com.petalo.ciclo.ui.components.PetaloCard
import com.petalo.ciclo.ui.components.SectionTitle
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.theme.ScriptStyle

/**
 * Aviso de privacidad con consentimiento expreso, como pide la Ley 8968 para datos de salud.
 * Se muestra una vez, antes de usar la app, y queda guardada la fecha en que lo aceptó.
 */
@Composable
fun PrivacyScreen(onAccept: () -> Unit, onDecline: () -> Unit) {
    var confirmDecline by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        FallingHearts(Modifier.fillMaxSize(), color = Petalo.cycle.sparkle, count = 14)
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.privacy_title),
                style = ScriptStyle.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            PetaloCard {
                SectionTitle(stringResource(R.string.privacy_what), emoji = "🔒")
                Text(stringResource(R.string.privacy_body), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.privacy_rights), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.privacy_not_medical), style = MaterialTheme.typography.bodyMedium)
            }
            GradientButton(stringResource(R.string.privacy_accept), onClick = onAccept, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { confirmDecline = true }) {
                Text(stringResource(R.string.privacy_decline), color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmDecline) {
        ConfirmDialog(
            title = stringResource(R.string.privacy_decline),
            text = stringResource(R.string.privacy_decline_confirm),
            confirm = stringResource(R.string.delete),
            onConfirm = { confirmDecline = false; onDecline() },
            onDismiss = { confirmDecline = false },
        )
    }
}
