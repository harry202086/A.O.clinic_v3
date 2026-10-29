package com.aoclinic.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.core.i18n.LocaleManager
import com.google.firebase.FirebaseApp

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.home_title),
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(onClick = { LocaleManager.setLanguage("en") }) {
                Text(text = stringResource(id = R.string.language_english))
            }

            Button(onClick = { LocaleManager.setLanguage("ar") }) {
                Text(text = stringResource(id = R.string.language_arabic))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // TEMPORARY - remove later
        val projectId = FirebaseApp.getInstance().options.projectId ?: "unknown"
        Text(
            text = "Firebase project: $projectId",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
