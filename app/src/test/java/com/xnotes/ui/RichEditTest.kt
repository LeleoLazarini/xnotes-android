package com.xnotes.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.xnotes.core.text.CharStyle
import com.xnotes.core.text.RichSpans
import com.xnotes.core.text.TextSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichEditTest {
    private val bold = CharStyle(bold = true)

    private fun session(text: String, spans: List<TextSpan> = emptyList()) = RichEditSession(text, spans) { _, _ -> }

    private fun RichEditSession.type(t: String) {
        val v = value
        val s = v.selection.min
        val e = v.selection.max
        val next = v.text.substring(0, s) + t + v.text.substring(e)
        onValueChange(TextFieldValue(next, TextRange(s + t.length)))
    }

    private fun RichEditSession.select(a: Int, b: Int) = onValueChange(value.copy(selection = TextRange(a, b)))

    @Test
    fun typingCarriesTheStyleBefore() {
        assertEquals(listOf(TextSpan(0, 5, bold)), RichSpans.remap("abc", "abXYc", listOf(TextSpan(0, 3, bold))))
        // Typed after a bold word: bold continues.
        assertEquals(listOf(TextSpan(0, 4, bold)), RichSpans.remap("abc", "abcd", listOf(TextSpan(0, 3, bold))))
        // Deleting inside keeps the rest of the span.
        assertEquals(listOf(TextSpan(1, 2, bold)), RichSpans.remap("abcd", "acd", listOf(TextSpan(1, 3, bold))))
    }

    @Test
    fun boldAtCaretAppliesToTheNextCharactersOnly() {
        val r = session("ab")
        r.toggle({ it.bold }) { s, v -> s.copy(bold = v) }
        r.type("C")
        r.type("D")
        assertEquals(listOf(TextSpan(2, 4, bold)), r.spans)
        assertEquals("abCD", r.value.text)
    }

    @Test
    fun boldOverASelectionTogglesIt() {
        val r = session("hello world")
        r.select(0, 5)
        r.toggle({ it.bold }) { s, v -> s.copy(bold = v) }
        assertEquals(listOf(TextSpan(0, 5, bold)), r.spans)
        r.toggle({ it.bold }) { s, v -> s.copy(bold = v) }
        assertTrue(r.spans.isEmpty())
    }

    @Test
    fun enterContinuesAndEndsLists() {
        val r = session("")
        r.setList(LineList.BULLET)
        r.type("one")
        r.type("\n")
        assertEquals("• one\n• ", r.value.text)
        r.type("\n") // Enter on an empty item ends the list
        assertEquals("• one\n", r.value.text)

        val n = session("1. a")
        n.type("\n")
        assertEquals("1. a\n2. ", n.value.text)
    }

    @Test
    fun todoButtonTicksAnItem() {
        val r = session("buy milk")
        r.setList(LineList.TODO)
        assertEquals("☐ buy milk", r.value.text)
        r.setList(LineList.TODO)
        assertEquals("☑ buy milk", r.value.text)
    }

    @Test
    fun listMarkersKeepTheSpansOfTheText() {
        val r = session("ab\ncd", listOf(TextSpan(3, 5, bold)))
        r.select(0, 5)
        r.setList(LineList.BULLET)
        assertEquals("• ab\n• cd", r.value.text)
        assertEquals(listOf(TextSpan(7, 9, bold)), r.spans)
    }
}
