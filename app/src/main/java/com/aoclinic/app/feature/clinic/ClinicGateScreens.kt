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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.ImportFailureReason
import org.koin.androidx.compose.koinViewModel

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
    legacyClinicId: String,
    onSignOut: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClinicImportViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(legacyClinicId) {
        viewModel.loadPreview(legacyClinicId)
    }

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
            text = stringResource(id = R.string.import_available_title),
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = uiState) {
            is ClinicImportUiState.LoadingPreview, ClinicImportUiState.Importing -> {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                val message = if (state is ClinicImportUiState.Importing) {
                    stringResource(id = R.string.import_in_progress)
                } else {
                    stringResource(id = R.string.resolving_clinic)
                }
                Text(text = message, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    enabled = state !is ClinicImportUiState.Importing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.sign_out))
                }
            }

            is ClinicImportUiState.Preview -> {
                Text(
                    text = stringResource(id = R.string.import_clinic_name, state.data.clinicName),
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(
                        id = R.string.import_summary,
                        state.data.doctors,
                        state.data.assistants,
                        state.data.suspended
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(id = R.string.import_old_app_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.importClinic(legacyClinicId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.import_create_button))
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.sign_out))
                }
            }

            is ClinicImportUiState.Done -> {
                Text(
                    text = stringResource(id = R.string.import_done_title),
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(
                        id = R.string.import_done_counts,
                        state.report.imported,
                        state.report.skippedExisting
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )

                if (state.report.failed.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.import_partial_warning, state.report.failed.size),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.importClinic(legacyClinicId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = stringResource(id = R.string.import_retry))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.import_continue))
                }
            }

            is ClinicImportUiState.Error -> {
                val errorMsg = when (state.reason) {
                    ImportFailureReason.PermissionDenied, ImportFailureReason.NotOwner ->
                        stringResource(id = R.string.import_error_permission)
                    else -> stringResource(id = R.string.error_loading_clinic)
                }
                Text(
                    text = errorMsg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.loadPreview(legacyClinicId) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.check_again))
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.sign_out))
                }
            }
        }
    }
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
