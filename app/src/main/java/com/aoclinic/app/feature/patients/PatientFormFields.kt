package com.aoclinic.app.feature.patients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoLabelStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.PatientGender
import com.aoclinic.app.domain.model.PhoneOwner

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientFormFields(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    nameWarning: Boolean,
    gender: PatientGender,
    onGenderChange: (PatientGender) -> Unit,
    ageYearsText: String,
    onAgeYearsChange: (String) -> Unit,
    showMonthsField: Boolean,
    ageMonthsText: String,
    onAgeMonthsChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    phoneOwner: PhoneOwner,
    onPhoneOwnerChange: (PhoneOwner, Boolean) -> Unit,
    showChildPhoneOwnerHint: Boolean,
    duplicateWarningContent: (@Composable () -> Unit)? = null,
    phone2: String,
    onPhone2Change: (String) -> Unit,
    address: String,
    onAddressChange: (String) -> Unit,
    addressSuggestions: List<String>,
    onAddressSuggestionSelected: (String) -> Unit,
    source: String,
    onSourceChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    fullNameFocusRequester: FocusRequester? = null,
    onDoneAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Full Name (Required)
        AoTextField(
            label = stringResource(R.string.patient_full_name) + " *",
            value = fullName,
            onValueChange = onFullNameChange,
            placeholder = stringResource(R.string.patient_name_placeholder),
            supportingText = if (nameWarning) stringResource(R.string.patient_name_warning) else null,
            isError = false,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            modifier = if (fullNameFocusRequester != null) Modifier.focusRequester(fullNameFocusRequester) else Modifier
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
                selectedOption = gender,
                onOptionSelected = onGenderChange
            )
        }

        // 3. Age (Required) - Years + optional Months if < 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AoTextField(
                label = stringResource(R.string.patient_age) + " *",
                value = ageYearsText,
                onValueChange = onAgeYearsChange,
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

            if (showMonthsField) {
                AoTextField(
                    label = stringResource(R.string.patient_age_months_placeholder),
                    value = ageMonthsText,
                    onValueChange = onAgeMonthsChange,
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
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AoTextField(
                    label = stringResource(R.string.patient_phone) + " *",
                    value = phone,
                    onValueChange = onPhoneChange,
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
                        val currentLabel = ownerOptions.firstOrNull { it.first == phoneOwner }?.second ?: ""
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
                            ownerOptions.forEach { (ownerOption, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        onPhoneOwnerChange(ownerOption, true)
                                        ownerMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Smart Phone Owner Hint for Children
            if (showChildPhoneOwnerHint) {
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
                        onClick = { onPhoneOwnerChange(PhoneOwner.FATHER, true) }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    QuickOwnerChip(
                        label = stringResource(R.string.phone_owner_mother),
                        onClick = { onPhoneOwnerChange(PhoneOwner.MOTHER, true) }
                    )
                }
            }
        }

        // Duplicate warning card slot (if provided)
        if (duplicateWarningContent != null) {
            duplicateWarningContent()
        }

        // 5. Optional second phone
        AoTextField(
            label = stringResource(R.string.patient_phone2),
            value = phone2,
            onValueChange = onPhone2Change,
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
                value = address,
                onValueChange = onAddressChange,
                placeholder = stringResource(R.string.patient_address_placeholder),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            if (addressSuggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    addressSuggestions.forEach { suggestion ->
                        AddressSuggestionChip(
                            text = suggestion,
                            onClick = { onAddressSuggestionSelected(suggestion) }
                        )
                    }
                }
            }
        }

        // 7. Referral Source (Optional)
        AoTextField(
            label = stringResource(R.string.patient_source),
            value = source,
            onValueChange = onSourceChange,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    onDoneAction?.invoke()
                }
            )
        )

        // 8. Administrative Notes (Optional)
        AoTextField(
            label = stringResource(R.string.patient_notes),
            value = notes,
            onValueChange = onNotesChange,
            singleLine = false,
            modifier = Modifier.height(84.dp)
        )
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
