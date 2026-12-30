package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ai.AssistantStatus
import com.example.ai.ChatMessage
import com.example.i18n.LocalizedStrings
import com.example.ui.screens.AiAssistantScreen
import kotlin.math.roundToInt

/**
 * Always-visible, un-hideable, freely draggable floating AI Assistant orb.
 * Users can drag it anywhere (up, down, left, right) across any screen, and
 * tap it to chat with the live Gemini AI Assistant without losing their current screen.
 * Uses pure in-window overlays (no blocking Dialog windows) so touches and Back always stay responsive.
 */
@Composable
fun FloatingAiOverlay(
    strings: LocalizedStrings,
    bubbleMessage: String?,
    isChatOpen: Boolean,
    messages: List<ChatMessage>,
    status: AssistantStatus,
    onOrbClick: () -> Unit,
    onDismissChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onOpenNewOrder: () -> Unit,
    onOpenParts: () -> Unit,
    onOpenCatalog: () -> Unit
) {
    val density = LocalDensity.current
    val orbSizeDp = 62.dp
    val orbSizePx = with(density) { orbSizeDp.toPx() }
    val marginPx = with(density) { 12.dp.toPx() }
    val bottomSafePx = with(density) { 96.dp.toPx() }

    // Pure nullable position — never mutated during composition!
    var userOffsetX by remember { mutableStateOf<Float?>(null) }
    var userOffsetY by remember { mutableStateOf<Float?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(10f)
    ) {
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }

        val minX = marginPx
        val maxX = (maxW - orbSizePx - marginPx).coerceAtLeast(minX)
        val minY = marginPx + with(density) { 48.dp.toPx() }
        val maxY = (maxH - orbSizePx - bottomSafePx).coerceAtLeast(minY)

        val latestMinX by rememberUpdatedState(minX)
        val latestMaxX by rememberUpdatedState(maxX)
        val latestMinY by rememberUpdatedState(minY)
        val latestMaxY by rememberUpdatedState(maxY)

        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary
        val orbGradient = remember(primaryColor, tertiaryColor) {
            Brush.linearGradient(colors = listOf(primaryColor, tertiaryColor))
        }
        val gapPx = remember(density) { with(density) { 8.dp.toPx() } }
        val bubblePadYPx = remember(density) { with(density) { 10.dp.toPx() } }
        val orbOnRight by remember(maxW, orbSizePx, minX, maxX) {
            derivedStateOf {
                val curX = (userOffsetX ?: maxX).coerceIn(minX, maxX)
                (curX + orbSizePx / 2f) >= (maxW / 2f)
            }
        }
        val maxBubbleWidthDp = remember(maxW, orbSizePx, marginPx, gapPx, density) {
            with(density) { ((maxW * 0.62f) - marginPx).coerceAtLeast(120f).toDp() }.coerceAtMost(210.dp)
        }

        // Optional proactive speech tooltip beside the orb (never covers mid-screen form buttons or clips off-edge!)
        if (!bubbleMessage.isNullOrBlank() && !isChatOpen) {
            Surface(
                onClick = onOrbClick,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(if (orbOnRight) Alignment.TopEnd else Alignment.TopStart)
                    .offset {
                        val curX = (userOffsetX ?: latestMaxX).coerceIn(latestMinX, latestMaxX)
                        val curY = (userOffsetY ?: latestMaxY).coerceIn(latestMinY, latestMaxY)
                        val xOff = if (orbOnRight) -(maxW - curX + gapPx) else curX + orbSizePx + gapPx
                        val yOff = (curY + bubblePadYPx).coerceIn(latestMinY, latestMaxY)
                        IntOffset(xOff.roundToInt(), yOff.roundToInt())
                    }
                    .widthIn(max = maxBubbleWidthDp)
                    .testTag("floating_ai_bubble")
            ) {
                Text(
                    text = bubbleMessage,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Always-visible, un-hideable AI Assistant Orb (strict 62dp touch target, GPU-only drag!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset {
                    val curX = (userOffsetX ?: latestMaxX).coerceIn(latestMinX, latestMaxX)
                    val curY = (userOffsetY ?: latestMaxY).coerceIn(latestMinY, latestMaxY)
                    IntOffset(curX.roundToInt(), curY.roundToInt())
                }
                .size(orbSizeDp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            if (userOffsetX == null) userOffsetX = latestMaxX
                            if (userOffsetY == null) userOffsetY = latestMaxY
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val curX = userOffsetX ?: latestMaxX
                            val curY = userOffsetY ?: latestMaxY
                            userOffsetX = (curX + dragAmount.x).coerceIn(latestMinX, latestMaxX)
                            userOffsetY = (curY + dragAmount.y).coerceIn(latestMinY, latestMaxY)
                        }
                    )
                }
                .shadow(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(orbGradient)
                .clickable(onClick = onOrbClick)
                .testTag("floating_ai_orb")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Assistant",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "AI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
    }

    // Pure in-window Floating AI Chat Overlay (instant open/close, Back & scrim tap dismiss cleanly!)
    if (isChatOpen) {
        BackHandler(onBack = onDismissChat)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(15f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissChat
                    )
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 20.dp)
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("floating_ai_chat_dialog")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.assistantTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = onDismissChat,
                            modifier = Modifier.testTag("floating_ai_chat_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Minimize AI chat")
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AiAssistantScreen(
                            strings = strings,
                            messages = messages,
                            status = status,
                            onSendMessage = onSendMessage,
                            onRetry = onRetry,
                            onClearChat = onClearChat,
                            onOpenNewOrder = {
                                onDismissChat()
                                onOpenNewOrder()
                            },
                            onOpenParts = {
                                onDismissChat()
                                onOpenParts()
                            },
                            onOpenCatalog = {
                                onDismissChat()
                                onOpenCatalog()
                            }
                        )
                    }
                }
            }
        }
    }
}
