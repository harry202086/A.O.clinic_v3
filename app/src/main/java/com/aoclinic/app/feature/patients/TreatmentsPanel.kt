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
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.TreatmentController
import com.aoclinic.app.domain.model.TreatmentScreenModel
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
    showEmpty: Boolean = false,
    view: TreatmentView = TreatmentView.ALL
) {
    val model = remember(repo, clinicId, role, uid) {
        val c = TreatmentController(repo, clinicId, role, uid, { UUID.randomUUID().toString() }, { System.currentTimeMillis() })
        TreatmentScreenModel(repo, c, role, clinicId)
    }
    DisposableEffect(repo, clinicId, patientId) {
        model.open(patientId)
        onDispose { model.close() }
    }
    LaunchedEffect(repo) {
        repo.syncEvents.collect { if (it is TreatmentSyncEvent.Rejected) onRejected(it.reason.orEmpty()) }
    }
    val list by repo.treatments.collectAsState()
    var cancelId by remember { mutableStateOf<String?>(null) }
    var priceId by remember { mutableStateOf<String?>(null) }
    if (list.isEmpty()) {
        if (showEmpty) androidx.compose.material3.Text(
            com.aoclinic.app.domain.model.Bilingual("No treatments yet. Diagnose a tooth on the chart.", "مفيش علاجات لسه. شخّص سن من الرسم.").forLocale(isArabic),
            color = com.aoclinic.app.core.ui.theme.AoTheme.colors.muted
        )
        return
    }
    TreatmentsSection(
        model.state(), isArabic, { model.start(it) }, { model.finish(it) },
        { cancelId = it }, { priceId = it }, modifier, view
    )
    cancelId?.let { id ->
        CancelTreatmentDialog(isArabic, { cancelId = null }) { model.cancel(id, it); cancelId = null }
    }
    list.firstOrNull { it.id == priceId }?.let { t ->
        PriceChangeDialog(t.listAmount, t.effectiveAmount, isArabic, { priceId = null }) { p, r ->
            model.changePrice(t.id, p, r); priceId = null
        }
    }
}
