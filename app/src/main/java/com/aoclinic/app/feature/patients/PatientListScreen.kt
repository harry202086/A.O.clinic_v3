package com.aoclinic.app.feature.patients

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.PatientAvatar
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PatientStatus
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientListScreen(
    member: ClinicMember,
    onNavigateToAddPatient: (initialQuery: String?) -> Unit,
    onPatientClick: (Patient) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PatientListViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Title and Live Counter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.patients_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                AoPill(
                    text = stringResource(R.string.patients_count, state.filteredPatients.size),
                    tone = AoPillTone.Info
                )
            }

            // Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_patients_placeholder),
                        fontSize = 14.sp,
                        color = AoTheme.colors.muted.copy(alpha = 0.7f)
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = android.R.drawable.ic_menu_search),
                        contentDescription = null,
                        tint = AoTheme.colors.muted
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = null,
                                tint = AoTheme.colors.muted
                            )
                        }
                    }
                },
                singleLine = true,
                shape = AoTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AoTheme.colors.surface,
                    unfocusedContainerColor = AoTheme.colors.surface,
                    focusedBorderColor = AoTheme.colors.primary,
                    unfocusedBorderColor = AoTheme.colors.outline,
                    focusedTextColor = AoTheme.colors.ink,
                    unfocusedTextColor = AoTheme.colors.ink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Chips Row with Filter Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Filter icon button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!state.filterSheetState.isDefault) AoTheme.colors.tealTint else AoTheme.colors.surface)
                        .clickable { viewModel.openFilterSheet() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = stringResource(R.string.filter_button),
                            tint = if (!state.filterSheetState.isDefault) AoTheme.colors.primary else AoTheme.colors.muted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.filter_button),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (!state.filterSheetState.isDefault) AoTheme.colors.primary else AoTheme.colors.muted
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Scrollable Quick Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    item {
                        QuickFilterChipItem(
                            label = stringResource(R.string.filter_chip_all),
                            isSelected = state.activeQuickChip == QuickFilterChip.ALL,
                            onClick = { viewModel.onQuickChipSelected(QuickFilterChip.ALL) }
                        )
                    }
                    item {
                        QuickFilterChipItem(
                            label = stringResource(R.string.filter_chip_new),
                            isSelected = state.activeQuickChip == QuickFilterChip.NEW_30D,
                            onClick = { viewModel.onQuickChipSelected(QuickFilterChip.NEW_30D) }
                        )
                    }
                    item {
                        QuickFilterChipItem(
                            label = stringResource(R.string.filter_chip_children),
                            isSelected = state.activeQuickChip == QuickFilterChip.CHILDREN,
                            onClick = { viewModel.onQuickChipSelected(QuickFilterChip.CHILDREN) }
                        )
                    }
                    item {
                        QuickFilterChipItem(
                            label = stringResource(R.string.filter_chip_archived),
                            isSelected = state.activeQuickChip == QuickFilterChip.ARCHIVED,
                            onClick = { viewModel.onQuickChipSelected(QuickFilterChip.ARCHIVED) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Content: List or Empty State or Loading
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AoTheme.colors.primary)
                }
            } else if (state.filteredPatients.isEmpty()) {
                EmptyPatientsView(
                    searchQuery = state.searchQuery,
                    onRegisterClick = { onNavigateToAddPatient(state.searchQuery) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.groupedPatients.forEach { (groupKey, groupPatients) ->
                        item(key = "header_$groupKey") {
                            val groupLabel = when (groupKey) {
                                "group_today" -> stringResource(R.string.group_today)
                                "group_yesterday" -> stringResource(R.string.group_yesterday)
                                "group_this_week" -> stringResource(R.string.group_this_week)
                                "group_this_month" -> stringResource(R.string.group_this_month)
                                else -> stringResource(R.string.group_older)
                            }
                            Text(
                                text = groupLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.muted,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }

                        items(groupPatients, key = { it.id }) { patient ->
                            PatientRowItem(
                                patient = patient,
                                onClick = { onPatientClick(patient) }
                            )
                        }
                    }
                    // Bottom space so FAB doesn't obscure last item
                    item {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }

        // Floating Action Button for Registration
        FloatingActionButton(
            onClick = { onNavigateToAddPatient(null) },
            containerColor = AoTheme.colors.primary,
            contentColor = AoTheme.colors.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.new_patient)
            )
        }
    }

    // Modal Bottom Sheet for Filters
    if (state.isFilterSheetVisible) {
        FilterBottomSheet(
            state = state.filterSheetState,
            matchCount = viewModel.countMatching(state.filterSheetState),
            onGenderSelected = viewModel::updateSheetGender,
            onAgeGroupSelected = viewModel::updateSheetAgeGroup,
            onStatusSelected = viewModel::updateSheetStatus,
            onClear = viewModel::clearFilters,
            onDismiss = viewModel::closeFilterSheet
        )
    }
}

