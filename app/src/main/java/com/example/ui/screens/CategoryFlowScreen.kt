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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalizedStrings
import com.example.model.BuyRequest
import com.example.model.ConditionChoice
import com.example.model.CustomOrder
import com.example.model.FlowAction
import com.example.model.MainCategory
import com.example.model.SellListing
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalIntents

/**
 * Strictly isolated category drill-down:
 * Category (Aari / Multi / Saman) -> Condition (New / Old) -> Action (Buy / Sell) -> Clean Form -> Submit to Owner.
 * Zero cross-mixing between Aari, Multi, New, Old, Buy, Sell, or Saman.
 */
@Composable
fun CategoryFlowScreen(
    category: MainCategory,
    strings: LocalizedStrings,
    currentUserId: String,
    defaultName: String,
    defaultEmail: String,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onRequireSignIn: () -> Unit,
    onSubmitCustomOrder: (CustomOrder, () -> Unit) -> Unit,
    onSubmitBuyRequest: (BuyRequest, () -> Unit) -> Unit,
    onSubmitSellListing: (SellListing, () -> Unit) -> Unit,
    onAskAiScoped: (String) -> Unit,
    onBackToHome: () -> Unit,
    initialCondition: ConditionChoice? = null,
    initialAction: FlowAction? = null
) {
    val context = LocalContext.current
    var condition by remember(category, initialCondition) { mutableStateOf(initialCondition) }
    var action by remember(category, initialCondition, initialAction) { mutableStateOf(initialAction) }
    var submittedTitle by remember(category, condition, action) { mutableStateOf<String?>(null) }

    fun handleBackStep() {
        when {
            submittedTitle != null -> {
                submittedTitle = null
                action = initialAction
                condition = initialCondition
            }
            initialCondition == null && initialAction != null && condition != null -> {
                condition = null
            }
            action != null && action != initialAction -> {
                action = null
            }
            condition != null && condition != initialCondition -> {
                condition = null
            }
            else -> onBackToHome()
        }
    }

    BackHandler(enabled = submittedTitle != null || condition != initialCondition || action != initialAction) {
        handleBackStep()
    }

    val breadcrumb = buildString {
        append(category.displayLabel)
        condition?.let { append(" • ${it.displayLabel}") }
        action?.let { append(" • ${it.displayLabel}") }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { handleBackStep() },
                        modifier = Modifier.testTag("cat_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = breadcrumb,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            val prompt = when {
                                condition == null -> "Tell me only about ${category.displayLabel} embroidery machines."
                                action == null -> "Tell me only about ${condition!!.displayLabel} ${category.displayLabel} embroidery machines."
                                else -> "Tell me only about ${action!!.displayLabel} ${condition!!.displayLabel} ${category.displayLabel} embroidery machines."
                            }
                            onAskAiScoped(prompt)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("cat_ask_ai_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Ask AI", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ask AI", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            if (submittedTitle != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submission_success_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                            Text("Submitted Successfully", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = submittedTitle ?: "",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Your request and contact details are private and visible only to the Deep Embroidery owner.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    ExternalIntents.openWhatsApp(context, "Hi, I just submitted: ${submittedTitle ?: ""}")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Message on WhatsApp", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    submittedTitle = null
                                    action = null
                                    condition = null
                                    onBackToHome()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Back to Home")
                            }
                        }
                    }
                }
            } else if (condition == null) {
                item {
                    Text(
                        text = if (category == MainCategory.PARTS) "Select Saman Type" else "Select New or Old ${category.displayLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    BigChoiceCard(
                        title = "New ${category.displayLabel}",
                        subtitle = when (category) {
                            MainCategory.AARI -> "1 to 39 Head • Enter your own Length × Width area"
                            MainCategory.MULTI -> "1 to 24 Head • Enter your own Length × Width area"
                            MainCategory.PARTS -> "Brand new Electronic & Mechanical parts • Buy or Wholesale Sell"
                            MainCategory.KARIGAR -> "Multi & Aari Karigar • Kaam Chahiye / Karigar Chahiye"
                        },
                        icon = Icons.Rounded.FiberNew,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tag = "cat_choice_new",
                        onClick = { condition = ConditionChoice.NEW }
                    )
                }
                item {
                    BigChoiceCard(
                        title = "Old ${category.displayLabel}",
                        subtitle = when (category) {
                            MainCategory.AARI -> "Buy or Sell old Aari only (1 to 39 Head)"
                            MainCategory.MULTI -> "Buy or Sell old Multi only (1 to 24 Head)"
                            MainCategory.PARTS -> "Used Electronic & Mechanical parts • Buy or Sell"
                            MainCategory.KARIGAR -> "Multi & Aari Karigar • Kaam Chahiye / Karigar Chahiye"
                        },
                        icon = Icons.Rounded.History,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        tag = "cat_choice_old",
                        onClick = { condition = ConditionChoice.OLD }
                    )
                }
            } else if (category == MainCategory.PARTS && action == null) {
                item {
                    Text(
                        text = "What do you want to do with ${condition!!.displayLabel} Saman / Parts? (Electronic & Mechanical)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    BigChoiceCard(
                        title = "Buy ${condition!!.displayLabel} Saman",
                        subtitle = "Electronic & Mechanical parts • Image, Model & Budget",
                        icon = Icons.Rounded.ShoppingCart,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tag = "cat_action_buy",
                        onClick = { action = FlowAction.BUY }
                    )
                }
                item {
                    BigChoiceCard(
                        title = "Sell ${condition!!.displayLabel} Saman (Wholesale / Single)",
                        subtitle = "Electronic & Mechanical parts • Wholesale or Retail Sell",
                        icon = Icons.Rounded.Sell,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        tag = "cat_action_sell",
                        onClick = { action = FlowAction.SELL }
                    )
                }
            } else if (category == MainCategory.PARTS) {
                item {
                    PartsCategoryForm(
                        condition = condition!!,
                        action = action!!,
                        strings = strings,
                        currentUserId = currentUserId,
                        defaultEmail = defaultEmail,
                        isSignedIn = isSignedIn,
                        isSaving = isSaving,
                        onRequireSignIn = onRequireSignIn,
                        onSubmit = onSubmitCustomOrder,
                        onSubmitted = { submittedTitle = it }
                    )
                }
            } else if (condition == ConditionChoice.NEW) {
                item {
                    NewMachineCategoryForm(
                        category = category,
                        strings = strings,
                        currentUserId = currentUserId,
                        defaultEmail = defaultEmail,
                        isSignedIn = isSignedIn,
                        isSaving = isSaving,
                        onRequireSignIn = onRequireSignIn,
                        onSubmit = onSubmitCustomOrder,
                        onSubmitted = { submittedTitle = it }
                    )
                }
            } else if (action == null) {
                item {
                    Text(
                        text = "What do you want to do with Old ${category.displayLabel}?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    BigChoiceCard(
                        title = "Buy Old ${category.displayLabel}",
                        subtitle = "Only Old ${category.displayLabel} buying form",
                        icon = Icons.Rounded.ShoppingCart,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tag = "cat_action_buy",
                        onClick = { action = FlowAction.BUY }
                    )
                }
                item {
                    BigChoiceCard(
                        title = "Sell Old ${category.displayLabel}",
                        subtitle = "Only Old ${category.displayLabel} selling form with Photo / Video",
                        icon = Icons.Rounded.Sell,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        tag = "cat_action_sell",
                        onClick = { action = FlowAction.SELL }
                    )
                }
            } else if (action == FlowAction.BUY) {
                item {
                    OldBuyCategoryForm(
                        category = category,
                        strings = strings,
                        currentUserId = currentUserId,
                        defaultName = defaultName,
                        defaultEmail = defaultEmail,
                        isSignedIn = isSignedIn,
                        isSaving = isSaving,
                        onRequireSignIn = onRequireSignIn,
                        onSubmit = onSubmitBuyRequest,
                        onSubmitted = { submittedTitle = it }
                    )
                }
            } else {
                item {
                    OldSellCategoryForm(
                        category = category,
                        strings = strings,
                        currentUserId = currentUserId,
                        defaultName = defaultName,
                        defaultEmail = defaultEmail,
                        isSignedIn = isSignedIn,
                        isSaving = isSaving,
                        onRequireSignIn = onRequireSignIn,
                        onSubmit = onSubmitSellListing,
                        onSubmitted = { submittedTitle = it }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun BigChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = contentColor)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.85f))
            }
        }
    }
}
