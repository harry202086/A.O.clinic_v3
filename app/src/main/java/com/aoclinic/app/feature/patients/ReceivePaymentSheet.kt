package com.aoclinic.app.feature.patients

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.PaymentInputValidator
import com.aoclinic.app.domain.model.PaymentMethod

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceivePaymentSheet(
    sheetState: SheetState,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onSavePayment: (nonce: String, amount: Long, method: PaymentMethod, note: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val nonce = rememberSaveable { java.util.UUID.randomUUID().toString() }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var amountStr by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var noteStr by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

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
                text = stringResource(R.string.receive_payment),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            OutlinedTextField(
                value = amountStr,
                onValueChange = {
                    amountStr = it
                    showError = false
                },
                label = { Text(stringResource(R.string.payment_amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = showError,
                modifier = Modifier.fillMaxWidth()
            )

            if (showError) {
                Text(
                    text = stringResource(R.string.payment_error_invalid_amount),
                    fontSize = 12.sp,
                    color = AoTheme.colors.danger
                )
            }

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

            AoButton(
                text = stringResource(R.string.payment_save),
                onClick = {
                    if (!submitted) {
                        if (PaymentInputValidator.validate(amountStr, selectedMethod)) {
                            submitted = true
                            onSavePayment(nonce, PaymentInputValidator.parseAmount(amountStr)!!, selectedMethod, noteStr.takeIf { it.isNotBlank() })
                        } else {
                            showError = true
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
