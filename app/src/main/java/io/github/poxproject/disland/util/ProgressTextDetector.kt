/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.util

/**
 * Recognises "45%", "3 min left", "12 MB/s" style status text. These updates arrive many times a
 * minute, so they must not re-open the island or replay a sound. Whole words are matched because
 * plain substring checks also hit ordinary messages ("I left my keys", "beta is out").
 */
object ProgressTextDetector {
    private val patterns = listOf(
        Regex("""\d\s?%(?!\s*(off|discount|cashback))"""),
        Regex("""\b\d+(\.\d+)?\s?([kmgt]i?)?b(ps|/s)\b"""),
        Regex("""\b\d+(\.\d+)?\s?[kmgt]i?b\s?(/|of)\s?\d"""),
        Regex("""\b\d+\s?bytes\b"""),
        Regex("""\b\d+\s?(s|secs?|seconds?|m|mins?|minutes?|h|hrs?|hours?)\s(left|remaining)\b"""),
        Regex("""\b(time (left|remaining)|remaining( time)?:)"""),
        Regex("""\beta:?\s?\d"""),
        Regex("""^(downloading|uploading|installing|updating)\b""")
    )

    fun isProgressText(text: String): Boolean {
        val lower = text.trim().lowercase()
        return patterns.any { it.containsMatchIn(lower) }
    }
}
