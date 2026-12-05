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
import androidx.compose.ui.res.stringResource
import com.aoclinic.app.R
import com.aoclinic.app.domain.model.TreatmentInput

@Composable
fun CancelTreatmentDialog(isArabic: Boolean, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    val clean = TreatmentInput.cleanReason(reason)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tx_cancel_treatment)) },
        text = { AoTextField(stringResource(R.string.tx_reason), reason, { reason = it }, singleLine = false) },
        confirmButton = {
            TextButton(onClick = { clean?.let(onConfirm) }, enabled = clean != null) { Text(stringResource(R.string.tx_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.tx_back)) } }
    )
}
