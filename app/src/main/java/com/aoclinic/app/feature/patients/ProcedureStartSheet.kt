package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.DiscountRules
import com.aoclinic.app.domain.model.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcedureStartSheet(
    sheetState: SheetState,
    procedureLabel: String,
    listPrice: Double,
    effectiveRole: ClinicRole,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (discountAmount: Double?, discountReason: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var discountTypePercent by remember { mutableStateOf(true) }
    var discountValueStr by remember { mutableStateOf("") }
    var discountReason by remember { mutableStateOf("") }

    val rawDiscountInput = discountValueStr.toDoubleOrNull() ?: 0.0
    val maxAllowedDiscount = DiscountRules.maxDiscount(effectiveRole, listPrice)

    val calculatedDiscount = if (discountTypePercent) {
        (rawDiscountInput.coerceIn(0.0, 100.0) / 100.0) * listPrice
    } else {
        rawDiscountInput.coerceIn(0.0, listPrice)
    }

    val finalDiscount = calculatedDiscount.coerceAtMost(maxAllowedDiscount)
    val netAmount = (listPrice - finalDiscount).coerceAtLeast(0.0)

    val isDiscountValid = if (discountTypePercent) {
        rawDiscountInput in 0.0..100.0 && calculatedDiscount <= maxAllowedDiscount + 0.001
    } else {
        rawDiscountInput in 0.0..listPrice && calculatedDiscount <= maxAllowedDiscount + 0.001
    }

    val isReasonRequired = finalDiscount > 0.0
    val isReasonValid = !isReasonRequired || discountReason.isNotBlank()

    val canConfirm = isDiscountValid && isReasonValid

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
            Text(
                text = stringResource(R.string.procedure_start_sheet_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = procedureLabel,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.procedure_start_price), fontSize = 13.sp, color = AoTheme.colors.muted)
                        Text(
                            text = MoneyFormatter.format(listPrice, isArabic),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.primary
                        )
                    }
                }
            }

            if (effectiveRole != ClinicRole.ASSISTANT) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.procedure_start_discount),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { discountTypePercent = true }
                        ) {
                            RadioButton(selected = discountTypePercent, onClick = { discountTypePercent = true })
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(R.string.discount_percent), fontSize = 13.sp)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { discountTypePercent = false }
                        ) {
                            RadioButton(selected = !discountTypePercent, onClick = { discountTypePercent = false })
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(R.string.discount_amount), fontSize = 13.sp)
                        }
                    }

                    OutlinedTextField(
                        value = discountValueStr,
                        onValueChange = { discountValueStr = it },
                        placeholder = { Text(if (discountTypePercent) "0 - 100 %" else "0 - ${listPrice.toInt()} EGP") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (effectiveRole == ClinicRole.DOCTOR) {
                        AoPill(
                            text = stringResource(R.string.discount_doctor_limit, 10),
                            tone = AoPillTone.Info
                        )
                    }

                    if (finalDiscount > 0.0) {
                        OutlinedTextField(
                            value = discountReason,
                            onValueChange = { if (it.length <= 300) discountReason = it },
                            placeholder = { Text(stringResource(R.string.discount_reason)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.discount_net),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )
                        Text(
                            text = MoneyFormatter.format(netAmount, isArabic),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.primary
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.procedure_start_account_note),
                fontSize = 12.sp,
                color = AoTheme.colors.muted
            )

            AoButton(
                text = stringResource(R.string.procedure_start_confirm),
                onClick = {
                    val disc = if (finalDiscount > 0.0) finalDiscount else null
                    val reason = if (finalDiscount > 0.0) discountReason.trim().take(300) else null
                    onConfirm(disc, reason)
                },
                enabled = canConfirm,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
