package com.aoclinic.app.feature.patients.workspace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProcedureVariantPickerSheet(
    sheetState: SheetState,
    selectedTeeth: List<Int>,
    priceRows: Map<String, PriceRow>,
    isArabic: Boolean,
    onDismissRequest: () -> Unit,
    onOpenWorkspace: (family: PriceFamily, selections: Map<String, String>, price: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupKey by remember { mutableStateOf("all") }
    var selectedFamily by remember { mutableStateOf<PriceFamily?>(null) }
    var selections by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var overridePriceText by remember { mutableStateOf("") }
    var isEditingPrice by remember { mutableStateOf(false) }

    val groupTabs = listOf(
        "all" to if (isArabic) "الكل" else "All",
        "restorative" to if (isArabic) "حشوات" else "Restorative",
        "endo" to if (isArabic) "عصب" else "Endo",
        "surgery" to if (isArabic) "جراحة" else "Surgery",
        "prostho" to if (isArabic) "تركيبات" else "Prostho",
        "perio" to if (isArabic) "لثة" else "Perio",
        "diagnostic" to if (isArabic) "تشخيص وأشعة" else "Diagnostic"
    )

    val families = remember { PriceCatalog.FAMILIES }

    val filteredFamilies = remember(searchQuery, selectedGroupKey, families) {
        families.filter { fam ->
            val matchesGroup = when (selectedGroupKey) {
                "all" -> true
                "restorative" -> fam.groupId == "restorative"
                "endo" -> fam.groupId == "endo"
                "surgery" -> fam.groupId == "surgery"
                "prostho" -> fam.groupId == "prosth_fixed" || fam.groupId == "prosth_removable"
                "perio" -> fam.groupId == "perio"
                "diagnostic" -> fam.groupId == "diagnostic"
                else -> true
            }
            val matchesSearch = searchQuery.isBlank() || fam.id.contains(searchQuery, ignoreCase = true)
            matchesGroup && matchesSearch
        }
    }

    val unitsCount = selectedTeeth.size.coerceAtLeast(1)
    val priceResolution = remember(selectedFamily, selections, priceRows, selectedTeeth, unitsCount) {
        if (selectedFamily == null) null
        else PriceResolver.resolve(selectedFamily!!, selections, priceRows, selectedTeeth, unitsCount = unitsCount, isArabic = isArabic)
    }

    val calculatedPrice = (priceResolution as? PriceResolution.Priced)?.amount
    val overridePrice = overridePriceText.toDoubleOrNull()
    val finalPrice = overridePrice ?: calculatedPrice ?: 0.0

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = AoTheme.colors.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isArabic) "اختر الإجراء والمتغيرات" else "Select Procedure & Variants",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(if (isArabic) "بحث في الإجراءات..." else "Search procedures...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Group Filter Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groupTabs.forEach { (key, title) ->
                    val isSel = selectedGroupKey == key
                    FilterChip(
                        selected = isSel,
                        onClick = { selectedGroupKey = key },
                        label = { Text(title, fontSize = 12.sp) },
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            // Families List
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredFamilies.forEach { family ->
                    val isExpanded = selectedFamily?.id == family.id

                    AoCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isExpanded) {
                                    selectedFamily = null
                                } else {
                                    selectedFamily = family
                                    selections = emptyMap()
                                    overridePriceText = ""
                                    isEditingPrice = false
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(family.nameRes),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AoTheme.colors.ink
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isExpanded) Color(0xFF0D9488).copy(alpha = 0.1f) else AoTheme.colors.surface2
                                ) {
                                    Text(
                                        text = family.mode.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isExpanded) Color(0xFF0D9488) else AoTheme.colors.muted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (isExpanded) {
                                HorizontalDivider(color = AoTheme.colors.divider)

                                family.dimensionIds.forEach { dimId ->
                                    val dim = PriceCatalog.dimensionById(dimId)
                                    if (dim != null) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = stringResource(dim.labelRes),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AoTheme.colors.muted
                                            )
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                dim.values.forEach { v ->
                                                    val isValSel = selections[dimId] == v.id
                                                    FilterChip(
                                                        selected = isValSel,
                                                        onClick = {
                                                            selections = selections + (dimId to v.id)
                                                        },
                                                        label = { Text(stringResource(v.labelRes), fontSize = 12.sp) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (finalPrice > 0) "Price: ${finalPrice.toInt()} EGP" else "Select variables for price",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0D9488)
                                        )
                                        if (priceResolution is PriceResolution.Priced) {
                                            Text(
                                                text = priceResolution.breakdown,
                                                fontSize = 11.sp,
                                                color = AoTheme.colors.muted
                                            )
                                        }
                                    }

                                    IconButton(onClick = { isEditingPrice = !isEditingPrice }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Price",
                                            tint = Color(0xFF0D9488)
                                        )
                                    }
                                }

                                if (isEditingPrice) {
                                    AoTextField(
                                        label = "Override Price (EGP)",
                                        value = overridePriceText,
                                        onValueChange = { overridePriceText = it },
                                        singleLine = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (selectedFamily != null && finalPrice > 0.0) {
                        onOpenWorkspace(selectedFamily!!, selections, finalPrice.toLong())
                    }
                },
                enabled = selectedFamily != null && finalPrice > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "Open Workspace (${finalPrice.toInt()} EGP)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }
    }
}
