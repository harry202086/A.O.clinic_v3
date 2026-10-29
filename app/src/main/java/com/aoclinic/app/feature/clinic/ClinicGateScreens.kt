package com.aoclinic.app.feature.clinic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R

@Composable
fun ResolvingClinicScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(id = R.string.resolving_clinic),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
fun NoClinicScreen(
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClinicMessageScreen(
        title = stringResource(id = R.string.no_clinic_title),
        body = stringResource(id = R.string.no_clinic_body),
        onRefresh = onRefresh,
        onSignOut = onSignOut,
        modifier = modifier
    )
}

@Composable
fun WaitingForOwnerScreen(
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClinicMessageScreen(
        title = stringResource(id = R.string.waiting_owner_title),
        body = stringResource(id = R.string.waiting_owner_body),
        onRefresh = onRefresh,
        onSignOut = onSignOut,
        modifier = modifier
    )
}

@Composable
fun SuspendedScreen(
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClinicMessageScreen(
        title = stringResource(id = R.string.suspended_title),
        body = stringResource(id = R.string.suspended_body),
        onRefresh = onRefresh,
        onSignOut = onSignOut,
        modifier = modifier
    )
}

@Composable
fun ImportAvailableScreen(
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClinicMessageScreen(
        title = stringResource(id = R.string.import_available_title),
        body = stringResource(id = R.string.import_available_body),
        onRefresh = null,
        onSignOut = onSignOut,
        modifier = modifier
    )
}

@Composable
fun ClinicErrorScreen(
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClinicMessageScreen(
        title = stringResource(id = R.string.error_unknown),
        body = stringResource(id = R.string.error_loading_clinic),
        onRefresh = onRefresh,
        onSignOut = onSignOut,
        modifier = modifier
    )
}

@Composable
private fun ClinicMessageScreen(
    title: String,
    body: String,
    onRefresh: (() -> Unit)?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (onRefresh != null) {
            Button(
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(id = R.string.check_again))
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(id = R.string.sign_out))
        }
    }
}
