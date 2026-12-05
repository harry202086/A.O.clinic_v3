package com.aoclinic.app.feature.prices

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.aoclinic.app.BuildConfig
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.PriceCatalog
import com.aoclinic.app.domain.model.PriceFamily
import com.aoclinic.app.domain.model.PriceResolution
import com.aoclinic.app.domain.model.PriceResolver
import com.aoclinic.app.domain.model.PriceRow
import com.aoclinic.app.domain.model.PricingMode
import com.aoclinic.app.domain.model.canonicalKey
import com.aoclinic.app.domain.model.keyToDocId
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceFamilyScreen(
    familyId: String,
    member: ClinicMember,
    effectiveRole: ClinicRole,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PriceFamilyViewModel = koinViewModel()
) {
    if (effectiveRole != ClinicRole.OWNER) {
        onNavigateBack()
        return
    }

    LaunchedEffect(familyId) {
        viewModel.initFamilyId(familyId)
    }

    val state by viewModel.uiState.collectAsState()
    val family = state.family ?: return
    val isArabic = LocalConfiguration.current.locales[0].language == "ar"

    var isTopMenuOpen by remember { mutableStateOf(false) }
    var isConfirmSameAllOpen by remember { mutableStateOf(false) }
    var sameAllAmountText by remember { mutableStateOf("") }

    val handleBackNavigation = {
        viewModel.commitPendingDrafts(member.clinicId, member.uid)
        onNavigateBack()
    }

    BackHandler(enabled = true) {
        handleBackNavigation()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.commitPendingDrafts(member.clinicId, member.uid)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.commitPendingDrafts(member.clinicId, member.uid)
        }
    }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = handleBackNavigation) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = AoTheme.colors.ink
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = family.name.forLocale(isArabic),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Text(
                        text = modeString(family.mode),
                        fontSize = 12.sp,
                        color = AoTheme.colors.muted
                    )
                    if (family.id in setOf("filling_direct", "crown_single", "bridge_unit", "indirect_restoration")) {
                        Text(
                            text = stringResource(R.string.price_values_restricted_hint),
                            fontSize = 11.sp,
                            color = AoTheme.colors.warning
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // DEBUG TOOL - price resolver preview
                if (BuildConfig.DEBUG) {
                    IconButton(onClick = { viewModel.openTryDialog() }) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Try",
                            tint = AoTheme.colors.primary
                        )
                    }
                }

                Box {
                    IconButton(onClick = { isTopMenuOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            tint = AoTheme.colors.ink
                        )
                    }
                    DropdownMenu(
                        expanded = isTopMenuOpen,
                        onDismissRequest = { isTopMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.price_same_all)) },
                            onClick = {
                                isTopMenuOpen = false
                                isConfirmSameAllOpen = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.price_mark_all_used)) },
                            onClick = {
                                isTopMenuOpen = false
                                viewModel.markAllAsUsed(member.clinicId, member.uid)
                            }
                        )
                    }
                }
            }
        }

        // Scrollable Content Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FamilyEditorContent(
                family = family,
                state = state,
                clinicId = member.clinicId,
                byUid = member.uid,
                isArabic = isArabic,
                viewModel = viewModel
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (isConfirmSameAllOpen) {
        AlertDialog(
            onDismissRequest = { isConfirmSameAllOpen = false },
            title = { Text(stringResource(R.string.price_same_all)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.price_confirm_same_all))
                    OutlinedTextField(
                        value = sameAllAmountText,
                        onValueChange = { sameAllAmountText = viewModel.sanitizeInput(it) },
                        label = { Text(stringResource(R.string.price_enter_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amount = sameAllAmountText.toDoubleOrNull()
                        if (amount != null) {
                            viewModel.setSamePriceForAllCells(
                                clinicId = member.clinicId,
                                price = amount,
                                base = if (family.mode == PricingMode.BASE_PLUS_PER_TOOTH) amount else null,
                                perTooth = null,
                                byUid = member.uid
                            )
                        }
                        isConfirmSameAllOpen = false
                        sameAllAmountText = ""
                    }
                ) {
                    Text(stringResource(R.string.price_apply), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmSameAllOpen = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }

    // DEBUG TOOL Dialog - price resolver preview
    if (BuildConfig.DEBUG && state.isTryDialogOpen) {
        TryResolverDialog(
            family = family,
            state = state,
            isArabic = isArabic,
            viewModel = viewModel,
            onDismiss = { viewModel.closeTryDialog() }
        )
    }
}

@Composable
private fun FamilyEditorContent(
    family: PriceFamily,
    state: PriceFamilyUiState,
    clinicId: String,
    byUid: String,
    isArabic: Boolean,
    viewModel: PriceFamilyViewModel
) {
    val dimCount = family.dimensionIds.size

    when {
        dimCount == 0 -> {
            SingleCellEditor(
                family = family,
                state = state,
                clinicId = clinicId,
                byUid = byUid,
                viewModel = viewModel
            )
        }
        family.mode == PricingMode.BASE_PLUS_PER_TOOTH -> {
            BasePlusPerToothEditor(
                family = family,
                state = state,
                clinicId = clinicId,
                byUid = byUid,
                isArabic = isArabic,
                viewModel = viewModel
            )
        }
        dimCount == 1 -> {
            OneDimensionEditor(
                family = family,
                state = state,
                clinicId = clinicId,
                byUid = byUid,
                isArabic = isArabic,
                viewModel = viewModel
            )
        }
        else -> {
            MultiDimensionSectionedEditor(
                family = family,
                state = state,
                clinicId = clinicId,
                byUid = byUid,
                isArabic = isArabic,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun SingleCellEditor(
    family: PriceFamily,
    state: PriceFamilyUiState,
    clinicId: String,
    byUid: String,
    viewModel: PriceFamilyViewModel
) {
    val canonical = canonicalKey(family.id, emptyMap(), emptyList())
    val docId = keyToDocId(canonical)
    val row = state.rowsMap[docId]
    val isActive = row?.active != false

    val storedText = remember(row?.price) {
        row?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
    }
    val currentText = state.drafts[docId] ?: storedText
    val isUnpricedActive = isActive && row?.price == null && (state.drafts[docId] == null || state.drafts[docId]!!.isBlank())

    val borderModifier = if (isUnpricedActive) {
        Modifier.border(1.dp, AoTheme.colors.warning, RoundedCornerShape(12.dp))
    } else Modifier

    AoCard(modifier = Modifier.fillMaxWidth().then(borderModifier)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = currentText,
                onValueChange = { viewModel.onDraftPriceChange(docId, it) },
                label = { Text(stringResource(R.string.price_enter_amount)) },
                suffix = { Text(stringResource(R.string.price_currency)) },
                placeholder = { Text("—") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    viewModel.commitPendingDrafts(clinicId, byUid)
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused) {
                            viewModel.commitPendingDrafts(clinicId, byUid)
                        }
                    }
            )
        }
    }
}

@Composable
private fun OneDimensionEditor(
    family: PriceFamily,
    state: PriceFamilyUiState,
    clinicId: String,
    byUid: String,
    isArabic: Boolean,
    viewModel: PriceFamilyViewModel
) {
    val dimId = family.dimensionIds.first()
    val dim = PriceCatalog.dimensionById(dimId) ?: return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        dim.values.forEach { valObj ->
            val selections = mapOf(dimId to valObj.id)
            val canonical = canonicalKey(family.id, selections, family.dimensionIds)
            val docId = keyToDocId(canonical)
            val row = state.rowsMap[docId]

            PriceItemCard(
                title = stringResource(valObj.labelRes),
                row = row,
                docId = docId,
                selections = selections,
                family = family,
                state = state,
                clinicId = clinicId,
                byUid = byUid,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun MultiDimensionSectionedEditor(
    family: PriceFamily,
    state: PriceFamilyUiState,
    clinicId: String,
    byUid: String,
    isArabic: Boolean,
    viewModel: PriceFamilyViewModel
) {
    val firstDimId = family.dimensionIds.first()
    val remainingDimIds = family.dimensionIds.drop(1)
    val firstDim = PriceCatalog.dimensionById(firstDimId) ?: return

    val remainingCombinations = PriceFamilyViewModel.generateCombinationsForDimensionIds(remainingDimIds)

    var isSectionPriceDialogOpen by remember { mutableStateOf(false) }
    var selectedSectionSelections by remember { mutableStateOf<Map<String, String>?>(null) }
    var sectionPriceText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        firstDim.values.forEach { firstVal ->
            val sectionSel = mapOf(firstDimId to firstVal.id)

            AoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(firstVal.labelRes),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.primary
                        )

                        TextButton(
                            onClick = {
                                selectedSectionSelections = sectionSel
                                sectionPriceText = ""
                                isSectionPriceDialogOpen = true
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.price_same_row),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AoTheme.colors.primary
                            )
                        }
                    }

                    HorizontalDivider(color = AoTheme.colors.divider)

                    // Sub-rows
                    remainingCombinations.forEach { remComb ->
                        val fullSel = sectionSel + remComb
                        val canonical = canonicalKey(family.id, fullSel, family.dimensionIds)
                        val docId = keyToDocId(canonical)
                        val row = state.rowsMap[docId]

                        val ctx = LocalContext.current
                        val subLabel = remComb.entries.joinToString(" • ") { (dId, vId) ->
                            val dObj = PriceCatalog.dimensionById(dId)
                            val vObj = dObj?.values?.firstOrNull { it.id == vId }
                            vObj?.let { ctx.getString(it.labelRes) } ?: vId
                        }

                        PriceRowInput(
                            label = subLabel,
                            row = row,
                            docId = docId,
                            selections = fullSel,
                            family = family,
                            state = state,
                            clinicId = clinicId,
                            byUid = byUid,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }

    if (isSectionPriceDialogOpen && selectedSectionSelections != null) {
        AlertDialog(
            onDismissRequest = { isSectionPriceDialogOpen = false },
            title = { Text(stringResource(R.string.price_same_row)) },
            text = {
                OutlinedTextField(
                    value = sectionPriceText,
                    onValueChange = { sectionPriceText = viewModel.sanitizeInput(it) },
                    label = { Text(stringResource(R.string.price_enter_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amount = sectionPriceText.toDoubleOrNull()
                        if (amount != null) {
                            viewModel.setRowPrice(
                                clinicId = clinicId,
                                rowSelections = selectedSectionSelections!!,
                                price = amount,
                                base = null,
                                perTooth = null,
                                byUid = byUid
                            )
                        }
                        isSectionPriceDialogOpen = false
                    }
                ) {
                    Text(stringResource(R.string.price_apply), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isSectionPriceDialogOpen = false }) {
                    Text(stringResource(R.string.patient_cancel))
                }
            }
        )
    }
}

@Composable
private fun BasePlusPerToothEditor(
    family: PriceFamily,
    state: PriceFamilyUiState,
    clinicId: String,
    byUid: String,
    isArabic: Boolean,
    viewModel: PriceFamilyViewModel
) {
    val dimId = family.dimensionIds.firstOrNull() ?: return
    val dim = PriceCatalog.dimensionById(dimId) ?: return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        dim.values.forEach { valObj ->
            val selections = mapOf(dimId to valObj.id)
            val canonical = canonicalKey(family.id, selections, family.dimensionIds)
            val docId = keyToDocId(canonical)
            val row = state.rowsMap[docId]

            val storedBaseText = remember(row?.base) {
                row?.base?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
            }
            val storedPerToothText = remember(row?.perTooth) {
                row?.perTooth?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
            }

            val currentBaseText = state.draftBases[docId] ?: storedBaseText
            val currentPerToothText = state.draftPerTooths[docId] ?: storedPerToothText

            var isMenuOpen by remember { mutableStateOf(false) }
            val isActive = row?.active != false
            val isPriced = row?.base != null || row?.perTooth != null || currentBaseText.isNotBlank() || currentPerToothText.isNotBlank()
            val isUnpricedActive = isActive && !isPriced

            val borderModifier = if (isUnpricedActive) {
                Modifier.border(1.dp, AoTheme.colors.warning, RoundedCornerShape(12.dp))
            } else Modifier

            AoCard(modifier = Modifier.fillMaxWidth().then(borderModifier)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(valObj.labelRes),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AoTheme.colors.ink
                        )

                        Box {
                            IconButton(onClick = { isMenuOpen = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = null,
                                    tint = AoTheme.colors.ink
                                )
                            }
                            DropdownMenu(
                                expanded = isMenuOpen,
                                onDismissRequest = { isMenuOpen = false }
                            ) {
                                val toggleText = if (isActive) stringResource(R.string.price_set_not_used) else stringResource(R.string.price_set_used)
                                DropdownMenuItem(
                                    text = { Text(toggleText) },
                                    onClick = {
                                        isMenuOpen = false
                                        viewModel.setCellActive(clinicId, selections, !isActive, byUid)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.price_clear)) },
                                    onClick = {
                                        isMenuOpen = false
                                        viewModel.updateCellPrice(clinicId, selections, null, null, null, byUid)
                                    }
                                )
                            }
                        }
                    }

                    if (isActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = currentBaseText,
                                onValueChange = { viewModel.onDraftBaseChange(docId, it) },
                                label = { Text(stringResource(R.string.price_base)) },
                                placeholder = { Text("—") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        if (!focusState.isFocused) {
                                            viewModel.commitPendingDrafts(clinicId, byUid)
                                        }
                                    }
                            )

                            OutlinedTextField(
                                value = currentPerToothText,
                                onValueChange = { viewModel.onDraftPerToothChange(docId, it) },
                                label = { Text(stringResource(R.string.price_per_tooth)) },
                                placeholder = { Text("—") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    viewModel.commitPendingDrafts(clinicId, byUid)
                                }),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        if (!focusState.isFocused) {
                                            viewModel.commitPendingDrafts(clinicId, byUid)
                                        }
                                    }
                            )
                        }

                        val resolved = PriceResolver.resolve(
                            family = family,
                            selections = selections,
                            rows = state.rowsMap,
                            unitsCount = 4,
                            isArabic = isArabic
                        )
                        val exampleAmountStr = when (resolved) {
                            is PriceResolution.Priced -> "${resolved.amount.toInt()} ${stringResource(R.string.price_currency)}"
                            else -> "—"
                        }
                        Text(
                            text = stringResource(R.string.price_example_teeth, 4, exampleAmountStr),
                            fontSize = 12.sp,
                            color = AoTheme.colors.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        AoPill(
                            text = stringResource(R.string.price_not_used),
                            tone = AoPillTone.Neutral
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceItemCard(
    title: String,
    row: PriceRow?,
    docId: String,
    selections: Map<String, String>,
    family: PriceFamily,
    state: PriceFamilyUiState,
    clinicId: String,
    byUid: String,
    viewModel: PriceFamilyViewModel
) {
    val isActive = row?.active != false
    val storedText = remember(row?.price) {
        row?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
    }
    val currentText = state.drafts[docId] ?: storedText
    val isUnpricedActive = isActive && row?.price == null && (state.drafts[docId] == null || state.drafts[docId]!!.isBlank())

    var isMenuOpen by remember { mutableStateOf(false) }

    val borderModifier = if (isUnpricedActive) {
        Modifier.border(1.dp, AoTheme.colors.warning, RoundedCornerShape(12.dp))
    } else Modifier

    AoCard(modifier = Modifier.fillMaxWidth().then(borderModifier)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )

                Box {
                    IconButton(onClick = { isMenuOpen = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            tint = AoTheme.colors.ink
                        )
                    }
                    DropdownMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = { isMenuOpen = false }
                    ) {
                        val toggleText = if (isActive) stringResource(R.string.price_set_not_used) else stringResource(R.string.price_set_used)
                        DropdownMenuItem(
                            text = { Text(toggleText) },
                            onClick = {
                                isMenuOpen = false
                                viewModel.setCellActive(clinicId, selections, !isActive, byUid)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.price_clear)) },
                            onClick = {
                                isMenuOpen = false
                                viewModel.updateCellPrice(clinicId, selections, null, null, null, byUid)
                            }
                        )
                    }
                }
            }

            if (isActive) {
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { viewModel.onDraftPriceChange(docId, it) },
                    label = { Text(stringResource(R.string.price_enter_amount)) },
                    suffix = { Text(stringResource(R.string.price_currency)) },
                    placeholder = { Text("—") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        viewModel.commitPendingDrafts(clinicId, byUid)
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (!focusState.isFocused) {
                                viewModel.commitPendingDrafts(clinicId, byUid)
                            }
                        }
                )
            } else {
                AoPill(
                    text = stringResource(R.string.price_not_used),
                    tone = AoPillTone.Neutral
                )
            }
        }
    }
}

