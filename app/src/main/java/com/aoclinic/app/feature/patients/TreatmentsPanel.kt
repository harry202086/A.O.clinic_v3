package com.aoclinic.app.feature.patients

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.TreatmentController
import com.aoclinic.app.domain.model.TreatmentScreenModel
import com.aoclinic.app.domain.repository.SessionRepository
import com.aoclinic.app.domain.repository.TreatmentRepository
import com.aoclinic.app.domain.repository.TreatmentSyncEvent
import java.util.UUID
import org.koin.compose.koinInject

@Composable
fun TreatmentsPanel(
    clinicId: String,
    patientId: String,
    role: ClinicRole,
    uid: String,
    isArabic: Boolean,
    onRejected: (String) -> Unit,
    modifier: Modifier = Modifier,
    repo: TreatmentRepository = koinInject(),
    sessionsRepo: SessionRepository = koinInject(),
    showEmpty: Boolean = false,
    view: TreatmentView = TreatmentView.ALL,
    notation: com.aoclinic.app.domain.model.ToothNotation = com.aoclinic.app.domain.model.ToothNotation.PALMER
) {
    val model = remember(repo, clinicId, role, uid) {
        val c = TreatmentController(repo, clinicId, role, uid, { UUID.randomUUID().toString() }, { System.currentTimeMillis() })
        TreatmentScreenModel(repo, c, role, clinicId)
    }
    DisposableEffect(repo, clinicId, patientId) {
        model.open(patientId)
        onDispose { model.close() }
    }
    DisposableEffect(sessionsRepo, clinicId, patientId) {
        sessionsRepo.observePatient(clinicId, patientId)
        onDispose { sessionsRepo.stopObserving() }
    }
    LaunchedEffect(repo) {
        repo.syncEvents.collect { if (it is TreatmentSyncEvent.Rejected) onRejected(it.reason.orEmpty()) }
    }
    val list by repo.treatments.collectAsState()
    val sessions by sessionsRepo.sessions.collectAsState()
    var cancelId by remember { mutableStateOf<String?>(null) }
    var priceId by remember { mutableStateOf<String?>(null) }
    var openId by remember { mutableStateOf<String?>(null) }
    val notes by repo.notes.collectAsState()
    val st = model.state()
    if (list.isEmpty() || !view.hasRows(st)) {
        if (showEmpty) androidx.compose.material3.Text(
            stringResource(view.hintRes()),
            color = com.aoclinic.app.core.ui.theme.AoTheme.colors.muted
        )
        return
    }
    TreatmentsSection(
        st, isArabic, { model.start(it) }, { model.finish(it) },
        { cancelId = it }, { priceId = it }, modifier, view, notation, onOpen = if (canOpenWorkspace(role)) { { id: String -> openId = id } } else null
    )
    cancelId?.let { id ->
        CancelTreatmentDialog(isArabic, { cancelId = null }) { model.cancel(id, it); cancelId = null }
    }
    val openRow = with(st) { (planned + inProgress + done + cancelled).firstOrNull { it.treatment.id == openId } }
    if (canOpenWorkspace(role) && openRow != null) {
        WorkspaceSheet(
            row = openRow,
            clinicId = clinicId,
            patientId = patientId,
            uid = uid,
            isArabic = isArabic,
            role = role,
            notation = notation,
            notes = notes.filter { it.treatmentId == openRow.treatment.id },
            sessions = sessions,
            allTreatments = list,
            sessionRepo = sessionsRepo,
            onPrice = { priceId = openRow.treatment.id },
            onDismiss = { openId = null }
        )
    }
    list.firstOrNull { it.id == priceId }?.let { t ->
        PriceChangeDialog(t.listAmount, t.effectiveAmount, isArabic, { priceId = null }) { p, r ->
            model.changePrice(t.id, p, r); priceId = null
        }
    }
}
