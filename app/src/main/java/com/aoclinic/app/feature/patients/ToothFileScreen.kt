package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering
import com.aoclinic.app.domain.model.TreatmentLabels
import com.aoclinic.app.domain.repository.TreatmentRepository
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ToothFileScreen(
    tooth: Int,
    patientName: String,
    clinicId: String,
    patientId: String,
    notation: ToothNotation,
    onClose: () -> Unit,
    repo: TreatmentRepository = koinInject()
) {
    DisposableEffect(repo, clinicId, patientId) {
        repo.observePatient(clinicId, patientId)
        onDispose { repo.stopObserving() }
    }
    val treatments by repo.treatments.collectAsState()
    val filtered = remember(treatments, tooth) {
        treatments.filter { it.teeth.contains(tooth) }
            .sortedByDescending { it.doneAt ?: it.startedAt ?: it.createdAt }
    }
    val dateFormat = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = AoTheme.colors.surface) {
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "$patientName • ${ToothNumbering.display(tooth, notation)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = stringResource(R.string.tooth_file_title),
                        fontSize = 13.sp,
                        color = AoTheme.colors.muted
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.tooth_file_empty),
                            fontSize = 14.sp,
                            color = AoTheme.colors.muted
                        )
                    } else {
                        filtered.forEach { t ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = TreatmentLabels.family(t.familyId),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AoTheme.colors.ink
                                )
                                val dateStr = dateFormat.format(Date(t.doneAt ?: t.startedAt ?: t.createdAt))
                                Text(
                                    text = "$dateStr • ${TreatmentLabels.status(t.status)}",
                                    fontSize = 12.sp,
                                    color = AoTheme.colors.muted
                                )
                                val selections = TreatmentLabels.selections(t)
                                if (selections.isNotBlank()) {
                                    Text(
                                        text = selections,
                                        fontSize = 12.sp,
                                        color = AoTheme.colors.muted
                                    )
                                }
                            }
                        }
                    }
                }

                AoButton(
                    stringResource(R.string.tx_close),
                    onClose,
                    Modifier.fillMaxWidth(),
                    AoButtonStyle.Text
                )
            }
        }
    }
}
