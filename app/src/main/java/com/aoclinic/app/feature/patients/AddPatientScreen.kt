package com.aoclinic.app.feature.patients

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.components.PatientAvatar
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoLabelStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PhoneOwner
import com.aoclinic.app.domain.repository.DuplicateCheckResult
import com.aoclinic.app.domain.repository.PatientAddResult
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun AddPatientScreen(
    member: ClinicMember,
    initialQuery: String? = null,
    onNavigateBack: () -> Unit,
    onPatientSaved: (PatientAddResult) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddPatientViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val fullNameFocusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(initialQuery) {
        viewModel.prefillName(initialQuery)
        fullNameFocusRequester.requestFocus()
    }

    // Auto-scroll duplicate warning card into view without shifting keyboard focus
    val firstCandidateId = when (val dup = state.duplicateWarning) {
        is DuplicateCheckResult.SamePatient -> dup.candidates.firstOrNull()?.id
        is DuplicateCheckResult.FamilyCandidate -> dup.candidates.firstOrNull()?.id
        is DuplicateCheckResult.SimilarName -> dup.candidates.firstOrNull()?.id
        else -> null
    }

    LaunchedEffect(firstCandidateId) {
        if (firstCandidateId != null) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = AoTheme.colors.ink
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.add_patient_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
        }

        // Single Scrolling Form Container with IME Padding so fields & Save button scroll above keyboard
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Avatar Preview Card
            AoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val age = state.ageYears ?: 25
                    PatientAvatar(
                        gender = state.gender,
                        ageYears = age,
                        size = 72.dp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = if (state.fullName.isNotBlank()) state.fullName else stringResource(R.string.patient_full_name),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.fullName.isNotBlank()) AoTheme.colors.ink else AoTheme.colors.muted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val genderStr = if (state.gender == PatientGender.MALE) {
                            stringResource(R.string.patient_gender_male)
                        } else {
                            stringResource(R.string.patient_gender_female)
                        }
                        val ageGroupStr = when (state.isChild) {
                            true -> stringResource(R.string.patient_age_group_child)
                            false -> stringResource(R.string.patient_age_group_adult)
                            null -> null
                        }
                        val ageStr = if (state.ageYears != null) {
                            "${state.ageYears} ${stringResource(R.string.patient_age_years_placeholder)}"
                        } else null

                        val subtitleText = listOfNotNull(genderStr, ageGroupStr, ageStr).joinToString(" • ")
                        Text(
                            text = subtitleText,
                            fontSize = 13.sp,
                            color = AoTheme.colors.muted
                        )
                    }
                }
            }

            // 1. Full Name (Required)
            AoTextField(
                label = stringResource(R.string.patient_full_name) + " *",
                value = state.fullName,
                onValueChange = viewModel::onFullNameChange,
                placeholder = stringResource(R.string.patient_name_placeholder),
                supportingText = if (state.nameWarning) stringResource(R.string.patient_name_warning) else null,
                isError = false,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                modifier = Modifier.focusRequester(fullNameFocusRequester)
            )

            // 2. Gender (Required)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.patient_gender) + " *",
                    style = AoLabelStyle,
                    color = AoTheme.colors.muted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                AoSegmentedControl(
                    options = listOf(
                        SegmentedOption(PatientGender.MALE, stringResource(R.string.patient_gender_male)),
                        SegmentedOption(PatientGender.FEMALE, stringResource(R.string.patient_gender_female))
                    ),
                    selectedOption = state.gender,
                    onOptionSelected = viewModel::onGenderChange
                )
            }

            // 3. Age (Required) - Years + optional Months if < 3
            // Note: Uses KeyboardType.Number for numeric input with ImeAction.Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AoTextField(
                    label = stringResource(R.string.patient_age) + " *",
                    value = state.ageYearsText,
                    onValueChange = viewModel::onAgeYearsChange,
                    placeholder = stringResource(R.string.patient_age_years_placeholder),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    modifier = Modifier.weight(1f)
                )

                if (state.showMonthsField) {
                    AoTextField(
                        label = stringResource(R.string.patient_age_months_placeholder),
                        value = state.ageMonthsText,
                        onValueChange = viewModel::onAgeMonthsChange,
                        placeholder = "0-11",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Phone & Phone Owner (Required)
            // Note: Uses KeyboardType.Phone so soft keyboards display standard phone pad with ImeAction.Next
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AoTextField(
                        label = stringResource(R.string.patient_phone) + " *",
                        value = state.phone,
                        onValueChange = viewModel::onPhoneChange,
                        placeholder = stringResource(R.string.patient_phone_placeholder),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.weight(1.3f)
                    )

                    // Phone owner dropdown
                    var ownerMenuExpanded by remember { mutableStateOf(false) }
                    val ownerOptions = listOf(
                        PhoneOwner.PATIENT to stringResource(R.string.phone_owner_patient),
                        PhoneOwner.FATHER to stringResource(R.string.phone_owner_father),
                        PhoneOwner.MOTHER to stringResource(R.string.phone_owner_mother),
                        PhoneOwner.SPOUSE to stringResource(R.string.phone_owner_spouse),
                        PhoneOwner.OTHER to stringResource(R.string.phone_owner_other)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.patient_phone_owner),
                            style = AoLabelStyle,
                            color = AoTheme.colors.muted,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        ExposedDropdownMenuBox(
                            expanded = ownerMenuExpanded,
                            onExpandedChange = { ownerMenuExpanded = !ownerMenuExpanded }
                        ) {
                            val currentLabel = ownerOptions.firstOrNull { it.first == state.phoneOwner }?.second ?: ""
                            OutlinedTextField(
                                value = currentLabel,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ownerMenuExpanded) },
                                shape = AoTheme.shapes.input,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AoTheme.colors.surface2,
                                    unfocusedContainerColor = AoTheme.colors.surface2,
                                    focusedBorderColor = AoTheme.colors.primary,
                                    unfocusedBorderColor = AoTheme.colors.outline,
                                    focusedTextColor = AoTheme.colors.ink,
                                    unfocusedTextColor = AoTheme.colors.ink
                                ),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .height(52.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = ownerMenuExpanded,
                                onDismissRequest = { ownerMenuExpanded = false }
                            ) {
                                ownerOptions.forEach { (owner, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            viewModel.onPhoneOwnerChange(owner, fromUserAction = true)
                                            ownerMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Smart Phone Owner Hint for Children
                if (state.showChildPhoneOwnerHint) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.phone_owner_hint_child),
                            fontSize = 12.sp,
                            color = AoTheme.colors.muted
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        QuickOwnerChip(
                            label = stringResource(R.string.phone_owner_father),
                            onClick = { viewModel.onPhoneOwnerChange(PhoneOwner.FATHER, fromUserAction = true) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        QuickOwnerChip(
                            label = stringResource(R.string.phone_owner_mother),
                            onClick = { viewModel.onPhoneOwnerChange(PhoneOwner.MOTHER, fromUserAction = true) }
                        )
                    }
                }
            }

            // Duplicate Warning Card positioned directly BELOW Phone / Phone-Owner row (ABOVE Second Phone)
            Box(modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester)) {
                when (val dup = state.duplicateWarning) {
                    is DuplicateCheckResult.Checking -> {
                        DuplicateWarningCard(
                            message = stringResource(R.string.duplicate_checking),
                            isCritical = false
                        )
                    }
                    is DuplicateCheckResult.SamePatient -> {
                        val names = dup.candidates.joinToString(", ") { it.fullName }
                        DuplicateWarningCard(
                            message = stringResource(R.string.dup_warning_same, names),
                            isCritical = true
                        )
                    }
                    is DuplicateCheckResult.FamilyCandidate -> {
                        val names = dup.candidates.joinToString(", ") { it.fullName }
                        DuplicateWarningCard(
                            message = stringResource(R.string.dup_warning_family, names),
                            isCritical = false
                        )
                    }
                    is DuplicateCheckResult.SimilarName -> {
                        val names = dup.candidates.joinToString(", ") { it.fullName }
                        DuplicateWarningCard(
                            message = stringResource(R.string.dup_warning_name, names),
                            isCritical = false
                        )
                    }
                    DuplicateCheckResult.None -> { /* no warning */ }
                }
            }

            // 5. Optional second phone
            AoTextField(
                label = stringResource(R.string.patient_phone2),
                value = state.phone2,
                onValueChange = viewModel::onPhone2Change,
                placeholder = stringResource(R.string.patient_phone_placeholder),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            // 6. Address (Required) with Suggestions
            Column(modifier = Modifier.fillMaxWidth()) {
                AoTextField(
                    label = stringResource(R.string.patient_address) + " *",
                    value = state.address,
                    onValueChange = viewModel::onAddressChange,
                    placeholder = stringResource(R.string.patient_address_placeholder),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                if (state.addressSuggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.addressSuggestions.forEach { suggestion ->
                            AddressSuggestionChip(
                                text = suggestion,
                                onClick = { viewModel.onAddressSuggestionSelected(suggestion) }
                            )
                        }
                    }
                }
            }

            // 7. Referral Source (Optional)
            AoTextField(
                label = stringResource(R.string.patient_source),
                value = state.source,
                onValueChange = viewModel::onSourceChange,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        coroutineScope.launch {
                            scrollState.animateScrollTo(scrollState.maxValue)
                        }
                    }
                )
            )

            // 8. Administrative Notes (Optional)
            AoTextField(
                label = stringResource(R.string.patient_notes),
                value = state.notes,
                onValueChange = viewModel::onNotesChange,
                singleLine = false,
                modifier = Modifier.height(84.dp)
            )

            if (state.errorResId != null) {
                Text(
                    text = stringResource(state.errorResId!!),
                    color = AoTheme.colors.danger,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Save Button at the end of the scrolling form
            AoButton(
                text = stringResource(R.string.patient_save),
                onClick = {
                    viewModel.savePatient(
                        clinicId = member.clinicId,
                        createdByUid = member.uid,
                        onSuccess = onPatientSaved
                    )
                },
                enabled = state.canSave,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickOwnerChip(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AoTheme.colors.tealTint)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = AoTheme.colors.primary
        )
    }
}

@Composable
private fun AddressSuggestionChip(
    text: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(AoTheme.shapes.chip)
            .background(AoTheme.colors.surface2)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = AoTheme.colors.ink
        )
    }
}

@Composable
private fun DuplicateWarningCard(
    message: String,
    isCritical: Boolean
) {
    val bgColor = if (isCritical) AoTheme.colors.dangerContainer else AoTheme.colors.warningContainer
    val contentColor = if (isCritical) AoTheme.colors.danger else AoTheme.colors.warning

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = message,
            fontSize = 13.sp,
            color = contentColor
        )
    }
}
