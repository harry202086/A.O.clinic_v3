package com.aoclinic.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.core.i18n.LocaleManager
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.feature.auth.SessionViewModel

@Composable
fun HomeScreen(
    member: ClinicMember,
    sessionViewModel: SessionViewModel,
    modifier: Modifier = Modifier
) {
    val email = member.email ?: sessionViewModel.currentSession?.email ?: ""
    val roleText = when (member.role) {
        ClinicRole.OWNER -> stringResource(id = R.string.role_owner)
        ClinicRole.DOCTOR -> stringResource(id = R.string.role_doctor)
        ClinicRole.ASSISTANT -> stringResource(id = R.string.role_assistant)
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.home_title),
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(id = R.string.signed_in_as, email),
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(id = R.string.role_label, roleText),
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        // TEMPORARY - remove later
        Text(
            text = "Clinic ID: ${member.clinicId}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedButton(onClick = { sessionViewModel.signOut() }) {
            Text(text = stringResource(id = R.string.sign_out))
        }
    }
}
