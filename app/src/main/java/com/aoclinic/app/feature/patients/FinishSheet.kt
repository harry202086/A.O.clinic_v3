package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.DiagnosisUpdate
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.ToothNotation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FinishType {
    END_TODAYS_WORK,
    FINISH_PROCEDURE,
    COMPLETE_TREATMENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishSheet(
    sheetState: SheetState,
    finishType: FinishType,
    procedure: Procedure,
    session: Session,
    diagnosisUpdates: List<DiagnosisUpdate>,
    notation: ToothNotation,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (checkedUpdates: List<DiagnosisUpdate>) -> Unit,
    modifier: Modifier = Modifier
) {
    var checkedKeys by remember(diagnosisUpdates) {
        mutableStateOf(diagnosisUpdates.map { it.key }.toSet())
    }

    val procLabel = ProcedureLabelFormatter.formatProcedure(procedure, notation, isArabic)
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(session.sessionDate))

    val confirmButtonText = when (finishType) {
        FinishType.END_TODAYS_WORK -> stringResource(R.string.end_todays_work)
        FinishType.FINISH_PROCEDURE -> stringResource(R.string.finish_procedure)
        FinishType.COMPLETE_TREATMENT -> stringResource(R.string.complete_treatment)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier.imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = confirmButtonText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            // Procedure & Session Summary
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = procLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)

                    Text(
                        text = stringResource(R.string.finish_summary_session, session.sessionNo, dateStr),
                        fontSize = 13.sp,
                        color = AoTheme.colors.ink
                    )

                    val statusSummaryText = when (finishType) {
                        FinishType.END_TODAYS_WORK -> stringResource(R.string.finish_summary_continues)
                        else -> stringResource(R.string.finish_summary_procedure)
                    }

                    Text(
                        text = statusSummaryText,
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )

                    val noteText = if (!session.note.isNullOrBlank()) session.note else stringResource(R.string.finish_no_notes)
                    Text(
                        text = "Note: $noteText",
                        fontSize = 12.sp,
                        color = if (session.note.isNullOrBlank()) AoTheme.colors.muted else AoTheme.colors.ink
                    )
                }
            }

            // Diagnosis Updates Section (Only for completion types)
            if (finishType != FinishType.END_TODAYS_WORK && diagnosisUpdates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.diagnosis_update_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )

                    Text(
                        text = stringResource(R.string.diagnosis_update_hint),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )

                    diagnosisUpdates.forEach { update ->
                        val isChecked = update.key in checkedKeys
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    checkedKeys = if (isChecked) checkedKeys - update.key else checkedKeys + update.key
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { chk ->
                                    checkedKeys = if (chk) checkedKeys + update.key else checkedKeys - update.key
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = update.labelText, fontSize = 13.sp, color = AoTheme.colors.ink)
                        }
                    }
                }
            }

            AoButton(
                text = confirmButtonText,
                onClick = {
                    val selected = diagnosisUpdates.filter { it.key in checkedKeys }
                    onConfirm(selected)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
