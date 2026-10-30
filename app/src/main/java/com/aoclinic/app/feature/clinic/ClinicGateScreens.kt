package com.aoclinic.app.feature.clinic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.theme.AoBodyStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AoTitleStyle
import com.aoclinic.app.domain.model.ImportFailureReason
import org.koin.androidx.compose.koinViewModel

@Composable
fun ResolvingClinicScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = AoTheme.colors.primary,
            strokeWidth = 3.dp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(id = R.string.resolving_clinic),
            style = AoBodyStyle,
            color = AoTheme.colors.ink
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
        icon = Icons.Filled.MedicalServices,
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
        icon = Icons.Filled.HourglassEmpty,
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
        icon = Icons.Filled.Block,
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
            .background(AoTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AoTheme.colors.tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CloudDownload,
                contentDescription = null,
                tint = AoTheme.colors.primary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(id = R.string.import_available_title),
            style = AoTitleStyle,
            color = AoTheme.colors.ink
        )

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = uiState) {
            is ClinicImportUiState.LoadingPreview, ClinicImportUiState.Importing -> {
                CircularProgressIndicator(
                    color = AoTheme.colors.primary,
                    strokeWidth = 3.dp
                )
                Spacer(modifier = Modifier.height(16.dp))
                val message = if (state is ClinicImportUiState.Importing) {
                    stringResource(id = R.string.import_in_progress)
                } else {
                    stringResource(id = R.string.resolving_clinic)
                }
                Text(
                    text = message,
                    style = AoBodyStyle,
                    color = AoTheme.colors.muted
                )
                Spacer(modifier = Modifier.height(24.dp))
                AoButton(
                    text = stringResource(id = R.string.sign_out),
                    onClick = onSignOut,
                    style = AoButtonStyle.Secondary,
                    enabled = state !is ClinicImportUiState.Importing,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            is ClinicImportUiState.Preview -> {
                Text(
                    text = stringResource(id = R.string.import_clinic_name, state.data.clinicName),
                    style = AoTitleStyle,
                    color = AoTheme.colors.ink
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(
                        id = R.string.import_summary,
                        state.data.doctors,
                        state.data.assistants,
                        state.data.suspended
                    ),
                    style = AoBodyStyle,
                    color = AoTheme.colors.muted
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(id = R.string.import_old_app_note),
                    style = AoBodyStyle,
                    color = AoTheme.colors.muted
                )

                Spacer(modifier = Modifier.height(24.dp))

                AoButton(
                    text = stringResource(id = R.string.import_create_button),
                    onClick = { viewModel.importClinic(legacyClinicId) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                AoButton(
                    text = stringResource(id = R.string.sign_out),
                    onClick = onSignOut,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            is ClinicImportUiState.Done -> {
                Text(
                    text = stringResource(id = R.string.import_done_title),
                    style = AoTitleStyle,
                    color = AoTheme.colors.ink
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(
                        id = R.string.import_done_counts,
                        state.report.imported,
                        state.report.skippedExisting
                    ),
                    style = AoBodyStyle,
                    color = AoTheme.colors.muted
                )

                if (state.report.failed.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AoMessage(
                        text = stringResource(id = R.string.import_partial_warning, state.report.failed.size)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    AoButton(
                        text = stringResource(id = R.string.import_retry),
                        onClick = { viewModel.importClinic(legacyClinicId) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                AoButton(
                    text = stringResource(id = R.string.import_continue),
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            is ClinicImportUiState.Error -> {
                val errorMsg = when (state.reason) {
                    ImportFailureReason.PermissionDenied, ImportFailureReason.NotOwner ->
                        stringResource(id = R.string.import_error_permission)
                    else -> stringResource(id = R.string.error_loading_clinic)
                }
                AoMessage(text = errorMsg)

                Spacer(modifier = Modifier.height(24.dp))

                AoButton(
                    text = stringResource(id = R.string.check_again),
                    onClick = { viewModel.loadPreview(legacyClinicId) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                AoButton(
                    text = stringResource(id = R.string.sign_out),
                    onClick = onSignOut,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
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
        icon = Icons.Filled.Error,
        title = stringResource(id = R.string.error_unknown),
        body = stringResource(id = R.string.error_loading_clinic),
        onRefresh = onRefresh,
        onSignOut = onSignOut,
        modifier = modifier
    )
}

@Composable
private fun ClinicMessageScreen(
    icon: ImageVector,
    title: String,
    body: String,
    onRefresh: (() -> Unit)?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AoTheme.colors.tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AoTheme.colors.primary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = title,
            style = AoTitleStyle,
            color = AoTheme.colors.ink
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = body,
            style = AoBodyStyle,
            color = AoTheme.colors.muted
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (onRefresh != null) {
            AoButton(
                text = stringResource(id = R.string.check_again),
                onClick = onRefresh,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        AoButton(
            text = stringResource(id = R.string.sign_out),
            onClick = onSignOut,
            style = AoButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
