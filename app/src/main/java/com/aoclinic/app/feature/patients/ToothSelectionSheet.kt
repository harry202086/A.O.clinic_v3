package com.aoclinic.app.feature.patients

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToothSelectionSheet(
    selectedTeeth: Set<Int>,
    selectedTypeId: String?,
    onSelectType: (String?) -> Unit,
    onSave: () -> Unit,
    onChooseProcedure: () -> Unit,
    onClose: () -> Unit,
    isArabic: Boolean,
    notation: ToothNotation,
    modifier: Modifier = Modifier
) {
    val titleStr = if (selectedTeeth.size == 1) {
        val fdi = selectedTeeth.first()
        val toothNo = ToothNumbering.display(fdi, notation)
        val toothLabelLong = ToothLabel.long(fdi, isArabic)
        stringResource(R.string.chair_selected_tooth_number, toothNo, toothLabelLong)
    } else {
        stringResource(R.string.chair_selected_teeth, selectedTeeth.size)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 380.dp),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        tonalElevation = 12.dp,
        shadowElevation = 12.dp,
        color = AoTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(AoTheme.colors.muted.copy(alpha = 0.4f))
                    .align(Alignment.CenterHorizontally)
            )

            // Title & X Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titleStr,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Clear Selection", tint = AoTheme.colors.muted)
                }
            }

            // 3 Diagnosis Sections
            FindingCatalog.DIAGNOSIS_GROUPS.forEach { (group, typeIds) ->
                val groupLabel = when (group) {
                    ClinicalGroup.PULPAL -> stringResource(R.string.group_pulpal)
                    ClinicalGroup.APICAL -> stringResource(R.string.group_apical)
                    ClinicalGroup.OTHER -> stringResource(R.string.group_other)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = groupLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.muted
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        typeIds.forEach { typeId ->
                            val fType = FindingCatalog.getType(typeId)
                            val label = fType?.name?.forLocale(isArabic) ?: typeId
                            val isSelected = selectedTypeId == typeId
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectType(if (isSelected) null else typeId) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Pinned Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AoButton(
                    text = stringResource(R.string.chair_save_diagnosis),
                    onClick = onSave,
                    enabled = selectedTypeId != null,
                    modifier = Modifier.weight(1f)
                )
                AoButton(
                    text = stringResource(R.string.chair_choose_procedure),
                    onClick = onChooseProcedure,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
