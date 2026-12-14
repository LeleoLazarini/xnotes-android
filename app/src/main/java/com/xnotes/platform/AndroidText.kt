package com.xnotes.platform

import android.text.StaticLayout
import android.text.TextPaint
import com.xnotes.core.pal.FontSpec
import com.xnotes.core.pal.TextFlags

/**
 * Shared text layout so measuring and drawing produce identical results
 * (spec 01 §12). A "point size" is converted to page-space pixels at the
 * document authoring DPI (150), so 13pt renders as true 13pt on a 150-DPI page.
 */
object AndroidText {
    /** points -> page pixels at 150 DPI (1pt = 1/72 inch). */
    const val POINTS_TO_PX = 150f / 72f

    fun textPaint(font: FontSpec, argb: Int = 0xFF000000.toInt()): TextPaint =
        TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            val r = FontCatalog.resolve(font.face, font.bold, font.italic)
            typeface = r.typeface
            if (r.fakeBold) isFakeBoldText = true
            if (r.fakeItalic) textSkewX = -0.25f
            textSize = (font.pointSize * POINTS_TO_PX).toFloat()
            color = argb
        }

    fun layout(text: CharSequence, widthPx: Int, paint: TextPaint, flags: TextFlags = TextFlags()): StaticLayout =
        StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(1))
            .setAlignment(if (flags.alignLeft) android.text.Layout.Alignment.ALIGN_NORMAL else android.text.Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()

    /**
     * A formatted text box laid out: [rich]'s spans become Android spans over [text] in the base
     * [font] and [argb], with its alignment and line spacing. Measuring and drawing both come
     * through here, so the measured box always fits what is drawn.
     */
    fun richLayout(text: String, widthPx: Int, font: FontSpec, argb: Int, rich: com.xnotes.core.text.RichFormat): StaticLayout {
        val probe = text.ifEmpty { " " }
        val sp = android.text.SpannableString(probe)
        val n = probe.length
        val flag = android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        for (s in rich.spans) {
            val a = s.start.coerceIn(0, n)
            val b = s.end.coerceIn(0, n)
            if (b <= a) continue
            val st = s.style
            if (st.bold || st.italic || st.face != null) sp.setSpan(FaceSpan(st.face ?: font.face, st.bold, st.italic), a, b, flag)
            if (st.underline) sp.setSpan(android.text.style.UnderlineSpan(), a, b, flag)
            if (st.strike) sp.setSpan(android.text.style.StrikethroughSpan(), a, b, flag)
            st.color?.let { sp.setSpan(android.text.style.ForegroundColorSpan(it.toArgb()), a, b, flag) }
            st.highlight?.let { sp.setSpan(android.text.style.BackgroundColorSpan(it.toArgb()), a, b, flag) }
            st.sizePt?.let { sp.setSpan(android.text.style.AbsoluteSizeSpan((it * POINTS_TO_PX).toInt().coerceAtLeast(1), false), a, b, flag) }
        }
        val paint = textPaint(font, argb)
        val align = when (rich.align) {
            com.xnotes.core.text.ParaAlign.CENTER -> android.text.Layout.Alignment.ALIGN_CENTER
            com.xnotes.core.text.ParaAlign.RIGHT -> android.text.Layout.Alignment.ALIGN_OPPOSITE
            else -> android.text.Layout.Alignment.ALIGN_NORMAL
        }
        val b = StaticLayout.Builder.obtain(sp, 0, n, paint, widthPx.coerceAtLeast(1))
            .setAlignment(align)
            .setIncludePad(false)
            .setLineSpacing(0f, rich.lineSpacing.toFloat().coerceIn(0.8f, 3f))
        if (rich.align == com.xnotes.core.text.ParaAlign.JUSTIFY) {
            b.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD)
        }
        return b.build()
    }


    /** A run in its own face, bold and/or italic, resolved the way base text is (fake bold/italic when the font lacks them). */
    private class FaceSpan(val face: com.xnotes.core.pal.FontFace, val bold: Boolean, val italic: Boolean) : android.text.style.MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) = apply(tp)
        override fun updateMeasureState(tp: TextPaint) = apply(tp)
        private fun apply(tp: TextPaint) {
            val r = FontCatalog.resolve(face, bold, italic)
            tp.typeface = r.typeface
            tp.isFakeBoldText = r.fakeBold
            tp.textSkewX = if (r.fakeItalic) -0.25f else 0f
        }
    }

    /** The height [text] actually occupies laid out at [widthPx]: one line height per wrapped line. */
    fun blockHeight(text: CharSequence, widthPx: Int, font: FontSpec): Double =
        layout(text, widthPx, textPaint(font)).height.toDouble()

    fun lineHeight(font: FontSpec): Double {
        val fm = textPaint(font).fontMetrics
        return (fm.descent - fm.ascent).toDouble()
    }
}
