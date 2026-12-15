package com.petalo.ciclo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.petalo.ciclo.R
import com.petalo.ciclo.ui.components.GradientButton
import com.petalo.ciclo.ui.theme.Petalo
import com.petalo.ciclo.ui.theme.PetaloTheme

/** Pantalla que Health Connect muestra para explicar el uso de los datos. */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PetaloTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Petalo.cycle.background)
                        .safeDrawingPadding()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(stringResource(R.string.rationale_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.rationale_text), style = MaterialTheme.typography.bodyLarge)
                    GradientButton(stringResource(R.string.close), onClick = { finish() })
                }
            }
        }
    }
}
