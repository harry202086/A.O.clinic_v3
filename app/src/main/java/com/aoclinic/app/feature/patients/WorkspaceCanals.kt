package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*
import com.aoclinic.app.domain.repository.CanalRepository
import org.koin.compose.koinInject

@Composable
fun WorkspaceCanals(
    treatment: Treatment, clinicId: String, patientId: String, uid: String,
    repo: CanalRepository = koinInject(),
    onDirty: () -> Unit = {}
) {
    DisposableEffect(repo, clinicId, patientId) {
        repo.observePatient(clinicId, patientId)
        onDispose { repo.stopObserving() }
    }
    val all by repo.canals.collectAsState()
    val saved = all.firstOrNull { it.treatmentId == treatment.id }
    var roots by remember(treatment.id, saved?.updatedAt) {
        mutableStateOf(EndoCanals.build(saved, EndoCanals.toothOf(treatment)))
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        roots.forEach { r ->
            Text(r.rootName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
            r.canals.forEach { c ->
                var text by remember(c.name, c.workingLengthTenths) {
                    mutableStateOf(EndoCanals.lengthLabel(c.workingLengthTenths))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(c.name, fontSize = 13.sp, color = AoTheme.colors.ink, modifier = Modifier.width(44.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it
                            roots = EndoCanals.setLength(roots, r.rootName, c.name, EndoCanals.parseLength(it))
                            onDirty()
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(checked = c.obturated, onCheckedChange = { roots = EndoCanals.toggleObturated(roots, r.rootName, c.name); onDirty() })
                }
            }
        }
        AoButton(stringResource(R.string.tx_save), { repo.save(clinicId, TreatmentCanals(treatment.id, patientId, roots), uid) }, Modifier.fillMaxWidth())
    }
}
