package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.curriculum.CbseSubject
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MascotAvatar(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.img_bulldog_mascot_1797713333629),
        contentDescription = stringResource(R.string.cd_bulldog_mascot),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
    )
}

@Composable
fun NotebookCard(
    modifier: Modifier = Modifier,
    showRuledLines: Boolean = false,
    showMarginLine: Boolean = showRuledLines,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp
    ) {
        Box {
            content()
        }
    }
}

@Composable
fun CircularProgressGauge(
    progress: Float,
    size: Dp = 72.dp,
    strokeWidth: Dp = 7.dp,
    activeColor: Color = MaterialTheme.colorScheme.secondary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    centerContent: @Composable () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "gauge_progress"
    )
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        centerContent()
    }
}

@Composable
fun SubjectFilterStrip(
    subjects: List<CbseSubject>,
    selectedSubject: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        subjects.forEach { subject ->
            val selected = subject.name == selectedSubject
            FilterChip(
                selected = selected,
                onClick = { onSelect(subject.name) },
                label = {
                    Text(
                        text = subject.name,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun BulldogErrorCard(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Something went wrong",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            if (onRetry != null) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Try again")
                }
            }
        }
    }
}

@Composable
fun BulldogThinkingCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    NotebookCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MascotAvatar(size = 56.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.secondaryContainer
            )
        }
    }
}

@Composable
fun EmptyNotebookBanner(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_notebook_1797713335349),
            contentDescription = stringResource(R.string.cd_empty_notebook),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(148.dp)
                .clip(MaterialTheme.shapes.large)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(actionLabel)
            }
        }
    }
}

private sealed interface StudyBlock {
    data object SpacerBlock : StudyBlock
    data object DividerBlock : StudyBlock
    data class Heading(val level: Int, val text: String) : StudyBlock
    data class Bullet(val text: String) : StudyBlock
    data class NumberedStep(val number: String, val text: String) : StudyBlock
    data class FormulaBox(val label: String, val expression: String) : StudyBlock
    data class TipCallout(val text: String) : StudyBlock
    data class QuoteBlock(val text: String) : StudyBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : StudyBlock
    data class Paragraph(val text: String) : StudyBlock
}

private val NUMBERED_STEP_REGEX = Regex("^(\\d+)[.)]\\s+(.+)$")
private val TABLE_SEP_REGEX = Regex("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)+\\|?$")
private val FRAC_REGEX = Regex("""\\(?:d|t)?frac\{([^{}]+)\}\{([^{}]+)\}""")
private val SQRT_REGEX = Regex("""\\sqrt\{([^{}]+)\}""")
private val TEXT_WRAP_REGEX = Regex("""\\(?:text|mathrm|mathbf|mathit|operatorname|boldsymbol)\{([^{}]+)\}""")
private val VEC_REGEX = Regex("""\\vec\{([^{}]+)\}""")
private val SUP_BRACE_REGEX = Regex("""\^\{([^{}]+)\}""")
private val SUB_BRACE_REGEX = Regex("""_\{([^{}]+)\}""")
private val SUP_SIMPLE_REGEX = Regex("""\^([0-9+\-n])(?![0-9A-Za-z])""")
private val SUB_SIMPLE_REGEX = Regex("""([A-Za-z0-9)])_([0-9])(?![0-9A-Za-z])""")
private val BR_TAG_REGEX = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)

private val LATEX_SYMBOLS = listOf(
    "\\rightleftharpoons" to "⇌",
    "\\Longleftrightarrow" to "⇔",
    "\\longrightarrow" to "→",
    "\\Rightarrow" to "⇒",
    "\\Leftarrow" to "⇐",
    "\\rightarrow" to "→",
    "\\leftarrow" to "←",
    "\\to" to "→",
    "\\times" to "×",
    "\\cdot" to "·",
    "\\div" to "÷",
    "\\pm" to "±",
    "\\mp" to "∓",
    "\\approx" to "≈",
    "\\equiv" to "≡",
    "\\propto" to "∝",
    "\\neq" to "≠",
    "\\ne" to "≠",
    "\\leq" to "≤",
    "\\le" to "≤",
    "\\geq" to "≥",
    "\\ge" to "≥",
    "\\infty" to "∞",
    "\\degree" to "°",
    "\\circ" to "°",
    "\\Omega" to "Ω",
    "\\omega" to "ω",
    "\\Delta" to "Δ",
    "\\delta" to "δ",
    "\\Sigma" to "Σ",
    "\\sum" to "∑",
    "\\int" to "∫",
    "\\partial" to "∂",
    "\\nabla" to "∇",
    "\\alpha" to "α",
    "\\beta" to "β",
    "\\gamma" to "γ",
    "\\theta" to "θ",
    "\\lambda" to "λ",
    "\\mu" to "μ",
    "\\pi" to "π",
    "\\rho" to "ρ",
    "\\sigma" to "σ",
    "\\phi" to "φ",
    "\\varepsilon" to "ε",
    "\\epsilon" to "ε",
    "\\eta" to "η",
    "\\tau" to "τ",
    "\\nu" to "ν",
    "\\sin" to "sin",
    "\\cos" to "cos",
    "\\tan" to "tan",
    "\\log" to "log",
    "\\ln" to "ln",
    "\\left" to "",
    "\\right" to "",
    "\\quad" to "  ",
    "\\qquad" to "   ",
    "\\," to " ",
    "\\;" to " ",
    "\\%" to "%"
)

