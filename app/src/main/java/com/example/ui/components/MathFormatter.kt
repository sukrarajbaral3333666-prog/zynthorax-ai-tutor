package com.example.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Utility to convert raw LaTeX math markup (like $...$, $$...$$, \frac, \sqrt, \cdot)
 * and markdown inline syntax into clean, beautiful Unicode equations and styled text.
 */
object MathFormatter {

    /**
     * Converts raw LaTeX tokens into readable math symbols:
     * \frac{a}{b} -> (a / b)
     * x^2 or x^{2} -> x²
     * \sqrt{x} -> √(x)
     * \pm -> ±
     * \times / \cdot -> ·
     * \alpha, \beta, \theta, \pi -> α, β, θ, π
     * \sum, \int, \infty -> ∑, ∫, ∞
     * \le, \ge, \ne -> ≤, ≥, ≠
     */
    fun cleanLatexToReadableMath(rawLatex: String): String {
        return try {
            var text = rawLatex.trim()

            // Remove bounding $$ or $
            if (text.startsWith("$$") && text.endsWith("$$") && text.length >= 4) {
                text = text.substring(2, text.length - 2).trim()
            } else if (text.startsWith("$") && text.endsWith("$") && text.length >= 2) {
                text = text.substring(1, text.length - 1).trim()
            }

        // Handle \frac{num}{den} recursively / repeatedly
        val fracRegex = Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}""")
        while (fracRegex.containsMatchIn(text)) {
            text = fracRegex.replace(text) { mr ->
                val num = mr.groupValues[1].trim()
                val den = mr.groupValues[2].trim()
                if (num.length <= 3 && den.length <= 3 && !num.contains(" ") && !den.contains(" ")) {
                    "$num / $den"
                } else {
                    "($num) / ($den)"
                }
            }
        }

        // Handle \dfrac{num}{den}
        val dfracRegex = Regex("""\\dfrac\{([^{}]+)\}\{([^{}]+)\}""")
        while (dfracRegex.containsMatchIn(text)) {
            text = dfracRegex.replace(text) { mr ->
                val num = mr.groupValues[1].trim()
                val den = mr.groupValues[2].trim()
                "($num) / ($den)"
            }
        }

        // Handle \sqrt[n]{x} and \sqrt{x}
        text = text.replace(Regex("""\\sqrt\{([^{}]+)\}""")) { "√(${it.groupValues[1].trim()})" }
        text = text.replace(Regex("""\\sqrt\[([^{}]+)\]\{([^{}]+)\}""")) { "${toSuperscript(it.groupValues[1])}√(${it.groupValues[2].trim()})" }

        // Common math operators and Greek letters
        text = text
            .replace("\\pm", "±")
            .replace("\\mp", "∓")
            .replace("\\times", " × ")
            .replace("\\cdot", " · ")
            .replace("\\ast", " * ")
            .replace("\\div", " ÷ ")
            .replace("\\neq", " ≠ ")
            .replace("\\ne", " ≠ ")
            .replace("\\leq", " ≤ ")
            .replace("\\le", " ≤ ")
            .replace("\\geq", " ≥ ")
            .replace("\\ge", " ≥ ")
            .replace("\\approx", " ≈ ")
            .replace("\\equiv", " ≡ ")
            .replace("\\infty", "∞")
            .replace("\\alpha", "α")
            .replace("\\beta", "β")
            .replace("\\gamma", "γ")
            .replace("\\delta", "δ")
            .replace("\\Delta", "Δ")
            .replace("\\epsilon", "ε")
            .replace("\\theta", "θ")
            .replace("\\lambda", "λ")
            .replace("\\mu", "μ")
            .replace("\\pi", "π")
            .replace("\\sigma", "σ")
            .replace("\\Sigma", "Σ")
            .replace("\\omega", "ω")
            .replace("\\Omega", "Ω")
            .replace("\\int", "∫")
            .replace("\\sum", "∑")
            .replace("\\prod", "∏")
            .replace("\\partial", "∂")
            .replace("\\nabla", "∇")
            .replace("\\in", " ∈ ")
            .replace("\\notin", " ∉ ")
            .replace("\\subset", " ⊂ ")
            .replace("\\rightarrow", " → ")
            .replace("\\to", " → ")
            .replace("\\leftarrow", " ← ")
            .replace("\\Rightarrow", " ⇒ ")
            .replace("\\Leftrightarrow", " ⇔ ")

        // Remove formatting macros like \text{...}, \mathrm{...}, \mathbf{...}
        text = text.replace(Regex("""\\(text|mathrm|mathbf|mathit|textnormal)\{([^{}]+)\}""")) { it.groupValues[2] }

        // Remove sizing macros
        text = text
            .replace("\\left(", "(")
            .replace("\\right)", ")")
            .replace("\\left[", "[")
            .replace("\\right]", "]")
            .replace("\\left\\{", "{")
            .replace("\\right\\}", "}")
            .replace("\\left|", "|")
            .replace("\\right|", "|")
            .replace("\\quad", "   ")
            .replace("\\qquad", "      ")
            .replace("\\,", " ")
            .replace("\\;", " ")
            .replace("\\!", "")
            .replace("\\ ", " ")

        // Clean superscripts: x^{2} or x^2 -> x²
        text = text.replace(Regex("""\^\{([0-9a-zA-Z+-]+)\}""")) { mr ->
            toSuperscript(mr.groupValues[1])
        }
        text = text.replace(Regex("""\^([0-9nxyabc+-])""")) { mr ->
            toSuperscript(mr.groupValues[1])
        }

        // Clean subscripts: x_{1} or x_1 -> x₁
        text = text.replace(Regex("""_\{([0-9a-zA-Z+-]+)\}""")) { mr ->
            toSubscript(mr.groupValues[1])
        }
        text = text.replace(Regex("""_([0-9nxyabc+-])""")) { mr ->
            toSubscript(mr.groupValues[1])
        }

        // Clean up remaining dangling backslashes
        text = text.replace(Regex("""\\([a-zA-Z]+)""")) { mr ->
            mr.groupValues[1]
        }

        text.trim()
    } catch (e: Exception) {
        rawLatex.trim()
    }
}

    private fun toSuperscript(str: String): String {
        return buildString {
            for (ch in str) {
                append(
                    when (ch) {
                        '0' -> '⁰'
                        '1' -> '¹'
                        '2' -> '²'
                        '3' -> '³'
                        '4' -> '⁴'
                        '5' -> '⁵'
                        '6' -> '⁶'
                        '7' -> '⁷'
                        '8' -> '⁸'
                        '9' -> '⁹'
                        '+' -> '⁺'
                        '-' -> '⁻'
                        '=' -> '⁼'
                        '(' -> '⁽'
                        ')' -> '⁾'
                        'n' -> 'ⁿ'
                        'i' -> 'ⁱ'
                        'x' -> 'ˣ'
                        'y' -> 'ʸ'
                        else -> "^$ch"
                    }
                )
            }
        }
    }

    private fun toSubscript(str: String): String {
        return buildString {
            for (ch in str) {
                append(
                    when (ch) {
                        '0' -> '₀'
                        '1' -> '₁'
                        '2' -> '₂'
                        '3' -> '₃'
                        '4' -> '₄'
                        '5' -> '₅'
                        '6' -> '₆'
                        '7' -> '₇'
                        '8' -> '₈'
                        '9' -> '₉'
                        '+' -> '₊'
                        '-' -> '₋'
                        '=' -> '₌'
                        '(' -> '₍'
                        ')' -> '₎'
                        'a' -> 'ₐ'
                        'e' -> 'ₑ'
                        'o' -> 'ₒ'
                        'x' -> 'ₓ'
                        'i' -> 'ᵢ'
                        'j' -> 'ⱼ'
                        else -> "_$ch"
                    }
                )
            }
        }
    }

    /**
     * Replaces inline math `$formula$` inside running prose with clean readable math.
     * Leaves regular dollar currency values (e.g., "$100") intact if followed by digits with no closing dollar sign.
     */
    fun replaceInlineMath(text: String): String {
        return try {
            var processed = text

            // Replace $$...$$ display math inside text
            processed = processed.replace(Regex("""\$\$(.+?)\$\$""")) { mr ->
                cleanLatexToReadableMath(mr.groupValues[1])
            }

            // Replace $...$ inline math
            processed = processed.replace(Regex("""\$([^$\n]+?)\$""")) { mr ->
                val mathContent = mr.groupValues[1]
                // Avoid changing purely currency strings like $50 or $10
                if (mathContent.matches(Regex("""^\d+(\.\d{2})?$"""))) {
                    mr.value
                } else {
                    cleanLatexToReadableMath(mathContent)
                }
            }

            processed
        } catch (e: Exception) {
            text
        }
    }
}
