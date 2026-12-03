package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessage
import com.example.ui.theme.CodeMonoFamily
import com.example.ui.theme.EditorialSerifFamily

/**
 * Rich, ChatGPT-quality educational assistant response card with:
 * - High-contrast, clean typography legible on both Dark and Light themes
 * - Automatic conversion of raw LaTeX/KaTeX math tags ($...$, $$...$$, \frac, \sqrt) into clean Unicode math
 * - Numbered step-by-step breakdown cards
 * - Distinct mathematical formula callout boxes with one-tap copy
 * - Key takeaway callout notes
 * - Interactive action chips (Explain Simpler, Practice Quiz, Save to Notes, Copy, Listen, Toggle Raw)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RichTutorResponse(
    message: ChatMessage,
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit,
    onToggleRaw: () -> Unit,
    onSimplifyClick: () -> Unit,
    onQuizClick: () -> Unit,
    onSaveToNotes: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showRawView by remember { mutableStateOf(message.isRawView) }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Mode Header & Action Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon + Mode Name Badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.mode.icon,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = message.mode.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Quick Audio, Copy, and Raw Toggle Controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSpeakClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Read Aloud",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clip.setPrimaryClip(ClipData.newPlainText("Tutor Response", cleanMarkdownAndMath(message.text)))
                        onToast("Clean explanation copied to clipboard!")
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy text",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = {
                        showRawView = !showRawView
                        onToggleRaw()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = "Toggle Raw / Formatted",
                        tint = if (showRawView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Response Body
        if (showRawView) {
            // Raw Markdown & LaTeX View
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Raw Markdown & LaTeX Output",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = message.text,
                        fontFamily = CodeMonoFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            // ChatGPT-Style Rich Formatted Educational Response
            FormattedResponseContent(rawText = message.text, onToast = onToast)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Response Features Toolbar
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistChip(
                onClick = onSimplifyClick,
                label = { Text("💡 Explain Simpler", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )

            AssistChip(
                onClick = onQuizClick,
                label = { Text("📝 Practice Quiz", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )

            AssistChip(
                onClick = onSaveToNotes,
                label = { Text("📑 Save to Notes", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}

/**
 * Splits and parses paragraphs, headings, steps, standalone math formulas,
 * callout quotes, and bullet points.
 */
