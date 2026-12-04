package com.aoclinic.app.feature.patients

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
import com.aoclinic.app.domain.model.TreatmentInput

@Composable
fun CancelTreatmentDialog(isArabic: Boolean, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    fun l(en: String, ar: String) = Bilingual(en, ar).forLocale(isArabic)
    var reason by remember { mutableStateOf("") }
    val clean = TreatmentInput.cleanReason(reason)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(l("Cancel treatment", "إلغاء العلاج")) },
        text = { AoTextField(l("Reason", "السبب"), reason, { reason = it }, singleLine = false) },
        confirmButton = {
            TextButton(onClick = { clean?.let(onConfirm) }, enabled = clean != null) { Text(l("Confirm", "تأكيد")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(l("Back", "رجوع")) } }
    )
}
