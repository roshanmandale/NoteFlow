package com.zeroxapp.mynotes.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A lightweight markdown renderer supporting:
 * **bold**, *italic*, `inline code`, ```code blocks```, # headings,
 * - bullet lists, > blockquotes
 */
@Composable
fun MarkdownRenderer(
    text: String,
    modifier: Modifier = Modifier,
    baseColor: Color = Color.White,
    baseSize: Int = 15
) {
    val lines = text.lines()

    Column(modifier = modifier) {
        var i = 0
        while (i < lines.size) {
            val line = lines[i]

            when {
                // Code block start
                line.trimStart().startsWith("```") -> {
                    val codeLines = mutableListOf<String>()
                    i++
                    while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                        codeLines.add(lines[i])
                        i++
                    }
                    CodeBlock(code = codeLines.joinToString("\n"))
                }
                // H1
                line.startsWith("# ") -> {
                    InlineMarkdownText(
                        text = line.removePrefix("# "),
                        color = baseColor,
                        fontSize = (baseSize + 8).sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                // H2
                line.startsWith("## ") -> {
                    InlineMarkdownText(
                        text = line.removePrefix("## "),
                        color = baseColor,
                        fontSize = (baseSize + 5).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
                // H3
                line.startsWith("### ") -> {
                    InlineMarkdownText(
                        text = line.removePrefix("### "),
                        color = baseColor,
                        fontSize = (baseSize + 2).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                // Blockquote
                line.startsWith("> ") -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF1E1E1E))
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 8.dp)
                    ) {
                        InlineMarkdownText(
                            text = line.removePrefix("> "),
                            color = Color.LightGray,
                            fontSize = baseSize.sp
                        )
                    }
                }
                // Unordered bullet
                line.startsWith("- ") || line.startsWith("* ") -> {
                    Row(modifier = Modifier.padding(vertical = 1.dp)) {
                        Text(
                            text = "•  ",
                            color = Color(0xFFFF7E36),
                            fontSize = baseSize.sp,
                            fontWeight = FontWeight.Bold
                        )
                        InlineMarkdownText(
                            text = line.removePrefix("- ").removePrefix("* "),
                            color = baseColor,
                            fontSize = baseSize.sp
                        )
                    }
                }
                // Numbered list
                line.matches(Regex("^\\d+\\.\\s.*")) -> {
                    Row(modifier = Modifier.padding(vertical = 1.dp)) {
                        val num = line.substringBefore(".")
                        Text(
                            text = "$num.  ",
                            color = Color(0xFFFF7E36),
                            fontSize = baseSize.sp,
                            fontWeight = FontWeight.Bold
                        )
                        InlineMarkdownText(
                            text = line.substringAfter(". "),
                            color = baseColor,
                            fontSize = baseSize.sp
                        )
                    }
                }
                // Horizontal rule
                line.trim() == "---" || line.trim() == "***" -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = Color.DarkGray
                    )
                }
                // Empty line = spacer
                line.isBlank() -> {
                    Spacer(modifier = Modifier.height(6.dp))
                }
                // Default paragraph text
                else -> {
                    InlineMarkdownText(
                        text = line,
                        color = baseColor,
                        fontSize = baseSize.sp,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
            i++
        }
    }
}

@Composable
private fun CodeBlock(code: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0D0D0D))
            .padding(12.dp)
    ) {
        Text(
            text = code,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            color = Color(0xFFCFCFCF),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        )
    }
}

@Composable
private fun InlineMarkdownText(
    text: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier
) {
    val annotated = buildAnnotatedString {
        var remaining = text
        while (remaining.isNotEmpty()) {
            when {
                // Bold italic: ***text***
                remaining.startsWith("***") -> {
                    val end = remaining.indexOf("***", 3)
                    if (end > 0) {
                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)) {
                            append(remaining.substring(3, end))
                        }
                        remaining = remaining.substring(end + 3)
                    } else {
                        append(remaining[0]); remaining = remaining.drop(1)
                    }
                }
                // Bold: **text**
                remaining.startsWith("**") -> {
                    val end = remaining.indexOf("**", 2)
                    if (end > 0) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) {
                            append(remaining.substring(2, end))
                        }
                        remaining = remaining.substring(end + 2)
                    } else {
                        append(remaining[0]); remaining = remaining.drop(1)
                    }
                }
                // Italic: *text*
                remaining.startsWith("*") && !remaining.startsWith("**") -> {
                    val end = remaining.indexOf("*", 1)
                    if (end > 0) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(remaining.substring(1, end))
                        }
                        remaining = remaining.substring(end + 1)
                    } else {
                        append(remaining[0]); remaining = remaining.drop(1)
                    }
                }
                // Inline code: `code`
                remaining.startsWith("`") -> {
                    val end = remaining.indexOf("`", 1)
                    if (end > 0) {
                        withStyle(SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = Color(0xFF1E1E1E),
                            color = Color(0xFFFF7E36),
                            fontSize = fontSize * 0.9f
                        )) {
                            append(" ${remaining.substring(1, end)} ")
                        }
                        remaining = remaining.substring(end + 1)
                    } else {
                        append(remaining[0]); remaining = remaining.drop(1)
                    }
                }
                else -> {
                    append(remaining[0])
                    remaining = remaining.drop(1)
                }
            }
        }
    }

    Text(
        text = annotated,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        lineHeight = (fontSize.value * 1.5).sp,
        modifier = modifier
    )
}
