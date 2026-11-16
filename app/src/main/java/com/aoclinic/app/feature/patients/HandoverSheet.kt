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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.NextStep
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.ToothNotation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HandoverSheet(
    sheetState: SheetState,
    todaySessions: List<Session>,
    procedures: List<Procedure>,
    notation: ToothNotation,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onConfirmHandover: (nextStep: NextStep, note: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val continuingProcedures = remember(procedures) {
        procedures.filter { it.status == ProcedureStatus.IN_PROGRESS || it.status == ProcedureStatus.ON_HOLD }
    }

    val hasContinuing = continuingProcedures.isNotEmpty()
    var selectedNextStep by remember { mutableStateOf(if (hasContinuing) NextStep.BOOK else NextStep.NOT_NEEDED) }
    val suggestedStep = if (hasContinuing) NextStep.BOOK else NextStep.NOT_NEEDED
    val hasDraftSessionsToday = todaySessions.any { it.status == SessionStatus.DRAFT }

    var noteInput by remember { mutableStateOf("") }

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
                text = stringResource(R.string.handover_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            // Today's Sessions Summary
            Text(
                text = stringResource(R.string.handover_sessions) + " (${todaySessions.size})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            if (todaySessions.isEmpty()) {
                Text(
                    text = stringResource(R.string.handover_nothing_today),
                    fontSize = 13.sp,
                    color = AoTheme.colors.muted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todaySessions.forEach { sess ->
                        val proc = procedures.firstOrNull { it.id == sess.procedureId }
                        val procLabel = if (proc != null) {
                            ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                        } else "Procedure"

                        val isDone = sess.status == SessionStatus.DONE
                        val statusRes = if (isDone) R.string.session_status_done else R.string.session_status_draft
                        val tone = if (isDone) AoPillTone.Success else AoPillTone.Warning

                        AoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = procLabel,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AoTheme.colors.ink
                                    )
                                    AoPill(text = stringResource(statusRes), tone = tone)
                                }

                                val noteText = if (!sess.note.isNullOrBlank()) {
                                    sess.note
                                } else stringResource(R.string.handover_note_empty)

                                Text(
                                    text = noteText,
                                    fontSize = 12.sp,
                                    color = if (sess.note.isNullOrBlank()) AoTheme.colors.muted else AoTheme.colors.ink
                                )
                            }
                        }
                    }
                }
            }

            // Continuing Procedures
            if (continuingProcedures.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.handover_continuing) + " (${continuingProcedures.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    continuingProcedures.forEach { proc ->
                        val label = ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                        Text(text = "• $label", fontSize = 13.sp, color = AoTheme.colors.ink)
                    }
                }
            }

            // Next Step Radio Buttons
            Text(
                text = stringResource(R.string.visit_next_step),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            listOf(
                NextStep.BOOK to stringResource(R.string.next_step_book),
                NextStep.FOLLOWUP to stringResource(R.string.next_step_followup),
                NextStep.NOT_NEEDED to stringResource(R.string.next_step_not_needed),
                NextStep.DECLINED to stringResource(R.string.next_step_declined)
            ).forEach { (step, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedNextStep = step }
                ) {
                    RadioButton(selected = selectedNextStep == step, onClick = { selectedNextStep = step })
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = label, fontSize = 13.sp, color = AoTheme.colors.ink, modifier = Modifier.weight(1f))
                    if (step == suggestedStep) {
                        AoPill(text = stringResource(R.string.handover_suggested), tone = AoPillTone.Info)
                    }
                }
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = { if (it.length <= 300) noteInput = it },
                placeholder = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            // Plain Lock Note Sentence (only when DRAFT sessions exist today)
            if (hasDraftSessionsToday) {
                Text(
                    text = stringResource(R.string.handover_lock_note),
                    fontSize = 12.sp,
                    color = AoTheme.colors.muted
                )
            }

            // Confirm Handover Button
            AoButton(
                text = stringResource(R.string.handover_button),
                onClick = {
                    onConfirmHandover(selectedNextStep, noteInput.takeIf { it.isNotBlank() })
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