@Composable
private fun FormattedResponseContent(
    rawText: String,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val paragraphs = remember(rawText) {
        splitIntoLogicalBlocks(rawText)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        paragraphs.forEach { para ->
            val trimmed = para.trim()
            if (trimmed.isBlank()) return@forEach

            when {
                // Standalone Display Math Block ($$...$$ or ```math)
                isDisplayMathBlock(trimmed) -> {
                    val cleanFormula = extractAndCleanDisplayMath(trimmed)
                    FormulaCard(formula = cleanFormula, onToast = onToast)
                }

                // Heading Block (###, ##, or #)
                trimmed.startsWith("#") -> {
                    val cleanHeader = MathFormatter.replaceInlineMath(trimmed.replace(Regex("^#+\\s*"), ""))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(18.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parseInlineMarkdown(cleanHeader),
                            fontFamily = EditorialSerifFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Numbered Step / Sub-step Card (e.g., Step 1:, Sub-step 3.1:, 1. ...)
                isStepBlock(trimmed) -> {
                    val stepNumber = extractStepNumber(trimmed)
                    val stepContent = extractStepContent(trimmed)
                    val formattedContent = MathFormatter.replaceInlineMath(stepContent)

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Step Number Badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Text(
                                    text = stepNumber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = parseInlineMarkdown(formattedContent),
                                    fontFamily = EditorialSerifFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Math Formula / Equation Block
                isFormulaBlock(trimmed) -> {
                    val cleanFormula = extractAndCleanFormulaBlock(trimmed)
                    FormulaCard(formula = cleanFormula, onToast = onToast)
                }

                // Important Note / Tip Callout Block (> Note: or Important:)
                isCalloutBlock(trimmed) -> {
                    val noteText = MathFormatter.replaceInlineMath(
                        trimmed.replace(Regex("^(>+|Note:|Important:|Tip:)\\s*", RegexOption.IGNORE_CASE), "")
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Key Note",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = parseInlineMarkdown(noteText),
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Bullet List (lines starting with * or -)
                isBulletList(trimmed) -> {
                    val items = trimmed.split("\n").filter { it.isNotBlank() }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items.forEach { line ->
                            val cleanLine = MathFormatter.replaceInlineMath(
                                line.replace(Regex("^[*\\-•]\\s*"), "")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = parseInlineMarkdown(cleanLine),
                                    fontFamily = EditorialSerifFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Standard Paragraph with inline math & bold formatting
                else -> {
                    val formattedPara = MathFormatter.replaceInlineMath(trimmed)
                    Text(
                        text = parseInlineMarkdown(formattedPara),
                        fontFamily = EditorialSerifFamily,
                        fontSize = 15.5.sp,
                        lineHeight = 24.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun FormulaCard(
    formula: String,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Functions,
                            contentDescription = "Math Formula",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = formula,
                    fontFamily = CodeMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = {
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clip.setPrimaryClip(ClipData.newPlainText("Formula", formula))
                    onToast("Formula copied to clipboard!")
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy formula",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Splits response text into logical blocks:
 * Respects double newlines, standalone $$...$$ equations, and numbered headers.
 */
private fun splitIntoLogicalBlocks(rawText: String): List<String> {
    return try {
        // Normalise standalone display math $$...$$ so they sit on their own paragraph
        // NOTE: Use lambda transform to avoid Matcher.appendReplacement illegal group reference on '$'
        var normalised = rawText.replace(Regex("""(?<!\n)\$\$""")) { "\n\n$$" }
        normalised = normalised.replace(Regex("""\$\$(?!\n)""")) { "$$\n\n" }

        normalised.split(Regex("""\n{2,}"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    } catch (e: Exception) {
        rawText.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
    }
}

private fun isDisplayMathBlock(text: String): Boolean {
    val t = text.trim()
    return (t.startsWith("$$") && t.endsWith("$$") && t.length >= 4) ||
            (t.startsWith("\\[") && t.endsWith("\\]")) ||
            t.startsWith("```math")
}

private fun extractAndCleanDisplayMath(text: String): String {
    val t = text.trim()
    val rawMath = when {
        t.startsWith("$$") && t.endsWith("$$") -> t.substring(2, t.length - 2).trim()
        t.startsWith("\\[") && t.endsWith("\\]") -> t.substring(2, t.length - 2).trim()
        t.startsWith("```math") -> t.removePrefix("```math").removeSuffix("```").trim()
        else -> t
    }
    return MathFormatter.cleanLatexToReadableMath(rawMath)
}

private fun isStepBlock(text: String): Boolean {
    val lower = text.lowercase().trim()
    return lower.startsWith("step ") ||
            lower.startsWith("sub-step ") ||
            lower.startsWith("**step ") ||
            lower.startsWith("**sub-step ") ||
            Regex("""^\*{0,2}\d+(\.\d+)?\.\s+""").containsMatchIn(text) ||
            lower.startsWith("part ") ||
            lower.startsWith("phase ")
}

private fun extractStepNumber(text: String): String {
    // Sub-step 3.1: or Step 2:
    val subStepMatch = Regex("""(sub-step|step)\s*([0-9.]+):?""", RegexOption.IGNORE_CASE).find(text)
    if (subStepMatch != null) {
        val label = if (subStepMatch.groupValues[1].contains("sub", ignoreCase = true)) "Sub " else ""
        return "$label${subStepMatch.groupValues[2]}"
    }

    val numberMatch = Regex("""^\*{0,2}([0-9.]+)\.?\s*""").find(text.trim())
    if (numberMatch != null) return numberMatch.groupValues[1]

    return "•"
}

private fun extractStepContent(text: String): String {
    return text.replace(Regex("""^\*{0,2}(sub-step|step)?\s*[0-9.]+:?\*{0,2}\s*""", RegexOption.IGNORE_CASE), "").trim()
}

private fun isFormulaBlock(text: String): Boolean {
    val lower = text.lowercase().trim()
    return lower.startsWith("formula:") ||
            lower.startsWith("equation:") ||
            lower.startsWith("**formula:**") ||
            lower.startsWith("**equation:**") ||
            (text.contains("=") && (text.contains("^") || text.contains("√") || text.contains("±") || text.contains("∫") || text.contains("∑") || text.contains("\\frac")))
}

private fun extractAndCleanFormulaBlock(text: String): String {
    val stripped = text
        .replace(Regex("""^\*{0,2}(formula|equation):?\*{0,2}\s*""", RegexOption.IGNORE_CASE), "")
        .replace("```math", "")
        .replace("```", "")
        .trim()
    return MathFormatter.cleanLatexToReadableMath(stripped)
}

private fun isCalloutBlock(text: String): Boolean {
    val lower = text.lowercase().trim()
    return lower.startsWith(">") ||
            lower.startsWith("note:") ||
            lower.startsWith("important:") ||
            lower.startsWith("tip:") ||
            lower.startsWith("**note:**") ||
            lower.startsWith("**important:**") ||
            lower.startsWith("**tip:**")
}

private fun isBulletList(text: String): Boolean {
    val lines = text.split("\n").filter { it.isNotBlank() }
    return lines.size > 1 && lines.all { it.trim().startsWith("*") || it.trim().startsWith("-") || it.trim().startsWith("•") }
}

/**
 * Parses inline markdown like **bold**, *italic*, and `code` into an AnnotatedString.
 */
private fun parseInlineMarkdown(text: String): AnnotatedString {
    return try {
        buildAnnotatedString {
            var cursor = 0
            val regex = Regex("""(\*\*(.*?)\*\*)|(\*([^*]+)\*)|(`([^`]+)`)""")
            val matches = regex.findAll(text)

            for (match in matches) {
                if (match.range.first > cursor) {
                    append(text.substring(cursor, match.range.first))
                }

                when {
                    // Bold: **text**
                    match.value.startsWith("**") && match.value.endsWith("**") -> {
                        val boldContent = match.groupValues[2]
                        val start = length
                        append(boldContent)
                        addStyle(
                            SpanStyle(fontWeight = FontWeight.Bold),
                            start,
                            length
                        )
                    }
                    // Italic: *text*
                    match.value.startsWith("*") && match.value.endsWith("*") -> {
                        val italicContent = match.groupValues[4]
                        val start = length
                        append(italicContent)
                        addStyle(
                            SpanStyle(fontStyle = FontStyle.Italic),
                            start,
                            length
                        )
                    }
                    // Inline Code: `text`
                    match.value.startsWith("`") && match.value.endsWith("`") -> {
                        val codeContent = match.groupValues[6]
                        val start = length
                        append(codeContent)
                        addStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium
                            ),
                            start,
                            length
                        )
                    }
                }
                cursor = match.range.last + 1
            }

            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
    } catch (e: Exception) {
        AnnotatedString(text)
    }
}

/**
 * Strips raw markdown tags and math tags for clean clipboard copying.
 */
private fun cleanMarkdownAndMath(text: String): String {
    return try {
        val cleanMath = MathFormatter.replaceInlineMath(text)
        cleanMath.replace(Regex("#+\\s*"), "")
            .replace("**", "")
            .replace("*", "")
            .replace("`", "")
            .replace(">", "")
            .trim()
    } catch (e: Exception) {
        text
    }
}
