package com.zeroxapp.mynotes.ai.ui.writing

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zeroxapp.mynotes.ai.repository.SummarizeMode
import com.zeroxapp.mynotes.ai.repository.WritingAction
import com.zeroxapp.mynotes.ai.ui.components.AIBottomSheet
import com.zeroxapp.mynotes.ai.ui.components.AITypingIndicator
import com.zeroxapp.mynotes.ai.ui.components.MarkdownRenderer

data class WritingActionItem(
    val label: String,
    val icon: ImageVector,
    val action: WritingAction
)

@Composable
fun AIWritingPanel(
    visible: Boolean,
    selectedText: String,
    fullNoteText: String,
    onDismiss: () -> Unit,
    onAcceptResult: (String) -> Unit,
    onOpenFullChat: () -> Unit,
    viewModel: AIWritingViewModel = hiltViewModel()
) {
    val resultText by viewModel.resultText.collectAsState()
    val isStreaming by viewModel.isStreaming.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    val targetText = selectedText.takeIf { it.isNotBlank() } ?: fullNoteText

    AIBottomSheet(visible = visible, onDismiss = {
        viewModel.clearResult()
        onDismiss()
    }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFFF7E36), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "NoteFlow AI",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    viewModel.clearResult()
                    onDismiss()
                    onOpenFullChat()
                }) {
                    Text("Open Chat", color = Color(0xFFFF7E36), fontSize = 12.sp)
                }
            }

            if (selectedText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Selected: \"${selectedText.take(60)}${if (selectedText.length > 60) "…" else ""}\"",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Result area (only shown when there's content)
            AnimatedVisibility(
                visible = resultText.isNotEmpty() || isStreaming,
                enter = fadeIn() + expandVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D0D0D))
                        .padding(14.dp)
                ) {
                    if (resultText.isEmpty() && isStreaming) {
                        AITypingIndicator()
                    } else {
                        Box(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                            MarkdownRenderer(text = resultText, baseColor = Color.White, baseSize = 13)
                        }
                        if (isStreaming) {
                            AITypingIndicator(dotSize = 6.dp)
                        }
                    }
                }
            }

            // Error
            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = err, color = Color(0xFFFF5252), fontSize = 12.sp)
            }

            // Accept / Copy / Retry row
            AnimatedVisibility(
                visible = resultText.isNotEmpty() && !isStreaming,
                enter = fadeIn() + slideInVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { clipboardManager.setText(AnnotatedString(resultText)) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray),
                        border = BorderStroke(1.dp, Color(0xFF2A2A2A))
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            onAcceptResult(resultText)
                            viewModel.clearResult()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7E36))
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accept", fontSize = 13.sp, color = Color.White)
                    }
                }
            }

            // Stop button while streaming
            AnimatedVisibility(visible = isStreaming) {
                OutlinedButton(
                    onClick = { viewModel.stopGeneration() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF7E36)),
                    border = BorderStroke(1.dp, Color(0xFFFF7E36).copy(alpha = 0.4f))
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stop Generation", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF1E1E1E))
            Spacer(modifier = Modifier.height(12.dp))

            // Action chips grid
            val primaryActions = listOf(
                WritingActionItem("Continue", Icons.Default.ArrowForward, WritingAction.CONTINUE),
                WritingActionItem("Rewrite", Icons.Default.Refresh, WritingAction.REWRITE),
                WritingActionItem("Improve", Icons.Default.AutoFixHigh, WritingAction.IMPROVE_GRAMMAR),
                WritingActionItem("Shorten", Icons.Default.Compress, WritingAction.SHORTEN),
                WritingActionItem("Expand", Icons.Default.Expand, WritingAction.EXPAND),
                WritingActionItem("Simplify", Icons.Default.Psychology, WritingAction.SIMPLIFY),
                WritingActionItem("Bullets", Icons.Default.FormatListBulleted, WritingAction.BULLET_POINTS),
                WritingActionItem("Paraphrase", Icons.Default.Transform, WritingAction.PARAPHRASE)
            )

            Text("Writing", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))

            // Scrollable horizontal chip rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                primaryActions.chunked(4).forEach { rowActions ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        rowActions.forEach { item ->
                            AIActionChip(
                                label = item.label,
                                icon = item.icon,
                                isActive = false,
                                onClick = { viewModel.applyWritingAction(item.action, targetText) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Tone", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    WritingActionItem("Professional", Icons.Default.BusinessCenter, WritingAction.PROFESSIONAL_TONE),
                    WritingActionItem("Casual", Icons.Default.EmojiEmotions, WritingAction.CASUAL_TONE),
                    WritingActionItem("Friendly", Icons.Default.Favorite, WritingAction.FRIENDLY_TONE),
                    WritingActionItem("Academic", Icons.Default.School, WritingAction.ACADEMIC_TONE)
                ).forEach { item ->
                    AIActionChip(
                        label = item.label,
                        icon = item.icon,
                        isActive = false,
                        onClick = { viewModel.applyWritingAction(item.action, targetText) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Summarize", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "Quick" to SummarizeMode.QUICK,
                    "Bullets" to SummarizeMode.BULLET,
                    "Detailed" to SummarizeMode.DETAILED,
                    "Executive" to SummarizeMode.EXECUTIVE,
                    "Key Points" to SummarizeMode.KEY_TAKEAWAYS
                ).forEach { (label, mode) ->
                    AIActionChip(
                        label = label,
                        icon = Icons.Default.Summarize,
                        isActive = false,
                        onClick = { viewModel.applySummarize(mode, targetText) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AIActionChip(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (isActive) Color(0xFFFF7E36).copy(alpha = 0.2f) else Color(0xFF1A1A1A)
    val borderColor = if (isActive) Color(0xFFFF7E36).copy(alpha = 0.6f) else Color(0xFF2A2A2A)
    val contentColor = if (isActive) Color(0xFFFF7E36) else Color.LightGray

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
            Text(label, color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}
