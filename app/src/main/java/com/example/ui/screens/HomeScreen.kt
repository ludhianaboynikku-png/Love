package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.i18n.LocalizedStrings
import com.example.model.MachineType
import com.example.model.MainCategory
import com.example.model.PricingEngine
import com.example.model.PublicMachineItem
import com.example.ui.components.EmbroideryDrawableImage
import com.example.ui.components.EmptyRecordCard
import com.example.ui.components.OwnerConnectStrip
import com.example.ui.components.PublicMachineCard
import com.example.ui.components.PublicMachineDetailOverlay
import com.example.ui.theme.MachineBackdropNavy
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalIntents

/**
 * Clean, unmixed Home dashboard:
 * - Top Area / Machine Search bar showing ONLY photo, video, category, machine info & area (ZERO party PII)
 * - Hero banner + Inline AI Assistant bar + green WhatsApp pill
 * - 3 strictly separate category doors: Aari Machine, Multi Machine, Saman / Parts
 * - Rate Calculator link
 */
@Composable
fun HomeScreen(
    strings: LocalizedStrings,
    publicMachines: List<PublicMachineItem> = emptyList(),
    onSelectCategory: (MainCategory) -> Unit,
    onNavigateQuote: () -> Unit,
    onAskAi: (String) -> Unit = {},
    onOpenBuyHub: () -> Unit = {},
    onOpenSellHub: () -> Unit = {},
    onOpenKaamChahiye: () -> Unit = {},
    onOpenStaffChahiye: () -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var quickAiText by remember { mutableStateOf("") }
    var previewItem by remember { mutableStateOf<PublicMachineItem?>(null) }

    val searchableCatalog = remember(publicMachines) {
        val baseCatalog = PricingEngine.officialPriceList.mapIndexed { idx, p ->
            PublicMachineItem(
                id = "cat_$idx",
                ownerUid = "official",
                category = if (p.machineType == MachineType.AARI) "AARI" else "MULTI",
                machineType = p.machineType.code,
                condition = "NEW",
                title = p.title,
                company = "Any Brand",
                heads = p.heads.toLong(),
                needles = p.needles.toLong(),
                year = 2025L,
                areaSize = p.area,
                rateInr = p.newPriceInr
            )
        }
        publicMachines + baseCatalog
    }

    val trimmedQuery = searchQuery.trim()
    val filteredResults = remember(trimmedQuery, searchableCatalog) {
        if (trimmedQuery.isBlank()) {
            emptyList()
        } else {
            val tokens = trimmedQuery.lowercase().split(" ", "×", "x", "*").filter { it.isNotBlank() }
            searchableCatalog.filter { item ->
                val haystack = "${item.title} ${item.category} ${item.machineType} ${item.condition} ${item.heads}h ${item.company} ${item.areaSize}".lowercase()
                tokens.all { tok -> haystack.contains(tok) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Area / Category Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search Area, Aari, Multi, Head…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("home_search_clear_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_area_search_input")
                )
            }

            if (trimmedQuery.isNotBlank()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Results for \"$trimmedQuery\" (${filteredResults.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Text("Photo, Model, Area & Rate Only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (filteredResults.isEmpty()) {
                    item {
                        EmptyRecordCard("No matching machines found for \"$trimmedQuery\". Try searching Aari, Multi, or an area size.")
                    }
                } else {
                    items(items = filteredResults, key = { it.id.ifBlank { it.hashCode().toString() } }) { item ->
                        PublicMachineCard(
                            item = item,
                            onCardClick = { previewItem = item },
                            onAskAiAboutItem = onAskAi
                        )
                    }
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MachineBackdropNavy),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MachineBackdropNavy)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.42f)
                                    .background(MachineBackdropNavy),
                                contentAlignment = Alignment.Center
                            ) {
                                EmbroideryDrawableImage(
                                    resId = R.drawable.deep_machine_logo_hd_1798620190107,
                                    contentDescription = strings.brandName,
                                    contentScale = ContentScale.Fit,
                                    maxPx = 720,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(MachineBackdropNavy, Color(0xFF061526))
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = strings.brandName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.assistantTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = { ExternalIntents.openWhatsApp(context) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = WhatsAppGreen,
                                    modifier = Modifier.testTag("home_whatsapp_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                                            contentDescription = strings.openWhatsAppLink,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "WhatsApp",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = quickAiText,
                                    onValueChange = { quickAiText = it },
                                    placeholder = { Text(strings.assistantHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            onAskAi(quickAiText.trim())
                                            quickAiText = ""
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_ai_input")
                                )
                                Button(
                                    onClick = {
                                        onAskAi(quickAiText.trim())
                                        quickAiText = ""
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_ai_send_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = strings.assistantTitle
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenBuyHub)
                                .testTag("home_buy_card"),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 3.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCart,
                                    contentDescription = "Buy",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = strings.navBuy,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Machines & Rate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenSellHub)
                                .testTag("home_sell_card"),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.tertiary,
                            shadowElevation = 3.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sell,
                                    contentDescription = "Sell",
                                    tint = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = strings.navSell,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Private to Owner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiary.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Select Category",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    CategoryEntryCard(
                        title = "Aari Machine",
                        subtitle = "Only Aari • New / Old • Buy / Sell • 1–39 Head",
                        icon = Icons.Rounded.PrecisionManufacturing,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tag = "cat_aari_card",
                        onClick = { onSelectCategory(MainCategory.AARI) }
                    )
                }

                item {
                    CategoryEntryCard(
                        title = "Multi Machine",
                        subtitle = "Only Multi • New / Old • Buy / Sell • 1–24 Head",
                        icon = Icons.Rounded.GridView,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        tag = "cat_multi_card",
                        onClick = { onSelectCategory(MainCategory.MULTI) }
                    )
                }

                item {
                    CategoryEntryCard(
                        title = "Saman / Parts",
                        subtitle = "Only Spare Parts • New / Old Saman",
                        icon = Icons.Rounded.Build,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        tag = "cat_parts_card",
                        onClick = { onSelectCategory(MainCategory.PARTS) }
                    )
                }

                item {
                    CategoryEntryCard(
                        title = "Kaam Chahiye",
                        subtitle = "Karigar • Operator • Helper (Multi & Aari) • Kitne Bande Kaam Karenge",
                        icon = Icons.Rounded.Engineering,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tag = "cat_kaam_chahiye_card",
                        onClick = onOpenKaamChahiye
                    )
                }

                item {
                    CategoryEntryCard(
                        title = "Staff Chahiye",
                        subtitle = "Need Karigar / Operator / Helper (Multi & Aari) • Kitne Bande Chahiye",
                        icon = Icons.Rounded.Groups,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        tag = "cat_staff_chahiye_card",
                        onClick = onOpenStaffChahiye
                    )
                }

                item {
                    CategoryEntryCard(
                        title = strings.quickQuote,
                        subtitle = "Check machine rate calculator",
                        icon = Icons.Rounded.Calculate,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tag = "home_quick_quote",
                        onClick = onNavigateQuote
                    )
                }

                item {
                    OwnerConnectStrip(strings = strings)
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    // Strictly zero-PII detail overlay: Image/Video, Model, Area, Rate, Ask AI & WhatsApp ONLY.
    previewItem?.let { item ->
        PublicMachineDetailOverlay(
            item = item,
            onAskAiAboutItem = onAskAi,
            onDismiss = { previewItem = null }
        )
    }
}

@Composable
private fun CategoryEntryCard(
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
