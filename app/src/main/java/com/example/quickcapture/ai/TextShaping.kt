package com.example.quickcapture.ai

/**
 * Plain text handling around the language model, kept apart from it so it can be unit tested.
 */
object TextShaping {

    /** A stretch of a note: either words to proofread, or spacing to copy across untouched. */
    data class Piece(val text: String, val proofread: Boolean)

    /**
     * Cuts a note into pieces of at most [limit] characters, because the proofreader only takes
     * short inputs. Line breaks and spacing become their own pieces, so putting the pieces back
     * together gives exactly the original layout. Long lines are cut after a sentence where
     * possible, otherwise at a space.
     */
    fun split(text: String, limit: Int): List<Piece> {
        val pieces = mutableListOf<Piece>()
        var index = 0
        while (index < text.length) {
            val start = index
            if (text[index].isWhitespace()) {
                while (index < text.length && text[index].isWhitespace()) index++
                pieces += Piece(text.substring(start, index), proofread = false)
            } else {
                // Up to the end of the line, without the spaces that trail it.
                var end = text.indexOf('\n', index).let { if (it < 0) text.length else it }
                while (end > index && text[end - 1].isWhitespace()) end--
                if (end - index > limit) end = cutPoint(text, index, limit)
                pieces += Piece(text.substring(index, end), proofread = text.substring(index, end).any(Char::isLetter))
                index = end
            }
        }
        return pieces
    }

    /** Where to end a piece that starts at [start] and may be at most [limit] long. */
    private fun cutPoint(text: String, start: Int, limit: Int): Int {
        val hardEnd = start + limit
        // Prefer the last sentence end in the second half of the window…
        for (i in hardEnd - 1 downTo start + limit / 2) {
            if (text[i] in ".!?" && text[i + 1].isWhitespace()) return i + 1
        }
        // …then the last gap between words (cutting before all of its spaces)…
        for (i in hardEnd - 1 downTo start + 1) {
            if (text[i].isWhitespace()) {
                var end = i
                while (end > start + 1 && text[end - 1].isWhitespace()) end--
                return end
            }
        }
        // …and as a last resort the middle of a very long word, but never the middle of an emoji.
        return if (text[hardEnd - 1].isHighSurrogate()) hardEnd - 1 else hardEnd
    }

    /** How many characters of a note in [language] (ISO 639 code) fit one proofreading request. */
    fun proofreadLimit(language: String): Int = when (language) {
        // Each character is roughly a token of its own in these scripts.
        "ja", "ko", "zh" -> 200
        else -> 600
    }

    /**
     * Whether a corrected piece can be trusted. A proofreader should change a few characters;
     * if the result is far shorter or longer, the model went off track and the original is kept.
     */
    fun isPlausibleFix(original: String, fixed: String): Boolean {
        if (fixed.isBlank()) return false
        val ratio = fixed.length.toFloat() / original.length
        return ratio in 0.6f..1.6f
    }

    /** How many summary points suit a note of this length (1 to 3). */
    fun summaryPoints(text: String): Int {
        val words = text.trim().split(Regex("\\s+")).size
        return when {
            words < 120 -> 1
            words < 350 -> 2
            else -> 3
        }
    }

    /**
     * Tidies the model's summary: "* point" or "- point" lines become "• point", and a summary
     * of a single point loses its bullet.
     */
    fun tidySummary(raw: String): String {
        val points = raw.lines()
            .map { it.trim().removePrefix("*").removePrefix("-").removePrefix("•").trim() }
            .filter { it.isNotEmpty() }
        return when (points.size) {
            0 -> ""
            1 -> points[0]
            else -> points.joinToString("\n") { "• $it" }
        }
    }
}