private fun toSuperscript(text: String): String = text.map { ch ->
    when (ch) {
        '0' -> '⁰'; '1' -> '¹'; '2' -> '²'; '3' -> '³'; '4' -> '⁴'
        '5' -> '⁵'; '6' -> '⁶'; '7' -> '⁷'; '8' -> '⁸'; '9' -> '⁹'
        '+' -> '⁺'; '-' -> '⁻'; '=' -> '⁼'; '(' -> '⁽'; ')' -> '⁾'; 'n' -> 'ⁿ'
        else -> ch
    }
}.joinToString("")

private fun toSubscript(text: String): String = text.map { ch ->
    when (ch) {
        '0' -> '₀'; '1' -> '₁'; '2' -> '₂'; '3' -> '₃'; '4' -> '₄'
        '5' -> '₅'; '6' -> '₆'; '7' -> '₇'; '8' -> '₈'; '9' -> '₉'
        '+' -> '₊'; '-' -> '₋'; '=' -> '₌'; '(' -> '₍'; ')' -> '₎'
        else -> ch
    }
}.joinToString("")

/**
 * Converts stray LaTeX math, HTML break tags, and raw exponent/subscript syntax
 * into clean, readable NCERT-style Unicode text.
 */
fun cleanStudyMath(raw: String): String {
    var s = raw
    if ('\\' !in s && '$' !in s && '<' !in s && '^' !in s && '_' !in s) return s

    s = BR_TAG_REGEX.replace(s, " ")
    s = s.replace("\\(", "").replace("\\)", "")
        .replace("\\[", "").replace("\\]", "")

    // Run twice to unwind simple nested \frac / \text blocks.
    repeat(2) {
        s = TEXT_WRAP_REGEX.replace(s) { it.groupValues[1] }
        s = VEC_REGEX.replace(s) { "${it.groupValues[1]}⃗" }
        s = SQRT_REGEX.replace(s) { "√(${it.groupValues[1]})" }
        s = FRAC_REGEX.replace(s) { m ->
            val num = m.groupValues[1].trim()
            val den = m.groupValues[2].trim()
            val n = if (' ' in num || '+' in num || '-' in num) "($num)" else num
            val d = if (' ' in den || '+' in den || '-' in den) "($den)" else den
            "$n / $d"
        }
    }

    for ((token, uni) in LATEX_SYMBOLS) {
        if (token in s) s = s.replace(token, uni)
    }

    s = SUP_BRACE_REGEX.replace(s) { m ->
        val inner = m.groupValues[1].trim()
        if (inner == "°") "°" else if (inner.all { it in "0123456789+-=()n" }) toSuperscript(inner) else "^($inner)"
    }
    s = SUB_BRACE_REGEX.replace(s) { m ->
        val inner = m.groupValues[1].trim()
        if (inner.all { it in "0123456789+-=()" }) toSubscript(inner) else inner
    }
    s = SUP_SIMPLE_REGEX.replace(s) { m -> toSuperscript(m.groupValues[1]) }
    // Convert chemical/math single-digit subscripts only when adjacent to letters/digits/parens
    s = SUB_SIMPLE_REGEX.replace(s) { m -> "${m.groupValues[1]}${toSubscript(m.groupValues[2])}" }

    // Strip inline $ delimiters only when balanced as math (avoid stripping currency like "$5")
    if (s.count { it == '$' } >= 2 && s.contains(Regex("""\$[^$\d]|\$[^$]*[=+\-×÷/^_√πθΩΔ]"""))) {
        s = s.replace("$$", "").replace("$", "")
    }
    return s.replace("  ", " ").trim()
}

