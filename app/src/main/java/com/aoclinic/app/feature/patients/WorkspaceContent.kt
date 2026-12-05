package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.core.ui.components.*
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*

enum class WorkspaceSection { DETAILS, NOTES, PRICE }

fun workspaceSections(role: ClinicRole): List<WorkspaceSection> =
    if (role == ClinicRole.OWNER) listOf(WorkspaceSection.DETAILS, WorkspaceSection.NOTES, WorkspaceSection.PRICE)
    else listOf(WorkspaceSection.DETAILS, WorkspaceSection.NOTES)

fun WorkspaceSection.label(en: Boolean): String = when (this) {
    WorkspaceSection.DETAILS -> if (en) "Details" else "التفاصيل"
    WorkspaceSection.NOTES -> if (en) "Notes" else "الملاحظات"
    WorkspaceSection.PRICE -> if (en) "Price" else "الحساب"
}

@Composable
fun WorkspaceContent(
    row: TreatmentRow, isArabic: Boolean, role: ClinicRole, notation: ToothNotation,
    onClose: () -> Unit,
    content: @Composable (WorkspaceSection) -> Unit
) {
    val t = row.treatment
    fun l(en: String, ar: String) = Bilingual(en, ar).forLocale(isArabic)
    var section by remember(t.id) { mutableStateOf(WorkspaceSection.DETAILS) }
    val tone = when (t.status) {
        TreatmentStatus.IN_PROGRESS -> AoPillTone.Info
        TreatmentStatus.DONE -> AoPillTone.Success
        TreatmentStatus.CANCELLED -> AoPillTone.Warning
        else -> AoPillTone.Neutral
    }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(TreatmentLabels.family(t.familyId, isArabic), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                Text(t.teeth.joinToString(", ") { ToothNumbering.display(it, notation) }, fontSize = 12.sp, color = AoTheme.colors.muted)
            }
            AoPill(TreatmentLabels.status(t.status, isArabic), tone = tone)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            workspaceSections(role).forEach { s ->
                AoButton(s.label(!isArabic), { section = s }, Modifier.weight(1f), if (section == s) AoButtonStyle.Primary else AoButtonStyle.Secondary)
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { content(section) }
        AoButton(l("Close", "إغلاق"), onClose, Modifier.fillMaxWidth(), AoButtonStyle.Text)
    }
}
