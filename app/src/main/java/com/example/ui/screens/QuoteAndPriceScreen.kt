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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.LocalizedStrings
import com.example.model.AariAreas
import com.example.model.MachineType
import com.example.model.PricingEngine
import com.example.model.Quotation
import com.example.ui.CommissionSummaryData
import com.example.ui.CommissionSummarySource
import com.example.ui.UiState
import com.example.ui.components.CustomerAreaInput
import com.example.ui.components.EmbroideryDrawableImage
import com.example.ui.components.EmptyRecordCard
import com.example.ui.components.MachineTypeChipRow
import com.example.ui.components.MoneyStatRow
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalIntents
import kotlin.math.roundToInt

@Composable
fun QuoteAndPriceScreen(
    strings: LocalizedStrings,
    currentUserId: String,
    defaultCustomerName: String,
    quotationsState: UiState<List<Quotation>>,
    isSaving: Boolean,
    onSaveQuote: (Quotation, () -> Unit) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onShowCommissionSummary: (CommissionSummaryData) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Quote Generator, 1 = Price List, 2 = Saved
    val context = LocalContext.current

    var machineType by remember { mutableStateOf(MachineType.MULTI) }
    var areaLengthText by remember { mutableStateOf("") }
    var areaWidthText by remember { mutableStateOf("") }
    var altAreaLengthText by remember { mutableStateOf("") }
    var altAreaWidthText by remember { mutableStateOf("") }
    val aariArea = remember(areaLengthText, areaWidthText, altAreaLengthText, altAreaWidthText) {
        if (areaLengthText.isNotBlank() && areaWidthText.isNotBlank()) {
            buildString {
                append("${areaLengthText.trim()} × ${areaWidthText.trim()} mm")
                if (altAreaLengthText.isNotBlank() && altAreaWidthText.isNotBlank()) {
                    append(" (Alt: ${altAreaLengthText.trim()} × ${altAreaWidthText.trim()} mm)")
                }
            }.take(120)
        } else {
            ""
        }
    }
    var heads by remember { mutableIntStateOf(12) }
    var needles by remember { mutableIntStateOf(9) }
    var ageYears by remember { mutableIntStateOf(0) }
    var modelLabel by remember { mutableStateOf("") }
    var customRateText by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf(defaultCustomerName) }

    val customRateLong = remember(customRateText) {
        customRateText.filter(Char::isDigit).toLongOrNull()
    }
    val quote by remember(machineType, heads, needles, ageYears, aariArea, customRateLong) {
        derivedStateOf {
            PricingEngine.calculateQuote(
                machineType = machineType,
                heads = heads,
                needles = needles,
                ageYears = ageYears,
                aariArea = if (machineType == MachineType.AARI) aariArea else "",
                customRateOverride = customRateLong
            )
        }
    }

    val effectiveLabel = modelLabel.ifBlank {
        "${heads}H ${needles}N ${strings.machineTypeName(machineType)}" +
            if (ageYears == 0) " (New)" else " (${ageYears}y Used)"
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(strings.quotationTitle.substringBefore(" "), strings.priceListTitle.substringAfterLast(" "), strings.savedQuotes.substringBefore(" "))
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = subTab == idx,
                            onClick = { subTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                            modifier = Modifier.testTag("quote_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            when (subTab) {
                0 -> {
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
                                Text(
                                    text = strings.quotationTitle,
                                    style = MaterialTheme.typography.titleLarge
                                )

                                OutlinedTextField(
                                    value = modelLabel,
                                    onValueChange = { modelLabel = it },
                                    label = { Text(strings.modelLabel) },
                                    placeholder = { Text("e.g. Tajima / Feiya 12H 2024") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Category", style = MaterialTheme.typography.labelLarge)
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = machineType == MachineType.AARI,
                                        onClick = { machineType = MachineType.AARI },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                                    ) { Text("Aari (1–39H)", maxLines = 1) }
                                    SegmentedButton(
                                        selected = machineType != MachineType.AARI,
                                        onClick = {
                                            machineType = MachineType.MULTI
                                            if (heads > 24) heads = 24
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                                    ) { Text("Multi (1–24H)", maxLines = 1) }
                                }

                                if (machineType != MachineType.AARI) {
                                    Text("Multi Type", style = MaterialTheme.typography.labelLarge)
                                    MachineTypeChipRow(
                                        types = MachineType.multiOnlyTypes,
                                        selected = machineType,
                                        strings = strings,
                                        onSelect = { machineType = it }
                                    )
                                }

                                CustomerAreaInput(
                                    lengthText = areaLengthText,
                                    widthText = areaWidthText,
                                    onLengthChange = { areaLengthText = it },
                                    onWidthChange = { areaWidthText = it },
                                    lengthTag = "quote_area_length",
                                    widthTag = "quote_area_width",
                                    altLengthText = altAreaLengthText,
                                    altWidthText = altAreaWidthText,
                                    onAltLengthChange = { altAreaLengthText = it },
                                    onAltWidthChange = { altAreaWidthText = it }
                                )

                                val headList = if (machineType == MachineType.AARI) AariAreas.aariHeadOptions else AariAreas.multiHeadOptions
                                Text("${strings.headsLabel}: $heads", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    headList.forEach { h ->
                                        FilterChip(
                                            selected = heads == h,
                                            onClick = { heads = h },
                                            label = { Text("${h}H") }
                                        )
                                    }
                                }

                                Text("${strings.needlesLabel}: $needles", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AariAreas.needleOptions.forEach { n ->
                                        FilterChip(
                                            selected = needles == n,
                                            onClick = { needles = n },
                                            label = { Text("${n}N") }
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = "${strings.ageYearsLabel}: ${if (ageYears == 0) "Brand New (0 yr)" else "$ageYears yr"}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Slider(
                                        value = ageYears.toFloat(),
                                        onValueChange = { ageYears = it.roundToInt() },
                                        valueRange = 0f..15f,
                                        steps = 14
                                    )
                                }

                                OutlinedTextField(
                                    value = customRateText,
                                    onValueChange = { customRateText = it.filter(Char::isDigit).take(10) },
                                    label = { Text(strings.customRateLabel) },
                                    prefix = { Text("₹ ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = customerName,
                                    onValueChange = { customerName = it },
                                    label = { Text(strings.nameLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = effectiveLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                MoneyStatRow(strings.newPriceLabel, quote.newPriceBase)
                                Text(
                                    text = PricingEngine.RATE_DISCLAIMER,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = PricingEngine.SLOW_SPEED_NOTE,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                                MoneyStatRow(
                                    strings.calculatedRateLabel,
                                    quote.depreciatedRate,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    emphasize = true
                                )
                                if (customRateLong != null && customRateLong > 0L) {
                                    MoneyStatRow(
                                        strings.customRateLabel,
                                        customRateLong,
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        emphasize = true
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val savedQuote = Quotation(
                                            userId = currentUserId,
                                            modelLabel = effectiveLabel,
                                            machineType = machineType.code,
                                            aariArea = if (machineType == MachineType.AARI) aariArea else "",
                                            heads = heads.toLong(),
                                            needles = needles.toLong(),
                                            newPriceBase = quote.newPriceBase,
                                            machineAgeYears = ageYears.toLong(),
                                            calculatedPrice = quote.depreciatedRate,
                                            customRate = customRateLong ?: 0L,
                                            commissionAmount = quote.commissionAmount,
                                            totalPayable = quote.totalBuyerPayable,
                                            customerName = customerName
                                        )
                                        val summary = CommissionSummaryData(
                                            source = CommissionSummarySource.QUOTE,
                                            referenceTitle = effectiveLabel,
                                            machineAmount = quote.effectiveRate,
                                            commissionAmount = quote.commissionAmount,
                                            details = listOf(
                                                strings.machineTypeLabel to strings.machineTypeName(machineType),
                                                strings.headsLabel to "${heads}H / ${needles}N",
                                                strings.ageYearsLabel to if (ageYears == 0) "New" else "$ageYears yr",
                                                strings.nameLabel to customerName
                                            )
                                        )
                                        onSaveQuote(savedQuote) {
                                            onShowCommissionSummary(summary)
                                        }
                                    },
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(vertical = 14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("save_quotation_button")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.saveQuote, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        val msg = buildString {
                                            append("Deep Computer Embroidery Quotation\n")
                                            append("Model: $effectiveLabel\n")
                                            if (aariArea.isNotBlank()) append("Area: $aariArea\n")
                                            append("New High Speed Base: ${ExternalIntents.formatInr(quote.newPriceBase)} (${PricingEngine.RATE_DISCLAIMER})\n")
                                            append("${PricingEngine.SLOW_SPEED_NOTE}\n")
                                            append("Calculated Rate: ${ExternalIntents.formatInr(quote.effectiveRate)}\n")
                                            if (customerName.isNotBlank()) append("Customer: $customerName")
                                        }
                                        ExternalIntents.openWhatsApp(context, msg)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WhatsAppGreen,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.shareWhatsApp, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = PricingEngine.RATE_DISCLAIMER,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = PricingEngine.SLOW_SPEED_NOTE,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                    items(PricingEngine.officialPriceList) { item ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EmbroideryDrawableImage(
                                        resId = if (item.machineType == MachineType.AARI) {
                                            R.drawable.img_machine_aari_1798614257636
                                        } else {
                                            R.drawable.img_machine_multi_1798614254579
                                        },
                                        contentDescription = item.title,
                                        maxPx = 220,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${strings.machineTypeName(item.machineType)} • ${item.heads}H / ${item.needles}N • ${item.area}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                MoneyStatRow(strings.newPriceLabel, item.newPriceInr, MaterialTheme.colorScheme.primary)
                                Text(
                                    text = PricingEngine.RATE_DISCLAIMER,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.usedRangeLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "${ExternalIntents.formatInr(item.usedPriceLowInr)} – ${ExternalIntents.formatInr(item.usedPriceHighInr)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    when (quotationsState) {
                        is UiState.Loading -> item {
                            Surface(shape = RoundedCornerShape(14.dp)) {
                                Text("Loading...", modifier = Modifier.padding(16.dp))
                            }
                        }
                        is UiState.Error -> item {
                            EmptyRecordCard(quotationsState.message)
                        }
                        is UiState.Success -> {
                            val list = quotationsState.data
                            if (list.isEmpty()) {
                                item { EmptyRecordCard(strings.emptyState) }
                            } else {
                                itemsIndexed(
                                    items = list,
                                    key = { idx, q -> q.id.ifBlank { "quote_local_$idx" } }
                                ) { _, q ->
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(q.modelLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        strings.machineTypeName(MachineType.fromCode(q.machineType)),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteQuote(q.id) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteLabel)
                                                }
                                            }
                                            MoneyStatRow(strings.calculatedRateLabel, q.calculatedPrice, MaterialTheme.colorScheme.primary, true)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    val amt = if (q.customRate > 0L) q.customRate else q.calculatedPrice
                                                    onShowCommissionSummary(
                                                        CommissionSummaryData(
                                                            source = CommissionSummarySource.QUOTE,
                                                            referenceTitle = q.modelLabel,
                                                            machineAmount = amt,
                                                            commissionAmount = q.commissionAmount,
                                                            details = listOf(
                                                                strings.machineTypeLabel to strings.machineTypeName(MachineType.fromCode(q.machineType)),
                                                                strings.headsLabel to "${q.heads}H / ${q.needles}N",
                                                                strings.nameLabel to q.customerName
                                                            )
                                                        )
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(strings.proceedPayment)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