private fun parseStudyBlocks(markdown: String): List<StudyBlock> {
    val lines = markdown.lines()
    val blocks = mutableListOf<StudyBlock>()
    var i = 0
    while (i < lines.size) {
        val raw = lines[i].trimEnd()
        val trimmed = raw.trimStart()

        when {
            trimmed.isEmpty() -> {
                if (blocks.isNotEmpty() && blocks.last() !is StudyBlock.SpacerBlock) {
                    blocks.add(StudyBlock.SpacerBlock)
                }
                i++
            }
            // Triple-backtick code/formula fence
            trimmed.startsWith("```") -> {
                i++
                val body = mutableListOf<String>()
                while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                    body.add(lines[i].trimEnd())
                    i++
                }
                if (i < lines.size) i++
                val joined = body.joinToString("\n").trim()
                if (joined.isNotEmpty()) {
                    blocks.add(StudyBlock.FormulaBox("EXAMPLE", cleanStudyMath(joined)))
                }
            }
            // Single-line or multi-line $$ ... $$ display formula block
            trimmed.startsWith("$$") -> {
                if (trimmed.length > 4 && trimmed.endsWith("$$")) {
                    val expr = cleanStudyMath(trimmed.removePrefix("$$").removeSuffix("$$").trim())
                    if (expr.isNotEmpty()) blocks.add(StudyBlock.FormulaBox("FORMULA", expr))
                    i++
                } else {
                    val body = mutableListOf<String>()
                    val firstLineRest = trimmed.removePrefix("$$").trim()
                    if (firstLineRest.isNotEmpty()) body.add(firstLineRest)
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("$$")) {
                        body.add(lines[i].trim())
                        i++
                    }
                    if (i < lines.size) {
                        val lastRest = lines[i].trim().removeSuffix("$$").trim()
                        if (lastRest.isNotEmpty()) body.add(lastRest)
                        i++
                    }
                    val joined = cleanStudyMath(body.joinToString("\n").trim())
                    if (joined.isNotEmpty()) blocks.add(StudyBlock.FormulaBox("FORMULA", joined))
                }
            }
            // Markdown table detection
            trimmed.startsWith("|") && trimmed.indexOf('|', startIndex = 1) != -1 &&
                i + 1 < lines.size && TABLE_SEP_REGEX.matches(lines[i + 1].trim()) -> {
                val headers = trimmed.trim('|').split("|").map { cleanStudyMath(it.trim().replace("**", "")) }
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    val cells = lines[i].trim().trim('|').split("|").map { cleanStudyMath(it.trim()) }
                    rows.add(cells)
                    i++
                }
                blocks.add(StudyBlock.TableBlock(headers, rows))
            }
            trimmed.startsWith("### ") -> {
                blocks.add(StudyBlock.Heading(3, cleanStudyMath(trimmed.removePrefix("### "))))
                i++
            }
            trimmed.startsWith("## ") -> {
                blocks.add(StudyBlock.Heading(2, cleanStudyMath(trimmed.removePrefix("## "))))
                i++
            }
            trimmed.startsWith("# ") -> {
                blocks.add(StudyBlock.Heading(1, cleanStudyMath(trimmed.removePrefix("# "))))
                i++
            }
            (trimmed.startsWith("---") || trimmed.startsWith("***") || trimmed.startsWith("___")) && trimmed.length <= 5 -> {
                blocks.add(StudyBlock.DividerBlock)
                i++
            }
            trimmed.startsWith("> ") -> {
                blocks.add(StudyBlock.QuoteBlock(cleanStudyMath(trimmed.removePrefix("> ").trim())))
                i++
            }
            trimmed.startsWith("Board Exam Tip:", ignoreCase = true) ||
                trimmed.startsWith("**Board Exam Tip", ignoreCase = true) ||
                trimmed.startsWith("Exam Tip:", ignoreCase = true) ||
                trimmed.startsWith("**Exam Tip", ignoreCase = true) -> {
                blocks.add(StudyBlock.TipCallout(cleanStudyMath(trimmed.replace("**", ""))))
                i++
            }
            trimmed.startsWith("Formula:", ignoreCase = true) ||
                trimmed.startsWith("**Formula:**", ignoreCase = true) ||
                trimmed.startsWith("Equation:", ignoreCase = true) ||
                trimmed.startsWith("Final Answer:", ignoreCase = true) ||
                trimmed.startsWith("**Final Answer:**", ignoreCase = true) -> {
                val clean = cleanStudyMath(trimmed.replace("**", ""))
                val colonIdx = clean.indexOf(':')
                val label = if (colonIdx > 0) clean.substring(0, colonIdx).uppercase() else "FORMULA"
                val expr = if (colonIdx > 0) clean.substring(colonIdx + 1).trim() else clean
                if (expr.isNotEmpty()) {
                    blocks.add(StudyBlock.FormulaBox(label, expr))
                }
                i++
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                blocks.add(StudyBlock.Bullet(cleanStudyMath(trimmed.drop(2).trimStart())))
                i++
            }
            NUMBERED_STEP_REGEX.matches(trimmed) -> {
                val m = NUMBERED_STEP_REGEX.find(trimmed)!!
                blocks.add(StudyBlock.NumberedStep(m.groupValues[1], cleanStudyMath(m.groupValues[2])))
                i++
            }
            else -> {
                blocks.add(StudyBlock.Paragraph(cleanStudyMath(trimmed)))
                i++
            }
        }
    }
    return blocks
}