@Composable
private fun PriceRowInput(
    label: String,
    row: PriceRow?,
    docId: String,
    selections: Map<String, String>,
    family: PriceFamily,
    state: PriceFamilyUiState,
    clinicId: String,
    byUid: String,
    viewModel: PriceFamilyViewModel
) {
    val isActive = row?.active != false
    val storedText = remember(row?.price) {
        row?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
    }
    val currentText = state.drafts[docId] ?: storedText
    val isUnpricedActive = isActive && row?.price == null && (state.drafts[docId] == null || state.drafts[docId]!!.isBlank())

    var isMenuOpen by remember { mutableStateOf(false) }

    val borderModifier = if (isUnpricedActive) {
        Modifier.border(1.dp, AoTheme.colors.warning, RoundedCornerShape(12.dp))
    } else Modifier

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AoTheme.colors.ink
            )

            Box {
                IconButton(
                    onClick = { isMenuOpen = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = AoTheme.colors.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = isMenuOpen,
                    onDismissRequest = { isMenuOpen = false }
                ) {
                    val toggleText = if (isActive) stringResource(R.string.price_set_not_used) else stringResource(R.string.price_set_used)
                    DropdownMenuItem(
                        text = { Text(toggleText) },
                        onClick = {
                            isMenuOpen = false
                            viewModel.setCellActive(clinicId, selections, !isActive, byUid)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.price_clear)) },
                        onClick = {
                            isMenuOpen = false
                            viewModel.updateCellPrice(clinicId, selections, null, null, null, byUid)
                        }
                    )
                }
            }
        }

        if (isActive) {
            OutlinedTextField(
                value = currentText,
                onValueChange = { viewModel.onDraftPriceChange(docId, it) },
                label = { Text(stringResource(R.string.price_enter_amount)) },
                suffix = { Text(stringResource(R.string.price_currency)) },
                placeholder = { Text("—") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = {
                    viewModel.commitPendingDrafts(clinicId, byUid)
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(borderModifier)
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused) {
                            viewModel.commitPendingDrafts(clinicId, byUid)
                        }
                    }
            )
        } else {
            AoPill(
                text = stringResource(R.string.price_not_used),
                tone = AoPillTone.Neutral
            )
        }
    }
}

