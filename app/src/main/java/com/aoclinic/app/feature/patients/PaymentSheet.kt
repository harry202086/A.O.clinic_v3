package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.PaymentMethod

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentSheet(
    sheetState: SheetState,
    currentBalance: Double,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onSavePayment: (amount: Double, method: PaymentMethod, note: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var amountStr by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var noteStr by remember { mutableStateOf("") }

    val amount = amountStr.toDoubleOrNull() ?: 0.0
    val isAmountValid = amount > 0.0 && amount <= 10_000_000.0 && amountStr.count(Char::isDigit) in 1..7 && amountStr.count { it == '.' } <= 1
    val isExtraCredit = currentBalance > 0.0 && amount > currentBalance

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
                text = stringResource(R.string.finance_receive_payment),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            OutlinedTextField(
                value = amountStr,
                onValueChange = { value ->
                    val normalized = buildString {
                        var hasPoint = false
                        value.forEach { char ->
                            when {
                                char.isDigit() -> append(char)
                                char == '.' && !hasPoint -> { append(char); hasPoint = true }
                            }
                        }
                    }
                    if (normalized.count(Char::isDigit) <= 7) amountStr = normalized
                },
                label = { Text(stringResource(R.string.payment_amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.payment_method),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    PaymentMethod.CASH to stringResource(R.string.payment_method_cash),
                    PaymentMethod.VODAFONE_CASH to stringResource(R.string.payment_method_vodafone),
                    PaymentMethod.INSTAPAY to stringResource(R.string.payment_method_instapay)
                ).forEach { (method, label) ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = noteStr,
                onValueChange = { if (it.length <= 200) noteStr = it },
                label = { Text(stringResource(R.string.payment_note)) },
                modifier = Modifier.fillMaxWidth()
            )

            if (isExtraCredit) {
                Text(
                    text = stringResource(R.string.payment_extra_credit),
                    fontSize = 12.sp,
                    color = AoTheme.colors.success
                )
            }

            AoButton(
                text = stringResource(R.string.payment_save),
                onClick = {
                    onSavePayment(amount, selectedMethod, noteStr.takeIf { it.isNotBlank() })
                },
                enabled = isAmountValid,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