/**
 * Rich textbook-grade markdown renderer supporting headings, markdown tables,
 * formula highlight boxes, board exam tip callouts, blockquotes, circular numbered step pills,
 * LaTeX-to-Unicode math cleanup, bold/italic/inline-code spans, and bullets.
 */
@Composable
fun FormattedStudyText(
    markdown: String,
    modifier: Modifier = Modifier,
    baseColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val blocks = remember(markdown) { parseStudyBlocks(markdown) }
    val headingColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is StudyBlock.SpacerBlock -> Spacer(Modifier.height(2.dp))
                is StudyBlock.DividerBlock -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                is StudyBlock.Heading -> {
                    Text(
                        text = parseInlineMarkdown(block.text),
                        style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineSmall
                            2 -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        },
                        color = headingColor,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                is StudyBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = baseColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is StudyBlock.NumberedStep -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .padding(top = 2.dp, end = 8.dp)
                                .size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = block.number,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = baseColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is StudyBlock.FormulaBox -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Functions,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = block.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = block.expression,
                                    style = if (block.expression.length <= 72) {
                                        MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Medium
                                        )
                                    } else {
                                        MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                is StudyBlock.QuoteBlock -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is StudyBlock.TipCallout -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                is StudyBlock.TableBlock -> {
                    val colCount = maxOf(block.headers.size, block.rows.maxOfOrNull { it.size } ?: 0)
                    val colWidth = if (colCount <= 2) 150.dp else 124.dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    for (c in 0 until colCount) {
                                        Text(
                                            text = block.headers.getOrElse(c) { "" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier
                                                .width(colWidth)
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                block.rows.forEachIndexed { rIdx, rowCells ->
                                    val rowBg = if (rIdx % 2 == 0) {
                                        MaterialTheme.colorScheme.surface
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowBg)
                                    ) {
                                        for (c in 0 until colCount) {
                                            Text(
                                                text = parseInlineMarkdown(rowCells.getOrElse(c) { "" }),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier
                                                    .width(colWidth)
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is StudyBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(block.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = baseColor
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(input: String): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < input.length) {
            when {
                input.startsWith("***", idx) -> {
                    val end = input.indexOf("***", idx + 3)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                        append(input.substring(idx + 3, end))
                        pop()
                        idx = end + 3
                    } else {
                        append("***")
                        idx += 3
                    }
                }
                input.startsWith("**", idx) -> {
                    val end = input.indexOf("**", idx + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(parseInlineMarkdown(input.substring(idx + 2, end)))
                        pop()
                        idx = end + 2
                    } else {
                        append("**")
                        idx += 2
                    }
                }
                input[idx] == '`' -> {
                    val end = input.indexOf('`', idx + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Medium))
                        append(input.substring(idx + 1, end))
                        pop()
                        idx = end + 1
                    } else {
                        append('`')
                        idx++
                    }
                }
                input[idx] == '*' -> {
                    val end = input.indexOf('*', idx + 1)
                    if (end != -1 && end > idx + 1 && input[idx + 1] != ' ') {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(input.substring(idx + 1, end))
                        pop()
                        idx = end + 1
                    } else {
                        append('*')
                        idx++
                    }
                }
                else -> {
                    append(input[idx])
                    idx++
                }
            }
        }
    }
}

fun formatStudyDate(epochMillis: Long): String {
    val fmt = SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault())
    return fmt.format(Date(epochMillis))
}

fun formatShortDate(epochMillis: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return fmt.format(Date(epochMillis))
}

fun formatMarks(marks: Double): String {
    return if (marks % 1.0 == 0.0) marks.toInt().toString() else String.format(Locale.US, "%.1f", marks)
}
