package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.domain.model.PriceChangeForm
import com.aoclinic.app.domain.model.PriceChangeResult

@Composable
fun PriceChangeDialog(
    listAmount: Long?, current: Long?, isArabic: Boolean,
    onDismiss: () -> Unit, onConfirm: (Long, String) -> Unit
) {
    var price by remember { mutableStateOf(current?.toString() ?: "") }
    var reason by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val r = PriceChangeForm.validate(listAmount, price, reason)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tx_change_price)) },
        text = {
            Column {
                AoTextField(
                    label = stringResource(R.string.tx_new_price),
                    value = price,
                    onValueChange = { price = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() })
                )
                AoTextField(stringResource(R.string.tx_reason), reason, { reason = it }, singleLine = false)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { (r as? PriceChangeResult.Valid)?.let { onConfirm(it.newFinal, it.reason) } },
                enabled = r is PriceChangeResult.Valid
            ) { Text(stringResource(R.string.tx_confirm)) }
        }
    )
}
