package com.aoclinic.app.feature.patients

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.domain.model.Bilingual
import com.aoclinic.app.domain.model.PriceChangeForm
import com.aoclinic.app.domain.model.PriceChangeResult

@Composable
fun PriceChangeDialog(
    listAmount: Long?, current: Long?, isArabic: Boolean,
    onDismiss: () -> Unit, onConfirm: (Long, String) -> Unit
) {
    fun l(en: String, ar: String) = Bilingual(en, ar).forLocale(isArabic)
    var price by remember { mutableStateOf(current?.toString() ?: "") }
    var reason by remember { mutableStateOf("") }
    val r = PriceChangeForm.validate(listAmount, price, reason)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(l("Change price", "تغيير السعر")) },
        text = {
            Column {
                AoTextField(l("New price", "السعر الجديد"), price, { price = it })
                AoTextField(l("Reason", "السبب"), reason, { reason = it }, singleLine = false)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { (r as? PriceChangeResult.Valid)?.let { onConfirm(it.newFinal, it.reason) } },
                enabled = r is PriceChangeResult.Valid
            ) { Text(l("Confirm", "تأكيد")) }
        }
    )
}
