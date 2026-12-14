package com.xnotes.format

import com.xnotes.core.model.Rgba
import com.xnotes.core.model.TextItem
import com.xnotes.core.pal.FontFace
import com.xnotes.core.text.CharStyle
import com.xnotes.core.text.ParaAlign
import com.xnotes.core.text.TextSpan
import org.json.JSONArray
import org.json.JSONObject

/**
 * A text box's formatting as one JSON string in the note ("rich"): written only when the box has
 * any, so plain boxes serialize exactly as before and older readers skip the field.
 */
internal object TextFormatJson {
    fun hasFormat(t: TextItem): Boolean =
        t.spans.isNotEmpty() || t.align != ParaAlign.LEFT || t.lineSpacing != 1.0 || t.fill != null || t.border != null

    fun write(t: TextItem): String {
        val o = JSONObject()
        if (t.align != ParaAlign.LEFT) o.put("align", t.align.id)
        if (t.lineSpacing != 1.0) o.put("spacing", t.lineSpacing)
        t.fill?.let { o.put("fill", rgba(it)) }
        t.border?.let { o.put("border", rgba(it)) }
        if (t.spans.isNotEmpty()) {
            val a = JSONArray()
            for (s in t.spans) {
                val st = JSONObject()
                if (s.style.bold) st.put("b", true)
                if (s.style.italic) st.put("i", true)
                if (s.style.underline) st.put("u", true)
                if (s.style.strike) st.put("x", true)
                s.style.color?.let { st.put("c", rgba(it)) }
                s.style.highlight?.let { st.put("h", rgba(it)) }
                s.style.sizePt?.let { st.put("sz", it) }
                s.style.face?.let { st.put("f", it.id) }
                a.put(JSONArray().put(s.start).put(s.end).put(st))
            }
            o.put("spans", a)
        }
        return o.toString()
    }

    /** Applies [json] to [t]; anything unreadable is ignored, so a damaged field loses only its formatting. */
    fun read(t: TextItem, json: String?) {
        if (json.isNullOrEmpty()) return
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return
        t.align = ParaAlign.fromId(o.optString("align", ParaAlign.LEFT.id))
        t.lineSpacing = o.optDouble("spacing", 1.0).takeIf { !it.isNaN() } ?: 1.0
        t.fill = o.optJSONArray("fill")?.let(::rgbaOf)
        t.border = o.optJSONArray("border")?.let(::rgbaOf)
        val a = o.optJSONArray("spans") ?: return
        val out = ArrayList<TextSpan>(a.length())
        for (i in 0 until a.length()) {
            val e = a.optJSONArray(i) ?: continue
            val st = e.optJSONObject(2) ?: continue
            val start = e.optInt(0, -1)
            val end = e.optInt(1, -1)
            if (start < 0 || end <= start) continue
            out += TextSpan(
                start,
                end,
                CharStyle(
                    bold = st.optBoolean("b"),
                    italic = st.optBoolean("i"),
                    underline = st.optBoolean("u"),
                    strike = st.optBoolean("x"),
                    color = st.optJSONArray("c")?.let(::rgbaOf),
                    highlight = st.optJSONArray("h")?.let(::rgbaOf),
                    sizePt = if (st.has("sz")) st.optDouble("sz") else null,
                    face = if (st.has("f")) FontFace.fromId(st.optString("f")) else null,
                ),
            )
        }
        t.spans = out
    }

    private fun rgba(c: Rgba) = JSONArray().put(c.r).put(c.g).put(c.b).put(c.a)

    private fun rgbaOf(a: JSONArray): Rgba? =
        if (a.length() < 3) null else Rgba(a.optInt(0), a.optInt(1), a.optInt(2), a.optInt(3, 255))
}
