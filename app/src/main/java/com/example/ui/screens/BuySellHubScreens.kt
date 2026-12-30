package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ConditionChoice
import com.example.model.FlowAction
import com.example.model.MainCategory
import com.example.model.PublicMachineItem
import com.example.ui.components.EmptyRecordCard
import com.example.ui.components.PublicMachineCard
import com.example.ui.components.PublicMachineDetailOverlay

/**
 * Dedicated BUY-only screen.
 * Viewers see ONLY machine image, model/specs, area size, and rate (INR),
 * plus direct Ask AI and WhatsApp buttons — ZERO party mobile, Gmail, address, or location.
 */
@Composable
fun BuyHubScreen(
    publicMachines: List<PublicMachineItem>,
    onStartBuyCategory: (MainCategory, ConditionChoice?, FlowAction?) -> Unit,
    onAskAi: (String) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterCat by remember { mutableStateOf("ALL") } // ALL, AARI, MULTI
    var previewItem by remember { mutableStateOf<PublicMachineItem?>(null) }

    BackHandler(enabled = previewItem == null, onBack = onBack)

    val filtered = remember(publicMachines, searchQuery, filterCat) {
        val q = searchQuery.trim().lowercase()
        publicMachines.filter { item ->
            val catOk = filterCat == "ALL" || item.category.equals(filterCat, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.company.lowercase().contains(q) ||
                item.areaSize.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                "${item.heads}".contains(q) ||
                (item.rateInr > 0L && "${item.rateInr}".contains(q))
            catOk && queryOk
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("buy_hub_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("buy_hub_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Buy Machine / Saman", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Image • Model • Area • Rate only",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = { onAskAi("I want to buy an embroidery machine. Please guide me with options and rates.") },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Submit Private Buy Requirement (Owner Only)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                HubDoorCard(
                    title = "Buy Aari Machine",
                    subtitle = "1 to 39 Head • Enter your Area & Budget",
                    icon = Icons.Rounded.PrecisionManufacturing,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    tag = "buy_hub_aari",
                    onClick = { onStartBuyCategory(MainCategory.AARI, null, null) }
                )
            }

            item {
                HubDoorCard(
                    title = "Buy Multi Machine",
                    subtitle = "1 to 24 Head • Enter your Area & Budget",
                    icon = Icons.Rounded.GridView,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tag = "buy_hub_multi",
                    onClick = { onStartBuyCategory(MainCategory.MULTI, null, null) }
                )
            }

            item {
                HubDoorCard(
                    title = "Buy Saman / Parts",
                    subtitle = "New or Old • Electronic & Mechanical parts",
                    icon = Icons.Rounded.Build,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    tag = "buy_hub_parts",
                    onClick = { onStartBuyCategory(MainCategory.PARTS, null, FlowAction.BUY) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Available Machines (Photo • Model • Area • Rate)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "12H High Speed Multi approx ₹14 Lakh + GST • Rates vary with Dollar (USD). Slow speed / normal not coming from China right now, so they are cheaper.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search model, area, heads, or rate...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buy_hub_search")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "AARI" to "Aari", "MULTI" to "Multi").forEach { (code, label) ->
                        FilterChip(
                            selected = filterCat == code,
                            onClick = { filterCat = code },
                            label = { Text(label) },
                            modifier = Modifier.testTag("buy_filter_$code")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyRecordCard("No machines listed yet for this filter. Submit a Buy requirement above or tap WhatsApp / Ask AI.")
                }
            } else {
                items(items = filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { item ->
                    PublicMachineCard(
                        item = item,
                        onCardClick = { previewItem = item },
                        onAskAiAboutItem = onAskAi
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    previewItem?.let { item ->
        PublicMachineDetailOverlay(
            item = item,
            onAskAiAboutItem = onAskAi,
            onDismiss = { previewItem = null }
        )
    }
}

/**
 * Dedicated SELL-only screen.
 * Sellers enter machine photo/video, model, area, asking rate, and private contact details.
 * Private details go strictly to the owner's in-app inbox; buyers see ONLY image, model, area & rate.
 */
@Composable
fun SellHubScreen(
    onStartSellCategory: (MainCategory, ConditionChoice?, FlowAction?) -> Unit,
    onAskAi: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("sell_hub_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("sell_hub_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sell Machine / Saman", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Add photo, model, area & rate",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = { onAskAi("I want to sell my old embroidery machine. What details should I enter?") },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "100% Privacy: Your mobile number, Gmail, address & location are saved strictly for the owner inside this app. Buyers see ONLY machine photo, model, area & rate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            item {
                HubDoorCard(
                    title = "Sell Old Aari Machine",
                    subtitle = "1 to 39 Head • Photo/Video, Area & Rate",
                    icon = Icons.Rounded.PrecisionManufacturing,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    tag = "sell_hub_aari",
                    onClick = { onStartSellCategory(MainCategory.AARI, ConditionChoice.OLD, FlowAction.SELL) }
                )
            }

            item {
                HubDoorCard(
                    title = "Sell Old Multi Machine",
                    subtitle = "1 to 24 Head • Photo/Video, Area & Rate",
                    icon = Icons.Rounded.GridView,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tag = "sell_hub_multi",
                    onClick = { onStartSellCategory(MainCategory.MULTI, ConditionChoice.OLD, FlowAction.SELL) }
                )
            }

            item {
                HubDoorCard(
                    title = "Sell Saman / Parts (Wholesale / Single)",
                    subtitle = "New or Old • Electronic & Mechanical parts",
                    icon = Icons.Rounded.Build,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    tag = "sell_hub_parts",
                    onClick = { onStartSellCategory(MainCategory.PARTS, null, FlowAction.SELL) }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HubDoorCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        color = containerColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = contentColor)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.85f))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
