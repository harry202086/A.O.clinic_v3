package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.FindingCatalog
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.Suggestion
import com.aoclinic.app.domain.model.SuggestedOption
import com.aoclinic.app.domain.model.ToothNotation
import com.aoclinic.app.domain.model.ToothNumbering

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextStepSheet(
    sheetState: SheetState,
    suggestions: List<Suggestion>,
    notation: ToothNotation,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onStartNow: (suggestion: Suggestion, selectedOption: SuggestedOption, manualPrice: Double?, manualPriceReason: String?) -> Unit,
    onAddToPlan: (suggestion: Suggestion, selectedOption: SuggestedOption, manualPrice: Double?, manualPriceReason: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var dismissedMap by remember { mutableStateOf(emptySet<String>()) }
    val visibleSuggestions = suggestions.filter { it.key !in dismissedMap }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier.imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.next_step_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                AoButton(
                    text = stringResource(R.string.next_step_close),
                    onClick = onDismissRequest,
                    style = AoButtonStyle.Secondary
                )
            }

            if (visibleSuggestions.isEmpty()) {
                Text(text = "No next steps.", fontSize = 13.sp, color = AoTheme.colors.muted)
            } else {
                visibleSuggestions.forEach { suggestion ->
                    val options = listOf(suggestion.primary) + suggestion.alternatives
                    var selectedOptionIndex by remember(suggestion.key) { mutableStateOf(0) }
                    val currentOption = options.getOrNull(selectedOptionIndex) ?: suggestion.primary

                    var manualPriceStr by remember(suggestion.key, selectedOptionIndex) { mutableStateOf("") }
                    var manualReasonStr by remember(suggestion.key, selectedOptionIndex) { mutableStateOf("") }

                    val manualPrice = manualPriceStr.toDoubleOrNull()
                    val toothLabel = suggestion.toothLabelTeeth.joinToString(", ") { ToothNumbering.display(it, notation) }
                    val findingName = FindingCatalog.getType(suggestion.findingTypeId)?.name?.forLocale(isArabic) ?: suggestion.findingTypeId

                    AoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "$toothLabel · $findingName",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.ink
                            )

                            options.forEachIndexed { idx, opt ->
                                val isOptSelected = idx == selectedOptionIndex
                                val family = PriceCatalog.familyById(opt.familyId)
                                val famName = family?.name?.forLocale(isArabic) ?: opt.familyId
                                val selValues = opt.selections.values.filter { it.isNotBlank() }
                                val dimText = if (selValues.isNotEmpty()) " (${selValues.joinToString(", ")})" else ""

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedOptionIndex = idx }
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        RadioButton(selected = isOptSelected, onClick = { selectedOptionIndex = idx })
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = "$famName$dimText", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = manualPriceStr,
                                onValueChange = { manualPriceStr = it },
                                placeholder = { Text("Manual price (EGP) if no list price") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (manualPrice != null && manualPrice > 0.0) {
                                OutlinedTextField(
                                    value = manualReasonStr,
                                    onValueChange = { manualReasonStr = it },
                                    placeholder = { Text("Reason for manual price (required)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AoButton(
                                    text = stringResource(R.string.next_step_start_now),
                                    onClick = {
                                        onStartNow(
                                            suggestion,
                                            currentOption,
                                            manualPrice,
                                            manualReasonStr.takeIf { it.isNotBlank() }
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                AoButton(
                                    text = stringResource(R.string.next_step_add_plan),
                                    onClick = {
                                        onAddToPlan(
                                            suggestion,
                                            currentOption,
                                            manualPrice,
                                            manualReasonStr.takeIf { it.isNotBlank() }
                                        )
                                        dismissedMap = dismissedMap + suggestion.key
                                    },
                                    style = AoButtonStyle.Secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AoButton(
                                text = stringResource(R.string.next_step_just_record),
                                onClick = { dismissedMap = dismissedMap + suggestion.key },
                                style = AoButtonStyle.Secondary,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
