package com.xnotes.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.xnotes.core.text.CharStyle
import com.xnotes.core.text.RichSpans
import com.xnotes.core.text.TextSpan

/** The list a line of a text box belongs to, by the marker it starts with. */
enum class LineList { NONE, BULLET, NUMBER, TODO, DONE }

/**
 * One open edit of a formatted text box: its text and caret (what the field shows), its character
 * spans, and the style armed for the next typed character. The overlay feeds keystrokes in through
 * [onValueChange]; the bar applies styles through [toggle] and [restyle]; [publish] hands each
 * change to the model so the box grows and saves with it.
 */
class RichEditSession(text: String, spans: List<TextSpan>, private val publish: (String, List<TextSpan>) -> Unit) {
    var value by mutableStateOf(TextFieldValue(text, TextRange(text.length)))
        private set
    var spans by mutableStateOf(spans)
        private set

    /** Style armed at a caret by the bar, used by the next typed character only. */
    var pending by mutableStateOf<CharStyle?>(null)
        private set

    private val selStart get() = value.selection.min
    private val selEnd get() = value.selection.max

    /** The style the bar shows: what the caret would type, or the selection's first character. */
    val current: CharStyle get() = pending ?: RichSpans.styleOf(spans, selStart, selEnd)

    fun onValueChange(next: TextFieldValue) {
        val old = value.text
        if (next.text == old) {
            if (next.selection != value.selection) pending = null
            value = next
            return
        }
        var v = next
        var s = RichSpans.remap(old, v.text, spans, pending)
        pending = null
        // Enter in a list line continues the list; Enter on an empty item ends it.
        val inserted = v.text.length - old.length
        val caret = v.selection.min
        if (inserted == 1 && v.selection.collapsed && caret > 0 && v.text[caret - 1] == '\n') {
            val lineStart = v.text.lastIndexOf('\n', caret - 2) + 1
            val line = v.text.substring(lineStart, caret - 1)
            val marker = markerOf(line)
            if (marker != null) {
                if (line.length == marker.length) {
                    // An empty item: drop its marker and the new line, leaving a plain empty line.
                    val t = v.text.removeRange(lineStart, caret)
                    s = RichSpans.remap(v.text, t, s)
                    v = TextFieldValue(t, TextRange(lineStart))
                } else {
                    val nextMarker = nextMarker(marker)
                    val t = v.text.substring(0, caret) + nextMarker + v.text.substring(caret)
                    s = RichSpans.remap(v.text, t, s, CharStyle.DEFAULT)
                    v = TextFieldValue(t, TextRange(caret + nextMarker.length))
                }
            }
        }
        value = v
        spans = s
        publish(v.text, s)
    }

    /** Flip a flag (bold, italic...) over the selection, or arm it for the next character at a caret. */
    fun toggle(test: (CharStyle) -> Boolean, set: (CharStyle, Boolean) -> CharStyle) {
        if (selStart == selEnd) {
            val now = current
            pending = set(now, !test(now))
            return
        }
        val on = !RichSpans.all(spans, value.text.length, selStart, selEnd, test)
        restyle { set(it, on) }
    }

    /** [change] applied to the selection, or armed for the next character at a caret. */
    fun restyle(change: (CharStyle) -> CharStyle) {
        if (selStart == selEnd) {
            pending = change(current)
            return
        }
        spans = RichSpans.restyle(spans, value.text.length, selStart, selEnd, change)
        publish(value.text, spans)
    }

    /** The list of the caret's line. */
    fun lineList(): LineList {
        val t = value.text
        val start = if (selStart == 0) 0 else t.lastIndexOf('\n', selStart - 1) + 1
        val end = t.indexOf('\n', start).let { if (it < 0) t.length else it }
        return markerOf(t.substring(start, end))?.let(::kindOf) ?: LineList.NONE
    }

    /**
     * Turn the selected lines (or the caret's) into [kind]: when they all already are, back to
     * plain lines; a to-do line's [LineList.TODO] press ticks it instead.
     */
    fun setList(kind: LineList) {
        val t = value.text
        val first = t.lastIndexOf('\n', selStart - 1).let { if (selStart == 0) 0 else it + 1 }
        var lastEnd = t.indexOf('\n', selEnd).let { if (it < 0) t.length else it }
        if (lastEnd < first) lastEnd = first
        val lines = t.substring(first, lastEnd).split('\n')
        val kinds = lines.map { markerOf(it)?.let(::kindOf) ?: LineList.NONE }
        val allAlready = kinds.all { it == kind || (kind == LineList.TODO && it == LineList.DONE) }
        val out = StringBuilder()
        var n = 1
        lines.forEachIndexed { i, line ->
            val marker = markerOf(line)
            val body = if (marker != null) line.substring(marker.length) else line
            val nextLine = when {
                // The to-do button ticks and unticks a to-do line rather than removing it.
                kind == LineList.TODO && kinds[i] == LineList.TODO -> DONE_MARK + body
                kind == LineList.TODO && kinds[i] == LineList.DONE -> TODO_MARK + body
                allAlready -> body
                kind == LineList.BULLET -> BULLET_MARK + body
                kind == LineList.NUMBER -> "${n++}. " + body
                kind == LineList.TODO -> TODO_MARK + body
                else -> body
            }
            if (i > 0) out.append('\n')
            out.append(nextLine)
        }
        val replaced = t.substring(0, first) + out + t.substring(lastEnd)
        // Each line's marker change is its own small edit, so the spans of the text around it stay put.
        var s = spans
        var cur = t
        var pos = first
        val newLines = out.split('\n')
        for (i in lines.indices) {
            val nl = newLines[i]
            val next = cur.substring(0, pos) + nl + cur.substring(pos + lines[i].length)
            s = RichSpans.remap(cur, next, s, CharStyle.DEFAULT)
            cur = next
            pos += nl.length + 1
        }
        val delta = replaced.length - t.length
        val caret = if (value.selection.collapsed) (selStart + (newLines.first().length - lines.first().length)).coerceIn(0, replaced.length) else replaced.length.coerceAtMost(selEnd + delta)
        value = TextFieldValue(replaced, if (value.selection.collapsed) TextRange(caret) else TextRange(first, (lastEnd + delta).coerceIn(first, replaced.length)))
        spans = s
        publish(replaced, s)
    }

    companion object {
        const val BULLET_MARK = "• "
        const val TODO_MARK = "☐ "
        const val DONE_MARK = "☑ "
        private val NUMBERED = Regex("^(\\d{1,3})\\. ")

        fun markerOf(line: String): String? = when {
            line.startsWith(BULLET_MARK) -> BULLET_MARK
            line.startsWith("- ") -> "- "
            line.startsWith(TODO_MARK) -> TODO_MARK
            line.startsWith(DONE_MARK) -> DONE_MARK
            else -> NUMBERED.find(line)?.value
        }

        private fun kindOf(marker: String): LineList = when (marker) {
            BULLET_MARK, "- " -> LineList.BULLET
            TODO_MARK -> LineList.TODO
            DONE_MARK -> LineList.DONE
            else -> LineList.NUMBER
        }

        private fun nextMarker(marker: String): String = when (marker) {
            DONE_MARK -> TODO_MARK
            BULLET_MARK, "- ", TODO_MARK -> marker
            else -> "${(marker.trimEnd('.', ' ').toIntOrNull() ?: 0) + 1}. "
        }
    }
}
