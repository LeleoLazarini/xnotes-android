package com.xnotes.core.model

import com.xnotes.core.geometry.Affine
import com.xnotes.core.geometry.Pt
import com.xnotes.core.geometry.Rect
import com.xnotes.core.pal.FontFace
import com.xnotes.core.pal.FontSpec
import com.xnotes.core.pal.Renderer
import com.xnotes.core.pal.TextFlags
import com.xnotes.core.pal.TextMeasurer

/**
 * A wrapped plain-text box (spec 02 §5.3). [width] is the wrap width; the box
 * grows to fit its text, so [height] is a *reserved minimum* — the rendered box
 * is `max(height, content height)` tall and never clips. A box created by a tap
 * has `height == 0` (pure auto-height, as before); one dragged out reserves the
 * dragged height. The [measurer] lays out text identically for bounds and paint.
 */
class TextItem(
    var pos: Pt,
    var width: Double = DEFAULT_WIDTH,
    var height: Double = 0.0,
    var text: String = "",
    var rgba: Rgba = DEFAULT_COLOR,
    var pointSize: Double = DEFAULT_POINT_SIZE,
    var face: FontFace = DEFAULT_FACE,
    private val measurer: TextMeasurer,
) : CanvasItem, Resizable, Linkable {
    override var linkPage: Int? = null

    override val kind = KIND
    override val mirrorable = false
    override val resizable = true
    override var locked = false
    override var layer = Layers.active

    /** Placed by the agenda from the tablet's calendar; replaced on each refresh. */
    var fromCalendar = false

    /** Character formatting: bold, italic, colour, highlight, size and font per stretch of [text]. */
    var spans: List<com.xnotes.core.text.TextSpan> = emptyList()

    var align: com.xnotes.core.text.ParaAlign = com.xnotes.core.text.ParaAlign.LEFT

    /** Line height as a multiple of the font's own (1.0 = as the font sets it). */
    var lineSpacing: Double = 1.0

    /** The box's background, or null for none (the page shows through). */
    var fill: Rgba? = null

    /** The box's outline, or null for none. */
    var border: Rgba? = null

    /** The formatting the layout needs, or null for a plain box (laid out exactly as before). */
    fun richFormat(): com.xnotes.core.text.RichFormat? =
        com.xnotes.core.text.RichFormat(spans, align, lineSpacing).takeUnless { it.isPlain }

    /** Room left round the text when the box has a background or an outline. */
    private val framePad: Double get() = if (fill != null || border != null) FRAME_PAD else 0.0

    val font get() = FontSpec(pointSize, face)

    /** Height the current text needs at the current width (empty ⇒ one line). */
    fun contentHeight(): Double {
        val rich = richFormat() ?: return measurer.measure(text.ifEmpty { " " }, font, width, FLAGS).h
        return measurer.measureRich(text, font, width, rich).h
    }

    override fun bounds(): Rect = Rect(pos.x, pos.y, width, maxOf(height, contentHeight()))

    override fun paintBounds(): Rect = if (framePad > 0.0) bounds().outset(framePad + 1.0) else bounds()

    override fun paint(r: Renderer) {
        val b = bounds()
        if (framePad > 0.0) {
            val frame = b.outset(framePad)
            fill?.let { r.fillRect(frame, it) }
            border?.let { r.strokeRect(frame, com.xnotes.core.pal.Pen(color = it, width = 1.5, cosmetic = false)) }
        }
        if (text.isEmpty()) return
        val rich = richFormat()
        if (rich == null) r.drawText(text, b, font, rgba, FLAGS) else r.drawRichText(text, b, font, rgba, rich)
    }

    /** Copies the formatting (spans, alignment, spacing, background, outline) onto [other]. */
    fun copyFormatTo(other: TextItem) {
        other.spans = spans
        other.align = align
        other.lineSpacing = lineSpacing
        other.fill = fill
        other.border = border
    }

    override fun translate(dx: Double, dy: Double) {
        pos = Pt(pos.x + dx, pos.y + dy)
    }

    override fun contains(p: Pt): Boolean = bounds().contains(p)

    override fun centroid(): Pt = bounds().center

    override fun intersectsCircle(cx: Double, cy: Double, radius: Double): Boolean =
        bounds().distanceTo(Pt(cx, cy)) <= radius

    override fun geometry(): GeoHandle = TextHandle(pos, width, height)

    override fun setGeometry(handle: GeoHandle) {
        if (handle is TextHandle) {
            pos = handle.pos
            width = handle.width
            height = handle.height
        }
    }

    override fun snapshotGeometry(): GeometrySnapshot = TextSnapshot(pos, width, height, pointSize)

    override fun restoreGeometry(snap: GeometrySnapshot) {
        if (snap !is TextSnapshot) return
        pos = snap.pos
        width = snap.width
        height = snap.height
        pointSize = snap.pointSize
    }

    /** Text never rotates. A uniform (corner) scale grows the wrap width, reserved height, and font
     *  size together; a single-axis (edge) scale changes only the wrap width or the reserved height
     *  and leaves the font size alone. The vertical scale reserves at least the current content
     *  height first, so dragging the bottom edge of an auto-height box actually grows it. */
    override fun applyTransform(t: Affine) {
        pos = t.apply(pos)
        width *= t.scaleX
        if (t.scaleY != 1.0) height = maxOf(height, contentHeight()) * t.scaleY
        if (t.isUniformScale) pointSize *= t.scaleX
    }

    companion object {
        const val KIND = "text"
        const val DEFAULT_WIDTH = 300.0
        /** Room between a framed box's text and its background edge, in content px. */
        const val FRAME_PAD = 8.0
        const val DEFAULT_POINT_SIZE = 13.0
        val DEFAULT_FACE = FontFace.MONO
        val DEFAULT_COLOR = Rgba(236, 236, 236, 255)
        val FLAGS = TextFlags(wordWrap = true, alignLeft = true, alignTop = true)
    }
}

/** A snapshot of a text box's restylable properties (colour, size, face) for undo. */
data class TextStyle(val rgba: Rgba, val pointSize: Double, val face: FontFace) {
    fun applyTo(t: TextItem) {
        t.rgba = rgba
        t.pointSize = pointSize
        t.face = face
    }

    companion object {
        fun of(t: TextItem) = TextStyle(t.rgba, t.pointSize, t.face)
    }
}

/** Snapshot of a text box's transformable geometry (position, wrap width, reserved height, size). */
private data class TextSnapshot(
    val pos: Pt,
    val width: Double,
    val height: Double,
    val pointSize: Double,
) : GeometrySnapshot

/** Everything about a text box's look, its base style and formatting both, for one undo step. */
data class TextBoxLook(
    val style: TextStyle,
    val spans: List<com.xnotes.core.text.TextSpan>,
    val align: com.xnotes.core.text.ParaAlign,
    val lineSpacing: Double,
    val fill: Rgba?,
    val border: Rgba?,
) {
    fun applyTo(t: TextItem) {
        style.applyTo(t)
        t.spans = spans
        t.align = align
        t.lineSpacing = lineSpacing
        t.fill = fill
        t.border = border
    }

    companion object {
        fun of(t: TextItem) = TextBoxLook(TextStyle.of(t), t.spans, t.align, t.lineSpacing, t.fill, t.border)
    }
}
