package com.aoclinic.app.feature.patients

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.MoneyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptSheet(
    sheetState: SheetState,
    entry: LedgerEntry,
    patientName: String,
    patientFileCode: String,
    clinicName: String,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(entry.createdAt))
    val refCode = entry.id.take(6).uppercase()
    val amountFormatted = MoneyFormatter.format(entry.amount, isArabic)
    val methodStr = entry.method?.name ?: "CASH"
    val receiptTitleStr = stringResource(R.string.receipt_title)

    val receiptText = """
        $clinicName
        --- $receiptTitleStr ---
        Ref: $refCode
        Patient: $patientName (Code: $patientFileCode)
        Date: $dateStr
        Amount: $amountFormatted
        Method: $methodStr
        ${if (!entry.description.isNullOrBlank()) "Note: ${entry.description}" else ""}
    """.trimIndent()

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
                text = stringResource(R.string.receipt_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = clinicName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
                    Text(text = stringResource(R.string.receipt_ref, refCode), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AoTheme.colors.ink)
                    Text(text = "Patient: $patientName ($patientFileCode)", fontSize = 13.sp, color = AoTheme.colors.ink)
                    Text(text = "Date: $dateStr", fontSize = 12.sp, color = AoTheme.colors.muted)
                    Text(text = "Amount: $amountFormatted", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.success)
                    Text(text = "Method: $methodStr", fontSize = 13.sp, color = AoTheme.colors.ink)
                    if (!entry.description.isNullOrBlank()) {
                        Text(text = "Note: ${entry.description}", fontSize = 12.sp, color = AoTheme.colors.muted)
                    }
                }
            }

            AoButton(
                text = stringResource(R.string.receipt_share),
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, receiptText)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
