package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalizedStrings
import com.example.model.AariAreas
import com.example.model.BuyRequest
import com.example.model.CustomOrder
import com.example.model.MachineType
import com.example.model.PartsCategories
import com.example.model.PricingEngine
import com.example.ui.CommissionSummaryData
import com.example.ui.CommissionSummarySource
import com.example.ui.UiState
import com.example.ui.components.EmptyRecordCard
import com.example.ui.components.MachineTypeChipRow
import com.example.ui.components.MoneyStatRow
import com.example.ui.components.SignInForSubmitBanner
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalIntents

@Composable
fun OrderAndPartsScreen(
    strings: LocalizedStrings,
    currentUserId: String,
    defaultName: String,
    defaultEmail: String,
    isSignedIn: Boolean = true,
    onRequireSignIn: () -> Unit = {},
    initialSubTab: Int = 0, // 0 = New Machine, 1 = New/Old Saman, 2 = Used Buy
    customOrdersState: UiState<List<CustomOrder>>,
    buyRequestsState: UiState<List<BuyRequest>>,
    isSaving: Boolean,
    onSubmitCustomOrder: (CustomOrder, () -> Unit) -> Unit,
    onDeleteCustomOrder: (String) -> Unit,
    onSubmitBuyRequest: (BuyRequest, () -> Unit) -> Unit,
    onDeleteBuyRequest: (String) -> Unit,
    onShowCommissionSummary: (CommissionSummaryData) -> Unit
) {
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val labels = listOf(
                    strings.newMachineOrderTitle,
                    strings.partsOrderTitle,
                    strings.usedBuyTitle
                )
                labels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, labels.size),
                        modifier = Modifier.testTag("order_subtab_$idx")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        when (subTab) {
            0 -> NewMachineOrderTab(
                strings = strings,
                currentUserId = currentUserId,
                defaultEmail = defaultEmail,
                isSignedIn = isSignedIn,
                onRequireSignIn = onRequireSignIn,
                ordersState = customOrdersState,
                isSaving = isSaving,
                onSubmit = onSubmitCustomOrder,
                onDelete = onDeleteCustomOrder,
                onShowCommissionSummary = onShowCommissionSummary
            )
            1 -> PartsOrderTab(
                strings = strings,
                currentUserId = currentUserId,
                defaultEmail = defaultEmail,
                isSignedIn = isSignedIn,
                onRequireSignIn = onRequireSignIn,
                ordersState = customOrdersState,
                isSaving = isSaving,
                onSubmit = onSubmitCustomOrder,
                onDelete = onDeleteCustomOrder
            )
            else -> BuyScreen(
                strings = strings,
                currentUserId = currentUserId,
                defaultName = defaultName,
                defaultEmail = defaultEmail,
                isSignedIn = isSignedIn,
                onRequireSignIn = onRequireSignIn,
                requestsState = buyRequestsState,
                isSaving = isSaving,
                onSubmitRequest = onSubmitBuyRequest,
                onDeleteRequest = onDeleteBuyRequest,
                onShowCommissionSummary = onShowCommissionSummary
            )
        }
    }
}

