package com.zeroxapp.mynotes.ai.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AISuggestion(val label: String, val prompt: String, val emoji: String)

@Composable
fun AIHomeCard(
    modifier: Modifier = Modifier,
    onOpenChat: (String?) -> Unit
) {
    val suggestions = listOf(
        AISuggestion("Summarize Notes", "Give me a quick summary of the most important things I should know from my recent notes", "📝"),
        AISuggestion("Study Guide", "Create a study guide and key concepts for my recent notes", "🎓"),
        AISuggestion("Writing Tips", "Give me 5 tips to write better, more organized notes", "✍️"),
        AISuggestion("Brainstorm", "Help me brainstorm new ideas related to my notes", "💡")
    )

    // Rotating sparkle animation
    val infiniteTransition = rememberInfiniteTransition(label = "ai_card_sparkle")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "sparkle_rotate"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF1A0E00),
                            Color(0xFF0D0D0D),
                            Color(0xFF0A0014)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column {
                // Header row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFF7E36).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFF7E36),
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(rotation)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NoteFlow AI",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Powered by NVIDIA NIMs",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                    Surface(
                        onClick = { onOpenChat(null) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFF7E36).copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFFFF7E36).copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = Color(0xFFFF7E36), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Ask AI", color = Color(0xFFFF7E36), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Suggestion chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { suggestion ->
                        AISuggestionChip(
                            suggestion = suggestion,
                            onClick = { onOpenChat(suggestion.prompt) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AISuggestionChip(
    suggestion: AISuggestion,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF111111),
        border = BorderStroke(1.dp, Color(0xFF2A2A2A))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = suggestion.emoji, fontSize = 14.sp)
            Text(
                text = suggestion.label,
                color = Color.LightGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
