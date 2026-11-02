package com.aoclinic.app.feature.patients

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.components.PatientAvatar
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.FamilyRole
import com.aoclinic.app.domain.model.Patient
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.repository.DuplicateCheckResult
import com.aoclinic.app.domain.repository.PatientAddResult
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AddPatientScreen(
    member: ClinicMember,
    initialQuery: String? = null,
    onNavigateBack: () -> Unit,
    onNavigateToPatientCenter: (String) -> Unit = {},
    onPatientSaved: (PatientAddResult) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddPatientViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val fullNameFocusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(initialQuery) {
        viewModel.prefillName(initialQuery)
        fullNameFocusRequester.requestFocus()
    }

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

        // Single Scrolling Form Container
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

            PatientFormFields(
                fullName = state.fullName,
                onFullNameChange = viewModel::onFullNameChange,
                nameWarning = state.nameWarning,
                gender = state.gender,
                onGenderChange = viewModel::onGenderChange,
                ageYearsText = state.ageYearsText,
                onAgeYearsChange = viewModel::onAgeYearsChange,
                showMonthsField = state.showMonthsField,
                ageMonthsText = state.ageMonthsText,
                onAgeMonthsChange = viewModel::onAgeMonthsChange,
                phone = state.phone,
                onPhoneChange = viewModel::onPhoneChange,
                phoneOwner = state.phoneOwner,
                onPhoneOwnerChange = viewModel::onPhoneOwnerChange,
                showChildPhoneOwnerHint = state.showChildPhoneOwnerHint,
                duplicateWarningContent = {
                    Box(modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester)) {
                        DuplicateSection(
                            state = state,
                            viewModel = viewModel,
                            onNavigateToPatientCenter = onNavigateToPatientCenter
                        )
                    }
                },
                phone2 = state.phone2,
                onPhone2Change = viewModel::onPhone2Change,
                address = state.address,
                onAddressChange = viewModel::onAddressChange,
                addressSuggestions = state.addressSuggestions,
                onAddressSuggestionSelected = viewModel::onAddressSuggestionSelected,
                source = state.source,
                onSourceChange = viewModel::onSourceChange,
                notes = state.notes,
                onNotesChange = viewModel::onNotesChange,
                fullNameFocusRequester = fullNameFocusRequester,
                onDoneAction = {
                    coroutineScope.launch {
                        scrollState.animateScrollTo(scrollState.maxValue)
                    }
                }
            )

            if (state.errorResId != null) {
                Text(
                    text = stringResource(state.errorResId!!),
                    color = AoTheme.colors.danger,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Save Button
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
private fun DuplicateSection(
    state: AddPatientUiState,
    viewModel: AddPatientViewModel,
    onNavigateToPatientCenter: (String) -> Unit
) {
    if (state.pendingFamilyLink != null) {
        val roleLabel = familyRoleLabel(state.pendingFamilyLink.newPatientRole)
        val linkedText = stringResource(
            R.string.dup_family_linked,
            roleLabel,
            state.linkedCandidateName ?: ""
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AoTheme.colors.tealTint)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AoPill(text = linkedText, tone = AoPillTone.Success)
            IconButton(
                onClick = { viewModel.clearFamilyLink() },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = AoTheme.colors.ink,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        return
    }

    when (val dup = state.duplicateWarning) {
        is DuplicateCheckResult.Checking -> {
            DuplicateWarningSimpleCard(
                message = stringResource(R.string.duplicate_checking),
                isCritical = false
            )
        }
        is DuplicateCheckResult.SamePatient -> {
            CandidateCardsList(
                candidates = dup.candidates,
                resultType = dup,
                viewModel = viewModel,
                onNavigateToPatientCenter = onNavigateToPatientCenter
            )
        }
        is DuplicateCheckResult.FamilyCandidate -> {
            CandidateCardsList(
                candidates = dup.candidates,
                resultType = dup,
                viewModel = viewModel,
                onNavigateToPatientCenter = onNavigateToPatientCenter
            )
        }
        is DuplicateCheckResult.SimilarName -> {
            CandidateCardsList(
                candidates = dup.candidates,
                resultType = dup,
                viewModel = viewModel,
                onNavigateToPatientCenter = onNavigateToPatientCenter
            )
        }
        DuplicateCheckResult.None -> { /* no warning */ }
    }
}

@Composable
private fun CandidateCardsList(
    candidates: List<Patient>,
    resultType: DuplicateCheckResult,
    viewModel: AddPatientViewModel,
    onNavigateToPatientCenter: (String) -> Unit
) {
    var expandedCandidateId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        candidates.forEach { candidate ->
            CandidateCard(
                candidate = candidate,
                resultType = resultType,
                isExpanded = expandedCandidateId == candidate.id,
                onExpandChange = { expandedCandidateId = if (it) candidate.id else null },
                onOpenFile = { onNavigateToPatientCenter(candidate.id) },
                onDifferentPerson = { viewModel.dismissCandidate(candidate.id) },
                onRoleSelected = { role ->
                    viewModel.onFamilyRoleSelected(candidate, role)
                    expandedCandidateId = null
                }
            )
        }
    }
}

@Composable
private fun CandidateCard(
    candidate: Patient,
    resultType: DuplicateCheckResult,
    isExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onOpenFile: () -> Unit,
    onDifferentPerson: () -> Unit,
    onRoleSelected: (FamilyRole) -> Unit
) {
    val isCritical = resultType is DuplicateCheckResult.SamePatient
    val bgColor = if (isCritical) AoTheme.colors.dangerContainer else AoTheme.colors.warningContainer

    AoCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PatientAvatar(
                    gender = candidate.gender,
                    ageYears = candidate.currentAgeYears(),
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = candidate.fullName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val ageText = "${candidate.currentAgeYears()} ${stringResource(R.string.patient_age_years_placeholder)}"
                    val codeText = candidate.fileCode ?: stringResource(R.string.code_pending)
                    Text(
                        text = "$ageText • $codeText",
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                }
            }

            if (resultType is DuplicateCheckResult.SamePatient || resultType is DuplicateCheckResult.SimilarName) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AoButton(
                        text = stringResource(R.string.dup_open_file),
                        onClick = onOpenFile,
                        style = AoButtonStyle.Primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDifferentPerson) {
                        Text(
                            text = stringResource(R.string.dup_different_person),
                            color = AoTheme.colors.ink,
                            fontSize = 13.sp
                        )
                    }
                }
            } else if (resultType is DuplicateCheckResult.FamilyCandidate) {
                if (!isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AoButton(
                            text = stringResource(R.string.dup_family_member),
                            onClick = { onExpandChange(true) },
                            style = AoButtonStyle.Primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDifferentPerson) {
                            Text(
                                text = stringResource(R.string.dup_different_person),
                                color = AoTheme.colors.ink,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dup_relation_question, candidate.fullName),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )

                        val roles = listOf(
                            FamilyRole.SON,
                            FamilyRole.DAUGHTER,
                            FamilyRole.HUSBAND,
                            FamilyRole.WIFE,
                            FamilyRole.BROTHER,
                            FamilyRole.SISTER,
                            FamilyRole.FATHER,
                            FamilyRole.MOTHER,
                            FamilyRole.OTHER
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            roles.forEach { role ->
                                Box(
                                    modifier = Modifier
                                        .clip(AoTheme.shapes.chip)
                                        .background(AoTheme.colors.surface)
                                        .clickable { onRoleSelected(role) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = familyRoleLabel(role),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AoTheme.colors.ink
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onExpandChange(false) }) {
                                Text(
                                    text = stringResource(R.string.patient_cancel),
                                    color = AoTheme.colors.muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateWarningSimpleCard(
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

@Composable
fun familyRoleLabel(role: FamilyRole): String {
    return when (role) {
        FamilyRole.FATHER -> stringResource(R.string.family_role_father)
        FamilyRole.MOTHER -> stringResource(R.string.family_role_mother)
        FamilyRole.SON -> stringResource(R.string.family_role_son)
        FamilyRole.DAUGHTER -> stringResource(R.string.family_role_daughter)
        FamilyRole.HUSBAND -> stringResource(R.string.family_role_husband)
        FamilyRole.WIFE -> stringResource(R.string.family_role_wife)
        FamilyRole.BROTHER -> stringResource(R.string.family_role_brother)
        FamilyRole.SISTER -> stringResource(R.string.family_role_sister)
        FamilyRole.OTHER -> stringResource(R.string.family_role_other)
    }
}
