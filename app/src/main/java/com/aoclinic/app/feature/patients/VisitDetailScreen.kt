package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.ProcedureLabelFormatter
import com.aoclinic.app.domain.model.ProcedureStatus
import com.aoclinic.app.domain.model.Session
import com.aoclinic.app.domain.model.SessionStatus
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.Visit
import com.aoclinic.app.domain.model.VisitStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VisitDetailScreen(
    visit: Visit,
    procedures: List<Procedure>,
    sessions: List<Session>,
    notation: ToothNotation,
    isArabic: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startedStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(visit.startedAt))
    val closedStr = visit.closedAt?.let { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(it)) }

    val visitProcs = procedures.filter { proc ->
        proc.visitId == visit.id || sessions.any { s -> s.procedureId == proc.id && s.visitId == visit.id }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = AoTheme.colors.ink)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.visit_detail_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
        }

        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.visit_started_title, startedStr),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    val isClosed = visit.status == VisitStatus.CLOSED
                    val statusRes = if (isClosed) R.string.visit_status_closed else R.string.visit_status_open
                    val tone = if (isClosed) AoPillTone.Neutral else AoPillTone.Warning
                    AoPill(text = stringResource(statusRes), tone = tone)
                }

                if (closedStr != null) {
                    Text(text = "Closed: $closedStr", fontSize = 12.sp, color = AoTheme.colors.muted)
                }

                if (!visit.chiefComplaint.isNullOrBlank()) {
                    Text(text = "Chief complaint: ${visit.chiefComplaint}", fontSize = 13.sp, color = AoTheme.colors.ink)
                }

                if (visit.nextStep != com.aoclinic.app.domain.model.NextStep.NONE) {
                    Text(text = "Next step: ${visit.nextStep.name}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.primary)
                }

                if (!visit.nextStepNote.isNullOrBlank()) {
                    Text(text = "Next step note: ${visit.nextStepNote}", fontSize = 12.sp, color = AoTheme.colors.muted)
                }
            }
        }

        Text(
            text = stringResource(R.string.visit_procedures) + " (${visitProcs.size})",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )

        if (visitProcs.isEmpty()) {
            Text(text = "No procedures in this visit.", fontSize = 13.sp, color = AoTheme.colors.muted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                visitProcs.forEach { proc ->
                    val procLabel = ProcedureLabelFormatter.formatProcedure(proc, notation, isArabic)
                    val procSessions = sessions.filter { it.procedureId == proc.id && it.visitId == visit.id }

                    val (statusRes, tone) = when (proc.status) {
                        ProcedureStatus.IN_PROGRESS -> R.string.procedure_status_in_progress to AoPillTone.Warning
                        ProcedureStatus.ON_HOLD -> R.string.procedure_status_on_hold to AoPillTone.Info
                        ProcedureStatus.COMPLETED -> R.string.procedure_status_completed to AoPillTone.Success
                        ProcedureStatus.CANCELLED -> R.string.procedure_status_cancelled to AoPillTone.Neutral
                    }

                    AoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = procLabel, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                                AoPill(text = stringResource(statusRes), tone = tone)
                            }

                            if (procSessions.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "Sessions in this visit:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted)
                                procSessions.forEach { sess ->
                                    val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(sess.sessionDate))
                                    val isDone = sess.status == SessionStatus.DONE
                                    val sessRes = if (isDone) R.string.session_status_done else R.string.session_status_draft
                                    val sessTone = if (isDone) AoPillTone.Success else AoPillTone.Warning

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = stringResource(R.string.session_n, sess.sessionNo) + " · $dateStr", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            AoPill(text = stringResource(sessRes), tone = sessTone)
                                        }
                                        if (!sess.note.isNullOrBlank()) {
                                            Text(text = sess.note, fontSize = 12.sp, color = AoTheme.colors.ink)
                                        }
                                        if (sess.complications.isNotEmpty()) {
                                            Text(text = "Complications: " + sess.complications.joinToString(", "), fontSize = 11.sp, color = AoTheme.colors.warning)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
