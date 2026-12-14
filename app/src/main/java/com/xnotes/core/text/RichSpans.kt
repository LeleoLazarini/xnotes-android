package com.xnotes.core.text

/**
 * One stretch of a text box's characters, [start] inclusive to [end] exclusive, with its own look
 * ([CharStyle]: bold, italic, underline, strike, colour, highlight, size, font). Characters no
 * span covers take the box's base style.
 */
data class TextSpan(val start: Int, val end: Int, val style: CharStyle)

/** A text box's layout beyond its base font: the character spans, alignment and line spacing. */
data class RichFormat(
    val spans: List<TextSpan> = emptyList(),
    val align: ParaAlign = ParaAlign.LEFT,
    val lineSpacing: Double = 1.0,
) {
    val isPlain: Boolean get() = spans.isEmpty() && align == ParaAlign.LEFT && lineSpacing == 1.0
}

/**
 * Character-style bookkeeping for text boxes. A box holds at most a few thousand characters, so
 * every operation expands the spans to one style per character, edits that, and compresses it
 * back: simple, and the spans can never overlap or drift.
 */
object RichSpans {
    fun expand(spans: List<TextSpan>, length: Int): Array<CharStyle> {
        val out = Array(length) { CharStyle.DEFAULT }
        for (s in spans) for (i in s.start.coerceAtLeast(0) until s.end.coerceAtMost(length)) out[i] = s.style
        return out
    }

    fun compress(styles: Array<CharStyle>): List<TextSpan> {
        val out = mutableListOf<TextSpan>()
        var i = 0
        while (i < styles.size) {
            val st = styles[i]
            var j = i + 1
            while (j < styles.size && styles[j] == st) j++
            if (st != CharStyle.DEFAULT) out += TextSpan(i, j, st)
            i = j
        }
        return out
    }

    /**
     * The spans after [oldText] became [newText] (one edit: what changed is found as the stretch
     * between the common start and the common end). Kept characters keep their style; typed ones
     * take [typing] when set, else the style of the character before them (the one after, at the
     * very start), the way a word processor carries formatting on as you type.
     */
    fun remap(oldText: String, newText: String, spans: List<TextSpan>, typing: CharStyle? = null): List<TextSpan> {
        if (oldText == newText) return spans
        val old = expand(spans, oldText.length)
        var p = 0
        val maxP = minOf(oldText.length, newText.length)
        while (p < maxP && oldText[p] == newText[p]) p++
        var s = 0
        while (s < oldText.length - p && s < newText.length - p &&
            oldText[oldText.length - 1 - s] == newText[newText.length - 1 - s]
        ) s++
        val inserted = newText.length - p - s
        val carry = typing ?: when {
            p > 0 -> old[p - 1]
            oldText.length - s > p -> old[p] // replacing from the very start: the replaced text's style
            s > 0 -> old[oldText.length - s]
            else -> CharStyle.DEFAULT
        }
        val out = Array(newText.length) { CharStyle.DEFAULT }
        for (i in 0 until p) out[i] = old[i]
        for (i in 0 until inserted) out[p + i] = carry
        for (i in 0 until s) out[p + inserted + i] = old[oldText.length - s + i]
        return compress(out)
    }

    /** [change] applied to every character in [start]..[end). */
    fun restyle(spans: List<TextSpan>, length: Int, start: Int, end: Int, change: (CharStyle) -> CharStyle): List<TextSpan> {
        val a = expand(spans, length)
        for (i in start.coerceAtLeast(0) until end.coerceAtMost(length)) a[i] = change(a[i])
        return compress(a)
    }

    /** The style a caret at [pos] types with: the character before it, or the first one at the start. */
    fun styleAtCaret(spans: List<TextSpan>, pos: Int): CharStyle {
        val at = if (pos > 0) pos - 1 else 0
        return spans.firstOrNull { at >= it.start && at < it.end }?.style ?: CharStyle.DEFAULT
    }

    /** The style the bar shows for [start]..[end): a caret's typing style, or the first selected character's. */
    fun styleOf(spans: List<TextSpan>, start: Int, end: Int): CharStyle =
        if (start == end) styleAtCaret(spans, start) else spans.firstOrNull { start >= it.start && start < it.end }?.style ?: CharStyle.DEFAULT

    /** True when every character of [start]..[end) passes [test] (an empty range asks the caret style). */
    fun all(spans: List<TextSpan>, length: Int, start: Int, end: Int, test: (CharStyle) -> Boolean): Boolean {
        if (start >= end) return test(styleAtCaret(spans, start))
        val a = expand(spans, length)
        for (i in start until end.coerceAtMost(length)) if (!test(a[i])) return false
        return true
    }
}