@Composable
private fun TryResolverDialog(
    family: PriceFamily,
    state: PriceFamilyUiState,
    isArabic: Boolean,
    viewModel: PriceFamilyViewModel,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.price_try) + ": " + family.name.forLocale(isArabic)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.tryTeethText,
                    onValueChange = viewModel::onTryTeethChange,
                    label = { Text("Teeth FDI (e.g. 16, 17)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = state.tryUnitsCountText,
                    onValueChange = viewModel::onTryUnitsCountChange,
                    label = { Text("Units / Arches count") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                family.dimensionIds.forEach { dimId ->
                    val dim = PriceCatalog.dimensionById(dimId) ?: return@forEach
                    Text(text = stringResource(dim.labelRes), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dim.values.forEach { valObj ->
                            val isSelected = state.trySelections[dimId] == valObj.id
                            Box(
                                modifier = Modifier
                                    .clip(AoTheme.shapes.chip)
                                    .background(if (isSelected) AoTheme.colors.primary else AoTheme.colors.surface)
                                    .clickable { viewModel.onTryDimensionSelectionChange(dimId, valObj.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stringResource(valObj.labelRes),
                                    fontSize = 11.sp,
                                    color = if (isSelected) AoTheme.colors.onPrimary else AoTheme.colors.ink
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when (val res = state.tryResolution) {
                    is PriceResolution.Priced -> {
                        AoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(text = "Result: ${res.amount.toInt()} EGP", fontWeight = FontWeight.Bold, color = AoTheme.colors.primary)
                                Text(text = res.breakdown, fontSize = 12.sp, color = AoTheme.colors.ink)
                            }
                        }
                    }
                    is PriceResolution.NeedsSelection -> {
                        Text(text = "Needs Selection: ${res.missingDimensionIds.joinToString()}", color = AoTheme.colors.warning)
                    }
                    is PriceResolution.NoPrice -> {
                        Text(text = "No Price set for key: ${res.missingKey}", color = AoTheme.colors.danger)
                    }
                    is PriceResolution.Inactive -> {
                        Text(text = "Cell is inactive: ${res.key}", color = AoTheme.colors.muted)
                    }
                    null -> {}
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.import_done_button))
            }
        }
    )
}

@Composable
private fun modeString(mode: PricingMode): String {
    return when (mode) {
        PricingMode.FIXED -> stringResource(R.string.price_mode_fixed)
        PricingMode.PER_TOOTH -> stringResource(R.string.price_mode_per_tooth)
        PricingMode.PER_UNIT -> stringResource(R.string.price_mode_per_unit)
        PricingMode.PER_ARCH -> stringResource(R.string.price_mode_per_arch)
        PricingMode.STAGED -> stringResource(R.string.price_mode_staged)
        PricingMode.BASE_PLUS_PER_TOOTH -> stringResource(R.string.price_mode_base_plus)
    }
}
