package com.aoclinic.app.feature.patients

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.PatientImportFailureReason
import com.aoclinic.app.domain.model.PatientImportPreview
import com.aoclinic.app.domain.model.PatientImportReport
import com.aoclinic.app.domain.model.SkipReason
import org.koin.androidx.compose.koinViewModel

@Composable
fun PatientImportScreen(
    member: ClinicMember,
    onNavigateBack: () -> Unit,
    onNavigateToPatients: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PatientImportViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(member.clinicId) {
        viewModel.loadPreview(member.clinicId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = AoTheme.colors.ink
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.import_patients_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (val current = state) {
                is PatientImportUiState.LoadingPreview -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AoTheme.colors.primary)
                    }
                }

                is PatientImportUiState.PreviewReady -> {
                    PreviewContent(
                        preview = current.preview,
                        isConfirming = current.isConfirming,
                        onImportClick = { viewModel.showConfirmDialog() },
                        onConfirmImport = {
                            viewModel.dismissConfirmDialog()
                            viewModel.startImport(member.clinicId)
                        },
                        onDismissConfirm = { viewModel.dismissConfirmDialog() },
                        onRefresh = { viewModel.loadPreview(member.clinicId) }
                    )
                }

                is PatientImportUiState.Importing -> {
                    ImportingContent(
                        done = current.done,
                        total = current.total
                    )
                }

                is PatientImportUiState.Finished -> {
                    FinishedContent(
                        report = current.report,
                        onOpenPatients = onNavigateToPatients,
                        onDone = onNavigateBack,
                        onRetryFailed = { viewModel.startImport(member.clinicId) }
                    )
                }

                is PatientImportUiState.Error -> {
                    ErrorContent(
                        reason = current.reason,
                        onRetry = { viewModel.loadPreview(member.clinicId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewContent(
    preview: PatientImportPreview,
    isConfirming: Boolean,
    onImportClick: () -> Unit,
    onConfirmImport: () -> Unit,
    onDismissConfirm: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Reassurance Banner
        Text(
            text = stringResource(R.string.import_old_untouched),
            fontSize = 13.sp,
            color = AoTheme.colors.muted
        )

        // Summary Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatRow(label = stringResource(R.string.import_total_old), value = preview.totalLegacy.toString())
                StatRow(label = stringResource(R.string.import_active), value = preview.activeCount.toString())
                StatRow(label = stringResource(R.string.import_archived), value = preview.archivedCount.toString())
                StatRow(label = stringResource(R.string.import_already), value = preview.alreadyImported.toString())
                HorizontalDivider(color = AoTheme.colors.divider)
                StatRow(
                    label = stringResource(R.string.import_ready),
                    value = preview.importable.toString(),
                    isBold = true
                )
            }
        }

        // Needs Review Card
        val totalSkippedForReview = preview.needsReviewGender + preview.needsReviewAge + preview.needsReviewName
        if (totalSkippedForReview > 0) {
            var expanded by remember { mutableStateOf(false) }
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.import_review_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = AoTheme.colors.ink
                        )
                    }

                    if (preview.needsReviewGender > 0) {
                        StatRow(label = stringResource(R.string.import_reason_gender), value = preview.needsReviewGender.toString())
                    }
                    if (preview.needsReviewAge > 0) {
                        StatRow(label = stringResource(R.string.import_reason_age), value = preview.needsReviewAge.toString())
                    }
                    if (preview.needsReviewName > 0) {
                        StatRow(label = stringResource(R.string.import_reason_name), value = preview.needsReviewName.toString())
                    }

                    Text(
                        text = stringResource(R.string.import_review_note),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HorizontalDivider(color = AoTheme.colors.divider)
                            preview.skipped
                                .filter { it.reason != SkipReason.ALREADY_IMPORTED }
                                .take(100)
                                .forEach { skipped ->
                                    val reasonLabel = when (skipped.reason) {
                                        SkipReason.UNKNOWN_GENDER -> stringResource(R.string.import_reason_gender)
                                        SkipReason.INVALID_AGE -> stringResource(R.string.import_reason_age)
                                        SkipReason.BLANK_NAME -> stringResource(R.string.import_reason_name)
                                        SkipReason.ALREADY_IMPORTED -> stringResource(R.string.import_already)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = skipped.displayName, fontSize = 13.sp, color = AoTheme.colors.ink)
                                        Text(text = reasonLabel, fontSize = 12.sp, color = AoTheme.colors.muted)
                                    }
                                }
                        }
                    }
                }
            }
        }

        // Missing Data Card
        if (preview.missingPhoneCount > 0 || preview.missingAddressCount > 0) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.import_missing_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    if (preview.missingPhoneCount > 0) {
                        Text(
                            text = stringResource(R.string.import_missing_phone, preview.missingPhoneCount),
                            fontSize = 13.sp,
                            color = AoTheme.colors.ink
                        )
                    }
                    if (preview.missingAddressCount > 0) {
                        Text(
                            text = stringResource(R.string.import_missing_address, preview.missingAddressCount),
                            fontSize = 13.sp,
                            color = AoTheme.colors.ink
                        )
                    }
                    Text(
                        text = stringResource(R.string.import_missing_note),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                }
            }
        }

        // Gender Values Found Card
        if (preview.genderValueCounts.isNotEmpty()) {
            var expanded by remember { mutableStateOf(false) }
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.import_gender_values_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = AoTheme.colors.ink
                        )
                    }

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            preview.genderValueCounts.forEach { (rawVal, count) ->
                                StatRow(label = "\"$rawVal\"", value = count.toString())
                            }
                        }
                    }
                }
            }
        }

        // Possible Duplicates Card
        if (preview.duplicateGroups.isNotEmpty()) {
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.import_duplicates_title),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = stringResource(R.string.import_duplicates_note),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    preview.duplicateGroups.take(20).forEach { dupGroup ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = dupGroup.names.joinToString(", "),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.ink
                            )
                            Text(
                                text = dupGroup.phone,
                                fontSize = 12.sp,
                                color = AoTheme.colors.muted
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons
        AoButton(
            text = stringResource(R.string.import_button, preview.importable),
            onClick = onImportClick,
            enabled = preview.importable > 0,
            modifier = Modifier.fillMaxWidth()
        )

        AoButton(
            text = stringResource(R.string.import_refresh),
            onClick = onRefresh,
            style = AoButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (isConfirming) {
        AlertDialog(
            onDismissRequest = onDismissConfirm,
            title = { Text(stringResource(R.string.import_confirm_title)) },
            text = { Text(stringResource(R.string.import_confirm_body, preview.importable)) },
            confirmButton = {
                TextButton(onClick = onConfirmImport) {
                    Text(
                        text = stringResource(R.string.import_create_button),
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissConfirm) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}

@Composable
private fun ImportingContent(
    done: Int,
    total: Int
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.import_progress, done, total),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(24.dp))
        val progress = if (total > 0) done.toFloat() / total.toFloat() else 0f
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = AoTheme.colors.primary
        )
    }
}

@Composable
private fun FinishedContent(
    report: PatientImportReport,
    onOpenPatients: () -> Unit,
    onDone: () -> Unit,
    onRetryFailed: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.import_patients_done_title),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(16.dp))
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.import_patients_done_counts, report.imported, report.skippedExisting),
                    fontSize = 14.sp,
                    color = AoTheme.colors.ink
                )
                if (report.failed.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.import_failed_count, report.failed.size),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.danger
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (report.failed.isNotEmpty()) {
            AoButton(
                text = stringResource(R.string.import_retry_failed),
                onClick = onRetryFailed,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        AoButton(
            text = stringResource(R.string.import_open_patients),
            onClick = onOpenPatients,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        AoButton(
            text = stringResource(R.string.import_done_button),
            onClick = onDone,
            style = AoButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ErrorContent(
    reason: PatientImportFailureReason,
    onRetry: () -> Unit
) {
    val message = when (reason) {
        PatientImportFailureReason.Offline -> stringResource(R.string.import_error_offline)
        PatientImportFailureReason.PermissionDenied -> stringResource(R.string.import_patients_error_permission)
        else -> stringResource(R.string.import_error_generic)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AoMessage(text = message)
        Spacer(modifier = Modifier.height(24.dp))
        AoButton(
            text = stringResource(R.string.import_refresh),
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = if (isBold) AoTheme.colors.ink else AoTheme.colors.muted
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            color = AoTheme.colors.ink
        )
    }
}