@Composable
private fun NewMachineOrderTab(
    strings: LocalizedStrings,
    currentUserId: String,
    defaultEmail: String,
    isSignedIn: Boolean,
    onRequireSignIn: () -> Unit,
    ordersState: UiState<List<CustomOrder>>,
    isSaving: Boolean,
    onSubmit: (CustomOrder, () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onShowCommissionSummary: (CommissionSummaryData) -> Unit
) {
    val context = LocalContext.current
    var company by remember { mutableStateOf("") }
    var machineType by remember { mutableStateOf(MachineType.AARI) }
    var headsText by remember { mutableStateOf("12") }
    var needlesText by remember { mutableStateOf("9") }
    var areaWidthText by remember { mutableStateOf("") }
    var areaHeightText by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf(defaultEmail) }
    var contactMobile by remember { mutableStateOf("") }
    var contactAddress by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val maxHeads = if (machineType == MachineType.AARI) 39 else 24
    val headOptions = if (machineType == MachineType.AARI) AariAreas.aariHeadOptions else AariAreas.multiHeadOptions
    val safeHeads = (headsText.toIntOrNull() ?: 12).coerceIn(1, maxHeads)
    val safeNeedles = (needlesText.toIntOrNull() ?: 9).coerceIn(1, 24)
    val areaFormatted = remember(areaWidthText, areaHeightText) {
        val w = areaWidthText.trim()
        val h = areaHeightText.trim()
        if (w.isNotBlank() && h.isNotBlank()) "$w × $h mm" else ""
    }

    val estimatedPrice by remember(machineType, safeHeads, safeNeedles, areaFormatted) {
        derivedStateOf {
            PricingEngine.estimateNewMachinePrice(
                machineType = machineType,
                heads = safeHeads,
                needles = safeNeedles,
                aariArea = areaFormatted
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PrecisionManufacturing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(strings.newMachineOrderTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "Any Company • Aari 1–39H • Multi 1–24H",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Any brand chips + custom input
                        Text("Company / Brand (Any)", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AariAreas.allBrands.forEach { brand ->
                                FilterChip(
                                    selected = company.equals(brand, ignoreCase = true),
                                    onClick = { company = brand },
                                    label = { Text(brand, maxLines = 1) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = company,
                            onValueChange = { company = it },
                            label = { Text("Custom Company / Brand Name") },
                            placeholder = { Text("e.g. Tajima, Feiya, Any Brand") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_order_company_input")
                        )

                        Text(strings.machineTypeLabel, style = MaterialTheme.typography.labelLarge)
                        MachineTypeChipRow(
                            types = MachineType.sellAndQuoteTypes,
                            selected = machineType,
                            strings = strings,
                            onSelect = { selected ->
                                machineType = selected
                                val limit = if (selected == MachineType.AARI) 39 else 24
                                val cur = headsText.toIntOrNull() ?: 12
                                if (cur > limit) headsText = limit.toString()
                            }
                        )

                        // Head range: Aari 1-39, Multi 1-24
                        Text(
                            text = if (machineType == MachineType.AARI) "${strings.headsLabel} (Aari: 1 – 39)" else "${strings.headsLabel} (Multi: 1 – 24)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            headOptions.forEach { h ->
                                FilterChip(
                                    selected = safeHeads == h,
                                    onClick = { headsText = h.toString() },
                                    label = { Text("${h}H") },
                                    modifier = Modifier.testTag("order_head_chip_$h")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = headsText,
                                onValueChange = { v ->
                                    val digits = v.filter(Char::isDigit).take(2)
                                    headsText = digits
                                },
                                label = { Text("Heads (1–$maxHeads)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_order_heads_input")
                            )
                            OutlinedTextField(
                                value = needlesText,
                                onValueChange = { needlesText = it.filter(Char::isDigit).take(2) },
                                label = { Text(strings.needlesLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Customer-entered Working Area (Width × Height mm) — no preset areas
                        Text(strings.requiredAreaLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = areaWidthText,
                                onValueChange = {
                                    areaWidthText = it.filter(Char::isDigit).take(5)
                                    errorMsg = null
                                },
                                label = { Text("Width (mm) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_order_area_width")
                            )
                            OutlinedTextField(
                                value = areaHeightText,
                                onValueChange = {
                                    areaHeightText = it.filter(Char::isDigit).take(5)
                                    errorMsg = null
                                },
                                label = { Text("Height (mm) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_order_area_height")
                            )
                        }

                        OutlinedTextField(
                            value = contactEmail,
                            onValueChange = { contactEmail = it; errorMsg = null },
                            label = { Text("${strings.emailLabel} *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_order_email_input")
                        )
                        OutlinedTextField(
                            value = contactMobile,
                            onValueChange = { contactMobile = it.take(20); errorMsg = null },
                            label = { Text("${strings.mobileLabel} *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_order_mobile_input")
                        )
                        OutlinedTextField(
                            value = contactAddress,
                            onValueChange = { contactAddress = it; errorMsg = null },
                            label = { Text("${strings.addressLabel} *") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_order_address_input")
                        )
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text(strings.notesLabel) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!isSignedIn) {
                            SignInForSubmitBanner(onSignInClick = onRequireSignIn)
                        }

                        // Live rate estimate (NO commission shown before submit!)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                MoneyStatRow(strings.newPriceLabel, estimatedPrice, MaterialTheme.colorScheme.primary, true)
                            }
                        }

                        if (errorMsg != null) {
                            Text(
                                text = errorMsg ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.testTag("new_order_error_text")
                            )
                        }

                        Button(
                            onClick = {
                                val parsedHeads = headsText.toIntOrNull()
                                if (areaWidthText.isBlank() || areaHeightText.isBlank()) {
                                    errorMsg = strings.areaRequiredError
                                    return@Button
                                }
                                if (parsedHeads == null || parsedHeads < 1 || parsedHeads > maxHeads) {
                                    errorMsg = "Enter valid heads (1 to $maxHeads for ${strings.machineTypeName(machineType)})."
                                    return@Button
                                }
                                if (contactEmail.trim().length < 3 || contactMobile.trim().length < 6 || contactAddress.trim().length < 2) {
                                    errorMsg = "ID/Email, Mobile Number, and Address are required to Buy."
                                    return@Button
                                }
                                if (!isSignedIn) {
                                    onRequireSignIn()
                                    return@Button
                                }
                                errorMsg = null
                                val resolvedBrand = company.trim().ifBlank { "Any Brand" }
                                val title = "$resolvedBrand ${parsedHeads}H ${strings.machineTypeName(machineType)}"
                                val estComm = PricingEngine.calculateCommission(estimatedPrice)
                                val order = CustomOrder(
                                    userId = currentUserId,
                                    orderKind = "NEW_MACHINE",
                                    company = resolvedBrand,
                                    machineType = machineType.code,
                                    heads = parsedHeads.toLong(),
                                    areaSize = areaFormatted,
                                    condition = "NEW",
                                    itemTitle = title,
                                    quantity = 1L,
                                    estimatedRate = estimatedPrice,
                                    contactEmail = contactEmail.trim(),
                                    contactMobile = contactMobile.trim(),
                                    contactAddress = contactAddress.trim(),
                                    notes = notesText.trim(),
                                    status = "OPEN"
                                )
                                val summary = CommissionSummaryData(
                                    source = CommissionSummarySource.NEW_ORDER,
                                    referenceTitle = title,
                                    machineAmount = estimatedPrice,
                                    commissionAmount = estComm,
                                    details = listOf(
                                        "Company" to resolvedBrand,
                                        strings.machineTypeLabel to strings.machineTypeName(machineType),
                                        strings.headsLabel to "${parsedHeads}H / ${safeNeedles}N",
                                        "Working Area" to areaFormatted,
                                        strings.notesLabel to notesText.trim()
                                    )
                                )
                                onSubmit(order) {
                                    notesText = ""
                                    onShowCommissionSummary(summary)
                                }
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 15.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_new_order_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save New Machine Order", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (areaWidthText.isBlank() || areaHeightText.isBlank()) {
                                    errorMsg = strings.areaRequiredError
                                    return@Button
                                }
                                errorMsg = null
                                val resolvedBrand = company.trim().ifBlank { "Any Brand" }
                                val msg = "New Machine Order - Deep Computer Embroidery\n" +
                                    "Company: $resolvedBrand\n" +
                                    "Type: ${strings.machineTypeName(machineType)}\n" +
                                    "Heads: ${safeHeads}H / ${safeNeedles}N\n" +
                                    "Working Area: $areaFormatted\n" +
                                    (if (notesText.isNotBlank()) "Notes: ${notesText.trim()}" else "")
                                ExternalIntents.openWhatsApp(context, msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_order_whatsapp_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.openWhatsAppLink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { Text("Saved New Machine Orders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            when (ordersState) {
                is UiState.Loading -> item { Text("Loading...", modifier = Modifier.padding(8.dp)) }
                is UiState.Error -> item { EmptyRecordCard(ordersState.message) }
                is UiState.Success -> {
                    val list = ordersState.data.filter { it.orderKind == "NEW_MACHINE" }
                    if (list.isEmpty()) {
                        item { EmptyRecordCard(strings.emptyState) }
                    } else {
                        itemsIndexed(items = list, key = { idx, o -> o.id.ifBlank { "new_ord_$idx" } }) { _, order ->
                            SavedCustomOrderCard(order = order, deleteLabel = strings.deleteLabel, onDelete = { onDelete(order.id) })
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PartsOrderTab(
    strings: LocalizedStrings,
    currentUserId: String,
    defaultEmail: String,
    isSignedIn: Boolean,
    onRequireSignIn: () -> Unit,
    ordersState: UiState<List<CustomOrder>>,
    isSaving: Boolean,
    onSubmit: (CustomOrder, () -> Unit) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var condition by remember { mutableStateOf("NEW") }
    var category by remember { mutableStateOf(PartsCategories.all.first()) }
    var itemTitle by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var contactEmail by remember { mutableStateOf(defaultEmail) }
    var contactMobile by remember { mutableStateOf("") }
    var contactAddress by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.partsOrderTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }

                        Text("Condition", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("NEW" to strings.conditionNew, "OLD" to strings.conditionOld, "ANY" to strings.conditionAny).forEach { (code, label) ->
                                FilterChip(
                                    selected = condition == code,
                                    onClick = { condition = code },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("parts_cond_${code.lowercase()}")
                                )
                            }
                        }

                        Text("Category (Saman)", style = MaterialTheme.typography.labelLarge)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PartsCategories.all.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { cat ->
                                        val selected = category == cat
                                        Surface(
                                            onClick = { category = cat },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.secondary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = cat,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                            )
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        OutlinedTextField(
                            value = itemTitle,
                            onValueChange = {
                                itemTitle = it
                                errorMsg = null
                            },
                            label = { Text("Item / Part Name *") },
                            placeholder = { Text("e.g. Dahao Board, Rotary Hook, Servo Motor") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parts_item_input")
                        )

                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { quantityText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Quantity") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = contactEmail,
                            onValueChange = { contactEmail = it; errorMsg = null },
                            label = { Text("${strings.emailLabel} *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contactMobile,
                            onValueChange = { contactMobile = it.take(20); errorMsg = null },
                            label = { Text("${strings.mobileLabel} *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contactAddress,
                            onValueChange = { contactAddress = it; errorMsg = null },
                            label = { Text("${strings.addressLabel} *") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("Machine Model / Details (Optional)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!isSignedIn) {
                            SignInForSubmitBanner(onSignInClick = onRequireSignIn)
                        }

                        if (errorMsg != null) {
                            Text(
                                text = errorMsg ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                val title = itemTitle.trim()
                                if (title.isBlank()) {
                                    errorMsg = "Please enter the part/saman name."
                                    return@Button
                                }
                                errorMsg = null
                                val qty = (quantityText.toIntOrNull() ?: 1).coerceIn(1, 1000)
                                val msg = "Saman / Parts Inquiry - Deep Computer Embroidery\n" +
                                    "Condition: $condition\n" +
                                    "Category: $category\n" +
                                    "Item: $title\n" +
                                    "Qty: $qty\n" +
                                    (if (notesText.isNotBlank()) "Notes: ${notesText.trim()}" else "")
                                ExternalIntents.openWhatsApp(context, msg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 15.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parts_buy_whatsapp_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${strings.buyNowWhatsApp} • ${strings.openWhatsAppLink}", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val title = itemTitle.trim()
                                if (title.isBlank()) {
                                    errorMsg = "Please enter the part/saman name."
                                    return@Button
                                }
                                if (contactEmail.trim().length < 3 || contactMobile.trim().length < 6 || contactAddress.trim().length < 2) {
                                    errorMsg = "ID/Email, Mobile Number, and Address are required to Buy."
                                    return@Button
                                }
                                if (!isSignedIn) {
                                    onRequireSignIn()
                                    return@Button
                                }
                                errorMsg = null
                                val qty = (quantityText.toLongOrNull() ?: 1L).coerceIn(1L, 1000L)
                                onSubmit(
                                    CustomOrder(
                                        userId = currentUserId,
                                        orderKind = "PARTS",
                                        condition = condition,
                                        category = category,
                                        itemTitle = title,
                                        quantity = qty,
                                        contactEmail = contactEmail.trim(),
                                        contactMobile = contactMobile.trim(),
                                        contactAddress = contactAddress.trim(),
                                        notes = notesText.trim(),
                                        status = "OPEN"
                                    )
                                ) {
                                    itemTitle = ""
                                    notesText = ""
                                    quantityText = "1"
                                }
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_parts_order_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Saman Order", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { Text("Saved Saman Orders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            when (ordersState) {
                is UiState.Loading -> item { Text("Loading...", modifier = Modifier.padding(8.dp)) }
                is UiState.Error -> item { EmptyRecordCard(ordersState.message) }
                is UiState.Success -> {
                    val list = ordersState.data.filter { it.orderKind == "PARTS" }
                    if (list.isEmpty()) {
                        item { EmptyRecordCard(strings.emptyState) }
                    } else {
                        itemsIndexed(items = list, key = { idx, o -> o.id.ifBlank { "parts_ord_$idx" } }) { _, order ->
                            SavedCustomOrderCard(order = order, deleteLabel = strings.deleteLabel, onDelete = { onDelete(order.id) })
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SavedCustomOrderCard(
    order: CustomOrder,
    deleteLabel: String,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.itemTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val subtitle = if (order.orderKind == "NEW_MACHINE") {
                        "${order.company} • ${order.heads}H • ${order.areaSize}"
                    } else {
                        "${order.condition} • ${order.category} • Qty ${order.quantity}"
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = deleteLabel)
                }
            }
            if (order.estimatedRate > 0L) {
                MoneyStatRow("Estimated", order.estimatedRate, MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {
                    val msg = "Order Follow-up: ${order.itemTitle} (${order.condition}) ${order.areaSize}".trim()
                    ExternalIntents.openWhatsApp(context, msg)
                },
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("WhatsApp", fontWeight = FontWeight.Bold)
            }
        }
    }
}