@Composable
private fun QuickFilterChipItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isSelected) AoTheme.colors.primary else AoTheme.colors.surface
    val textColor = if (isSelected) AoTheme.colors.onPrimary else AoTheme.colors.muted
    val fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal

    Box(
        modifier = Modifier
            .clip(AoTheme.shapes.chip)
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = fontWeight,
            color = textColor
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PatientRowItem(
    patient: Patient,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showContextMenu by remember { mutableStateOf(false) }

    val genderStr = if (patient.gender == PatientGender.MALE) {
        stringResource(R.string.patient_gender_male)
    } else {
        stringResource(R.string.patient_gender_female)
    }
    val currentAge = patient.currentAgeYears()
    val ageStr = if (patient.shouldShowAgeMonths()) {
        stringResource(R.string.age_years_months_text, currentAge, patient.ageMonths ?: 0)
    } else {
        stringResource(R.string.age_years_text, currentAge)
    }

    AoCard(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showContextMenu = true }
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar with shape + color
                PatientAvatar(
                    gender = patient.gender,
                    ageYears = currentAge,
                    size = 52.dp
                )

                Spacer(modifier = Modifier.width(14.dp))

                // Patient Info (Name, Age & Gender by text, Phone)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = patient.fullName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "$genderStr • $ageStr",
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = patient.phone,
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                }

                // File Code (or Code pending)
                val code = patient.fileCode
                if (code != null) {
                    AoPill(
                        text = code,
                        tone = AoPillTone.Info
                    )
                } else {
                    AoPill(
                        text = stringResource(R.string.code_pending),
                        tone = AoPillTone.Warning
                    )
                }
            }

            // Long Press Context Menu: Call or WhatsApp
            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_call)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = AoTheme.colors.primary
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${patient.phone}"))
                        context.startActivity(intent)
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_whatsapp)) },
                    onClick = {
                        showContextMenu = false
                        val cleanPhone = patient.phone.replace("+", "").replace(" ", "")
                        val formattedPhone = if (cleanPhone.startsWith("0")) "2" + cleanPhone else if (cleanPhone.startsWith("20")) cleanPhone else "20$cleanPhone"
                        val whatsappUrl = "https://wa.me/$formattedPhone"
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))
                        context.startActivity(intent)
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyPatientsView(
    searchQuery: String,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AoTheme.colors.tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = android.R.drawable.ic_menu_search),
                contentDescription = null,
                tint = AoTheme.colors.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.empty_patients_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(6.dp))
        val body = if (searchQuery.isNotBlank()) {
            stringResource(R.string.empty_patients_search_body, searchQuery)
        } else ""
        if (body.isNotBlank()) {
            Text(
                text = body,
                fontSize = 13.sp,
                color = AoTheme.colors.muted
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (searchQuery.isNotBlank()) {
            AoButton(
                text = stringResource(R.string.register_patient_with_query, searchQuery),
                onClick = onRegisterClick
            )
        } else {
            AoButton(
                text = stringResource(R.string.new_patient),
                onClick = onRegisterClick
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    state: FilterSheetState,
    matchCount: Int,
    onGenderSelected: (PatientGender?) -> Unit,
    onAgeGroupSelected: (AgeFilterGroup) -> Unit,
    onStatusSelected: (PatientStatus?) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AoTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header: Title and Clear Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.filter_sheet_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                TextButton(onClick = onClear) {
                    Text(
                        text = stringResource(R.string.filter_clear),
                        color = AoTheme.colors.danger,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Gender Group
            Text(
                text = stringResource(R.string.filter_section_gender),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.muted
            )
            Spacer(modifier = Modifier.height(8.dp))
            AoSegmentedControl(
                options = listOf(
                    SegmentedOption(null, stringResource(R.string.filter_chip_all)),
                    SegmentedOption(PatientGender.MALE, stringResource(R.string.patient_gender_male)),
                    SegmentedOption(PatientGender.FEMALE, stringResource(R.string.patient_gender_female))
                ),
                selectedOption = state.selectedGender,
                onOptionSelected = onGenderSelected
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Age Group
            Text(
                text = stringResource(R.string.filter_section_age),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.muted
            )
            Spacer(modifier = Modifier.height(8.dp))
            AoSegmentedControl(
                options = listOf(
                    SegmentedOption(AgeFilterGroup.ALL, stringResource(R.string.filter_age_all)),
                    SegmentedOption(AgeFilterGroup.CHILDREN_ONLY, stringResource(R.string.filter_age_children)),
                    SegmentedOption(AgeFilterGroup.ADULTS_ONLY, stringResource(R.string.filter_age_adults))
                ),
                selectedOption = state.selectedAgeGroup,
                onOptionSelected = onAgeGroupSelected
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Status Group
            Text(
                text = stringResource(R.string.filter_section_status),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.muted
            )
            Spacer(modifier = Modifier.height(8.dp))
            AoSegmentedControl(
                options = listOf(
                    SegmentedOption(null, stringResource(R.string.filter_chip_all)),
                    SegmentedOption(PatientStatus.ACTIVE, stringResource(R.string.filter_status_active)),
                    SegmentedOption(PatientStatus.ARCHIVED, stringResource(R.string.filter_status_archived))
                ),
                selectedOption = state.selectedStatus,
                onOptionSelected = onStatusSelected
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Live Match Count Button
            AoButton(
                text = stringResource(R.string.filter_apply, matchCount),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
