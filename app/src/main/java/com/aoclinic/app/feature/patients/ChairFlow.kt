package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.ComplaintCatalog
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.Procedure
import com.aoclinic.app.domain.model.Session
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
internal fun ChairFlow(
    patient: Patient,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    chartViewModel: com.aoclinic.app.feature.chart.ToothChartViewModel,
    show: Boolean,
    startAtPlan: Boolean = false,
    onDismiss: () -> Unit,
    onShowSnackbarMessage: (String) -> Unit,
    currentComplaint: String?,
    onSaveComplaint: (String?) -> Unit,
    lastComplaintChips: Set<String>,
    onComplaintChipsUsed: (Set<String>) -> Unit,
    priceRepository: com.aoclinic.app.domain.repository.PriceRepository = koinInject(),
    themePreferences: com.aoclinic.app.core.ui.theme.ThemePreferences = koinInject(),
    treatmentRepo: com.aoclinic.app.domain.repository.TreatmentRepository = koinInject()
) {
    var stage by remember(show) { mutableStateOf(if (startAtPlan) 1 else if (effectiveRole == ClinicRole.OWNER) -1 else 0) }

    var suggestedFamilyId by remember(show) { mutableStateOf<String?>(null) }
    var suggestedSelections by remember(show) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var complaintChips by remember(show) { mutableStateOf(lastComplaintChips) }
    var pendingComplaint by remember(show) { mutableStateOf("") }

    if (!show) return

    val context = LocalContext.current
    val visuals by chartViewModel.visuals.collectAsState()
    val selectionState by chartViewModel.selectionState.collectAsState()
    val viewMode by chartViewModel.viewMode.collectAsState()
    val keepPrimary by chartViewModel.keepPrimary.collectAsState()
    val overrides by chartViewModel.effectiveOverrides.collectAsState()
    val rawFindings by chartViewModel.rawFindings.collectAsState()
    val demoVisuals by chartViewModel.demoVisuals.collectAsState()
    val highlightedTeeth by chartViewModel.highlightedTeeth.collectAsState()
    val priceRows by priceRepository.rows.collectAsState()
    val planItems by chartViewModel.planItems.collectAsState()
    val notation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)

    val currentAge = patient.currentAgeYears()
    val isArabic = remember { Locale.getDefault().language == "ar" }

    val showPermanent = com.aoclinic.app.domain.model.ToothDentitionRules.showPermanent(currentAge)
    val showPrimary = com.aoclinic.app.domain.model.ToothDentitionRules.showPrimary(currentAge, keepPrimary)
    val selectableTeeth = remember(currentAge, overrides, visuals, showPermanent, showPrimary) {
        com.aoclinic.app.domain.model.SelectableTeeth.compute(currentAge, overrides, visuals, showPermanent, showPrimary)
    }



    if (stage == -1) {
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.today_complaint), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComplaintCatalog.ITEMS.forEach { item ->
                        val on = item.id in complaintChips
                        FilterChip(selected = on, onClick = { complaintChips = if (on) complaintChips - item.id else complaintChips + item.id }, label = { Text(item.label(isArabic), fontSize = 13.sp) })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AoButton(text = stringResource(R.string.chair_skip), onClick = { pendingComplaint = ""; stage = 0 }, style = AoButtonStyle.Secondary, modifier = Modifier.weight(1f))
                    AoButton(
                        text = stringResource(R.string.chair_continue),
                        onClick = {
                            val text = ComplaintCatalog.formatChiefComplaint(complaintChips, "", isArabic)
                            pendingComplaint = text
                            onComplaintChipsUsed(complaintChips)
                            val merged = ((currentComplaint ?: "").split(" - ") + text.split(" - ")).map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(" - ").take(300)
                            if (merged.isNotBlank() && merged != (currentComplaint ?: "")) onSaveComplaint(merged)
                            stage = 0
                        },
                        enabled = complaintChips.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (stage == 0) {
        val sheetState = rememberModalBottomSheetState()
        AddFindingSheet(
            sheetState = sheetState,
            selection = selectionState,
            selectableTeeth = selectableTeeth,
            notation = notation,
            isArabic = isArabic,
            onDismissRequest = onDismiss,
            onSaveFindings = { requests ->
                val withComplaint = requests.map { r -> if (pendingComplaint.isBlank()) r else r.copy(note = listOfNotNull(pendingComplaint, r.note?.takeIf { it.isNotBlank() }).joinToString(" · ").take(500)) }
                chartViewModel.addFindings(member.clinicId, patient.id, withComplaint, member.uid)
                onShowSnackbarMessage(context.getString(R.string.finding_saved))
                val existingRct = rawFindings.filter { it.typeId == "existing_rct" && it.status == com.aoclinic.app.domain.model.FindingStatus.ACTIVE }.flatMap { it.teeth }.toSet()
                val suggestion = com.aoclinic.app.domain.model.TreatmentDefaults.suggestMain(requests, existingRct)
                suggestedFamilyId = suggestion?.familyId
                suggestedSelections = suggestion?.selections ?: emptyMap()
                stage = 1
            }
        )
    }

    if (stage == 1) {
        val sheetState = rememberModalBottomSheetState()
        AddToPlanSheet(
            sheetState = sheetState,
            selection = selectionState,
            selectableTeeth = selectableTeeth,
            existingPlanItems = planItems,
            findings = rawFindings,
            procedures = emptyList(),
            patientAgeYears = currentAge,
            notation = notation,
            isArabic = isArabic,
            priceRows = priceRows,
            onDismissRequest = onDismiss,
            onAddItems = {},
            initialFamilyId = suggestedFamilyId,
            initialSelections = suggestedSelections,
            isStartNow = true,
            onStartNow = { drafts ->
                val c = com.aoclinic.app.domain.model.TreatmentController(treatmentRepo, member.clinicId,
                    effectiveRole, member.uid, { java.util.UUID.randomUUID().toString() }, { System.currentTimeMillis() })
                val n = com.aoclinic.app.domain.model.TreatmentBatch.addAll(drafts) { c.addToPlan(patient.id, it, true) }
                onShowSnackbarMessage(com.aoclinic.app.domain.model.Bilingual("$n started", "تم بدء $n").forLocale(isArabic))
                onDismiss()
            },
            onAddOnly = { drafts ->
                val c = com.aoclinic.app.domain.model.TreatmentController(treatmentRepo, member.clinicId,
                    effectiveRole, member.uid, { java.util.UUID.randomUUID().toString() }, { System.currentTimeMillis() })
                val n = com.aoclinic.app.domain.model.TreatmentBatch.addAll(drafts) { c.addToPlan(patient.id, it, false) }
                onShowSnackbarMessage(com.aoclinic.app.domain.model.Bilingual("$n added", "تمت إضافة $n").forLocale(isArabic))
                onDismiss()
            },
            onContinueProcedure = {},
        )
    }


}
