package com.aoclinic.app.feature.patients

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.LedgerEntry
import com.aoclinic.app.domain.model.LedgerMath
import com.aoclinic.app.domain.model.LedgerType
import com.aoclinic.app.domain.model.MoneyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FinanceTab(
    ledgerEntries: List<LedgerEntry>,
    storedBalance: Double,
    effectiveRole: ClinicRole,
    isArabic: Boolean,
    onReceivePaymentClick: () -> Unit,
    onPaymentClick: (LedgerEntry) -> Unit,
    onRecalculateBalance: () -> Unit,
    showRecalculate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isOwner = effectiveRole == ClinicRole.OWNER
    val balance = if (ledgerEntries.isEmpty()) storedBalance else LedgerMath.balance(ledgerEntries)
    val effectiveCharges = LedgerMath.effectiveCharges(ledgerEntries)
    val totalCharged = effectiveCharges.sumOf { it.amount }
    val totalPaid = ledgerEntries.filter { it.type == LedgerType.PAYMENT }.sumOf { it.amount }
    val visibleEntries = if (isOwner) ledgerEntries else ledgerEntries.filter { it.type == LedgerType.PAYMENT }

    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val (titleRes, tone) = when {
                            balance > 0.001 -> R.string.balance_due to AoPillTone.Warning
                            balance < -0.001 -> R.string.balance_credit to AoPillTone.Success
                            else -> R.string.balance_settled to AoPillTone.Neutral
                        }
                        AoPill(text = stringResource(titleRes), tone = tone)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = MoneyFormatter.format(kotlin.math.abs(balance), isArabic),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                balance > 0.001 -> AoTheme.colors.danger
                                balance < -0.001 -> AoTheme.colors.success
                                else -> AoTheme.colors.ink
                            }
                        )
                    }

                    if (isOwner && showRecalculate) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(imageVector = Icons.Default.MoreVert, contentDescription = null, tint = AoTheme.colors.ink)
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.finance_recalculate)) },
                                    onClick = {
                                        menuExpanded = false
                                        onRecalculateBalance()
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!isOwner) {
                        Spacer(Modifier.height(1.dp))
                    } else Column {
                        Text(text = stringResource(R.string.finance_charged), fontSize = 12.sp, color = AoTheme.colors.muted)
                        Text(text = MoneyFormatter.format(totalCharged, isArabic), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.ink)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = stringResource(R.string.finance_paid), fontSize = 12.sp, color = AoTheme.colors.muted)
                        Text(text = MoneyFormatter.format(totalPaid, isArabic), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.success)
                    }
                }
            }
        }

        AoButton(
            text = stringResource(R.string.finance_receive_payment),
            onClick = onReceivePaymentClick,
            modifier = Modifier.fillMaxWidth()
        )

        // Ledger list grouped by day
        Text(
            text = stringResource(R.string.finance_entries_count, visibleEntries.size),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )

        if (visibleEntries.isEmpty()) {
            Text(
                text = stringResource(R.string.ledger_empty),
                fontSize = 13.sp,
                color = AoTheme.colors.muted
            )
        } else {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val grouped = visibleEntries.sortedByDescending { it.createdAt }.groupBy { dateFormat.format(Date(it.createdAt)) }

            grouped.forEach { (dateStr, entries) ->
                Text(text = dateStr, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.muted, modifier = Modifier.padding(top = 4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entries.forEach { entry ->
                        val isPayment = entry.type == LedgerType.PAYMENT
                        val isReversal = entry.type == LedgerType.REVERSAL
                        val isCharge = entry.type == LedgerType.CHARGE

                        AoCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isPayment) Modifier.clickable { onPaymentClick(entry) } else Modifier)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val typeLabel = when (entry.type) {
                                        LedgerType.CHARGE -> stringResource(R.string.ledger_charge)
                                        LedgerType.PAYMENT -> stringResource(R.string.ledger_payment)
                                        LedgerType.REVERSAL -> stringResource(R.string.ledger_reversal)
                                        else -> entry.type.name
                                    }
                                    val tone = when (entry.type) {
                                        LedgerType.CHARGE -> AoPillTone.Warning
                                        LedgerType.PAYMENT -> AoPillTone.Success
                                        else -> AoPillTone.Neutral
                                    }
                                    AoPill(text = typeLabel, tone = tone)

                                    val amountText = MoneyFormatter.format(entry.amount, isArabic)
                                    val textDecor = if (isReversal) TextDecoration.LineThrough else null
                                    Text(
                                        text = amountText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPayment) AoTheme.colors.success else AoTheme.colors.ink,
                                        textDecoration = textDecor
                                    )
                                }

                                if (!entry.description.isNullOrBlank()) {
                                    Text(
                                        text = entry.description,
                                        fontSize = 13.sp,
                                        color = AoTheme.colors.ink
                                    )
                                }

                                if (isCharge && entry.discountAmount != null && entry.discountAmount > 0.0) {
                                    Text(
                                        text = stringResource(R.string.ledger_discount_line, MoneyFormatter.format(entry.discountAmount, isArabic)),
                                        fontSize = 11.sp,
                                        color = AoTheme.colors.muted
                                    )
                                    if (!entry.discountReason.isNullOrBlank()) {
                                        Text(
                                            text = "Reason: ${entry.discountReason}",
                                            fontSize = 11.sp,
                                            color = AoTheme.colors.muted
                                        )
                                    }
                                }

                                if (isReversal && !entry.reason.isNullOrBlank()) {
                                    Text(
                                        text = "Reason: ${entry.reason}",
                                        fontSize = 11.sp,
                                        color = AoTheme.colors.danger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
