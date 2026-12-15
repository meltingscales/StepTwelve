package app.steptwelve.domain

/**
 * Whole-token, case-insensitive tag matching.
 *
 * Text is split into tokens on any character that is not a letter or digit, so
 * "John (AA)" yields [john, aa]. A tag matches when one or more *consecutive*
 * tokens, joined together, equal the tag with its own separators removed. That
 * makes `12step` match "12 step", "12-step" and "12step", while `aa` never
 * matches inside "Aaron".
 */
object TagMatcher {

    private val separators = Regex("[^\\p{L}\\p{N}]+")

    fun tokenize(text: String): List<String> =
        text.lowercase().split(separators).filter { it.isNotEmpty() }

    /** The canonical form of a tag: lowercase with separators removed ("12-Step" -> "12step"). */
    fun normalizeTag(tag: String): String = tokenize(tag).joinToString("")

    fun matches(text: String, tag: String): Boolean = matches(tokenize(text), normalizeTag(tag))

    /** Returns the tags (as given) that match [text]. */
    fun matchingTags(text: String, tags: Collection<String>): List<String> {
        val tokens = tokenize(text)
        return tags.filter { matches(tokens, normalizeTag(it)) }
    }

    private val token = Regex("[\\p{L}\\p{N}]+")

    /**
     * [text] with every whole-token match of [tags] taken out, keeping the rest as written, so
     * "Sam AA" becomes "Sam" and "Jo (12-step)" becomes "Jo". Used where a name leaves the app.
     */
    fun stripTags(text: String, tags: Collection<String>): String {
        val normalized = tags.map(::normalizeTag).filter { it.isNotEmpty() }.toSet()
        val ranges = token.findAll(text).map { it.range }.toList()
        val removed = BooleanArray(ranges.size)
        for (start in ranges.indices) {
            val joined = StringBuilder()
            for (end in start until ranges.size) {
                joined.append(text.substring(ranges[end]).lowercase())
                if (joined.toString() in normalized) (start..end).forEach { removed[it] = true }
                if (normalized.none { it.startsWith(joined) }) break
            }
        }
        val kept = StringBuilder(text)
        ranges.indices.reversed().filter { removed[it] }.forEach { kept.delete(ranges[it].first, ranges[it].last + 1) }
        // Drop brackets and separators left empty by the removal, then tidy spaces.
        var result = kept.toString()
        while (true) {
            val next = result.replace(Regex("[(\\[{]\\W*[)\\]}]"), " ")
            if (next == result) break
            result = next
        }
        return result.replace(Regex("\\s+"), " ").trim { it.isWhitespace() || it in "-–—_/|,.;:·" }
    }

    private fun matches(tokens: List<String>, normalizedTag: String): Boolean {
        if (normalizedTag.isEmpty()) return false
        for (start in tokens.indices) {
            val joined = StringBuilder()
            for (end in start until tokens.size) {
                joined.append(tokens[end])
                if (joined.length > normalizedTag.length) break
                if (joined.length == normalizedTag.length) {
                    if (joined.toString() == normalizedTag) return true
                    break
                }
            }
        }
        return false
    }
}
