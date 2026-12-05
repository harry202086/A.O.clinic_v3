package com.aoclinic.app.feature.prices

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.PriceFamily
import org.koin.androidx.compose.koinViewModel

@Composable
fun PriceListScreen(
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onNavigateBack: () -> Unit,
    onNavigateToFamily: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PriceListViewModel = koinViewModel()
) {
    if (effectiveRole != ClinicRole.OWNER) {
        onNavigateBack()
        return
    }

    val state by viewModel.uiState.collectAsState()
    val isArabic = LocalContext.current.resources.configuration.locales[0].language == "ar"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = AoTheme.colors.ink
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.price_list_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search field
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.price_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = AoTheme.colors.muted
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Filter Chips (All / Missing prices)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isAllSelected = !state.filterMissingOnly
                FilterChipItem(
                    label = stringResource(R.string.price_filter_all),
                    isSelected = isAllSelected,
                    onClick = { viewModel.onFilterMissingOnlyChange(false) }
                )
                FilterChipItem(
                    label = stringResource(R.string.price_filter_missing),
                    isSelected = state.filterMissingOnly,
                    onClick = { viewModel.onFilterMissingOnlyChange(true) }
                )
            }

            // Price groups & families list
            val q = state.searchQuery.trim()
            state.groups.forEach { groupSummary ->
                val groupName = stringResource(groupSummary.group.nameRes)
                val families = groupSummary.families.filter { f ->
                    q.isEmpty() || groupName.contains(q, true) || stringResource(f.family.nameRes).contains(q, true)
                }
                if (families.isNotEmpty()) {
                    Text(text = groupName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AoTheme.colors.primary, modifier = Modifier.padding(top = 8.dp))
                    families.forEach { familySummary ->
                        FamilyCard(family = familySummary.family, pricedCount = familySummary.pricedCells, totalCount = familySummary.totalActiveCells, isArabic = isArabic, onClick = { onNavigateToFamily(familySummary.family.id) })
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isSelected) AoTheme.colors.primary else AoTheme.colors.surface
    val contentColor = if (isSelected) AoTheme.colors.onPrimary else AoTheme.colors.ink

    Box(
        modifier = Modifier
            .clip(AoTheme.shapes.chip)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = contentColor
        )
    }
}

@Composable
private fun FamilyCard(
    family: PriceFamily,
    pricedCount: Int,
    totalCount: Int,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val isComplete = pricedCount >= totalCount && totalCount > 0
    val tone = if (isComplete) AoPillTone.Success else AoPillTone.Warning
    val pillText = stringResource(R.string.price_progress, pricedCount, totalCount)

    AoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(family.nameRes),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row {
                    AoPill(text = pillText, tone = tone)
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = AoTheme.colors.muted
            )
        }
    }
}
